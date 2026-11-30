import Foundation
import Network
import Combine

/// Local Wi-Fi / Hotspot TCP host server with Bonjour (_fictionary._tcp) advertising.
/// Speaks the exact same newline-delimited JSON TCP protocol as Android LanHostServer.
@MainActor
public final class LanHostServer: ObservableObject {
  @Published public private(set) var hostSnapshot: RoomSnapshot?
  @Published public private(set) var isRunning = false
  @Published public private(set) var bonjourActive = false

  public private(set) var localPlayerId: String = ""
  public private(set) var actualPort: Int = 0

  private let networkQueue = DispatchQueue(label: "com.example.fictionary.lanhost")
  private var listener: NWListener?
  private var clients: [String: ClientSocket] = [:]
  private var buffers: [ObjectIdentifier: Data] = [:]

  private var roomCode: String = ""
  private var hostAddress: String = "127.0.0.1"
  private var lobbyPlayers: [Player] = []
  private var config: GameConfig = GameConfig()
  private var selectedDeckSummary: String = ""
  private var fullGameState: GameState?

  private final class ClientSocket {
    let playerId: String
    let connection: NWConnection
    init(playerId: String, connection: NWConnection) {
      self.playerId = playerId
      self.connection = connection
    }
  }

  public init() {}

  public func start(
    hostName: String,
    hostEmoji: String,
    hostColorIndex: Int,
    initialConfig: GameConfig,
    deckSummary: String,
    preferredPort: UInt16 = FictionaryNetwork.defaultPort
  ) -> Result<RoomSnapshot, Error> {
    stop()

    let params = NWParameters.tcp
    let nwListener: NWListener
    do {
      if let port = NWEndpoint.Port(rawValue: preferredPort),
         let l = try? NWListener(using: params, on: port) {
        nwListener = l
      } else {
        nwListener = try NWListener(using: params)
      }
    } catch {
      return .failure(error)
    }

    roomCode = FictionaryNetwork.generateRoomCode()
    hostAddress = FictionaryNetwork.findLocalIPv4Address()
    localPlayerId = "host_\(UUID().uuidString.prefix(8).lowercased())"

    let cleanHostName = hostName.trimmingCharacters(in: .whitespacesAndNewlines)
    let displayHost = cleanHostName.isEmpty ? "Host" : cleanHostName
    let safeHost = String(displayHost.filter { $0.isLetter || $0.isNumber || $0 == " " }.prefix(12))
    let serviceName = "Fict-\(roomCode)-\(safeHost.isEmpty ? "Host" : safeHost)"
    nwListener.service = NWListener.Service(name: serviceName, type: FictionaryNetwork.bonjourServiceType)

    lobbyPlayers = [
      Player(
        id: localPlayerId,
        name: displayHost,
        avatarColorIndex: hostColorIndex,
        avatarEmoji: hostEmoji,
        isHost: true,
        isConnected: true
      )
    ]
    config = initialConfig
    selectedDeckSummary = deckSummary
    fullGameState = nil

    nwListener.stateUpdateHandler = { [weak self] state in
      Task { @MainActor [weak self] in
        guard let self = self else { return }
        switch state {
        case .ready:
          self.actualPort = Int(nwListener.port?.rawValue ?? preferredPort)
          self.bonjourActive = true
          self.isRunning = true
          self.publishHostSnapshot()
        case .failed, .cancelled:
          self.bonjourActive = false
          self.isRunning = false
        default:
          break
        }
      }
    }

    nwListener.newConnectionHandler = { [weak self] connection in
      Task { @MainActor [weak self] in
        self?.acceptConnection(connection)
      }
    }

    listener = nwListener
    nwListener.start(queue: networkQueue)
    actualPort = Int(nwListener.port?.rawValue ?? preferredPort)
    isRunning = true
    publishHostSnapshot()
    return .success(hostSnapshot!)
  }

  public func updateConfig(_ newConfig: GameConfig, deckSummary: String) {
    config = newConfig
    selectedDeckSummary = deckSummary
    broadcastToAll()
  }

  public func startGame(
    deckCards: [WordCard],
    recentlyUsedWordIds: Set<String> = [],
    lastWordId: String? = nil,
    onWordDealt: ((String) -> Void)? = nil
  ) -> String? {
    guard lobbyPlayers.count >= GameEngine.minPlayers else {
      return "Need at least \(GameEngine.minPlayers) players in the room to start."
    }
    guard !deckCards.isEmpty else {
      return "Select at least one deck with words."
    }
    let started = GameEngine.startMatch(
      players: lobbyPlayers,
      deckCards: deckCards,
      config: config,
      mode: .multiPhone,
      recentlyUsedWordIds: recentlyUsedWordIds,
      lastWordId: lastWordId
    )
    fullGameState = started
    onWordDealt?(started.currentCard.id)
    broadcastToAll()
    return nil
  }

  public func advanceFromWordIntro() {
    guard let current = fullGameState else { return }
    fullGameState = GameEngine.advanceFromWordIntro(current)
    broadcastToAll()
  }

  public func markPlayerReady(_ playerId: String) {
    guard let current = fullGameState else { return }
    fullGameState = GameEngine.markExplainerReady(current, playerId: playerId)
    broadcastToAll()
  }

  public func submitGuess(guesserId: String, chosenExplainerId: String) {
    guard let current = fullGameState, current.guesserId == guesserId else { return }
    fullGameState = GameEngine.submitGuess(current, chosenExplainerId: chosenExplainerId)
    broadcastToAll()
  }

  public func nextRoundOrFinish(onWordDealt: ((String) -> Void)? = nil) {
    guard let current = fullGameState else { return }
    let next = GameEngine.nextRoundOrFinish(current)
    fullGameState = next
    if next.currentCard.id != current.currentCard.id {
      onWordDealt?(next.currentCard.id)
    }
    broadcastToAll()
  }

  public func playAgain(
    deckCards: [WordCard],
    recentlyUsedWordIds: Set<String> = [],
    lastWordId: String? = nil,
    onWordDealt: ((String) -> Void)? = nil
  ) {
    guard let current = fullGameState else { return }
    let next = GameEngine.playAgain(
      current,
      deckCards: deckCards,
      recentlyUsedWordIds: recentlyUsedWordIds,
      lastWordId: lastWordId ?? current.currentCard.id
    )
    fullGameState = next
    onWordDealt?(next.currentCard.id)
    broadcastToAll()
  }

  public func returnToLobby() {
    fullGameState = nil
    lobbyPlayers = lobbyPlayers.map { p in
      var copy = p
      copy.score = 0
      return copy
    }
    broadcastToAll()
  }

  public func kickPlayer(_ playerId: String) {
    guard playerId != localPlayerId else { return }
    if let sock = clients.removeValue(forKey: playerId) {
      send(.roomClosed(reason: "Removed by host."), over: sock.connection)
      sock.connection.cancel()
    }
    lobbyPlayers.removeAll { $0.id == playerId }
    broadcastToAll()
  }

  public func stop() {
    let closeMsg = ServerMessage.roomClosed(reason: "Host closed the room.")
    for (_, sock) in clients {
      send(closeMsg, over: sock.connection)
      sock.connection.cancel()
    }
    clients.removeAll()
    buffers.removeAll()
    listener?.cancel()
    listener = nil
    isRunning = false
    bonjourActive = false
    fullGameState = nil
    lobbyPlayers = []
    hostSnapshot = nil
  }

  // MARK: - Socket Handling

  private func acceptConnection(_ connection: NWConnection) {
    let connId = ObjectIdentifier(connection)
    buffers[connId] = Data()

    connection.stateUpdateHandler = { [weak self] state in
      if case .failed = state {
        Task { @MainActor [weak self] in self?.handleDisconnect(connection) }
      } else if case .cancelled = state {
        Task { @MainActor [weak self] in self?.handleDisconnect(connection) }
      }
    }
    connection.start(queue: networkQueue)
    receiveNext(on: connection)
  }

  private func receiveNext(on connection: NWConnection) {
    connection.receive(minimumIncompleteLength: 1, maximumLength: 65536) { [weak self] data, _, isComplete, error in
      Task { @MainActor [weak self] in
        guard let self = self else { return }
        if let data = data, !data.isEmpty {
          self.appendAndProcess(data: data, from: connection)
        }
        if isComplete || error != nil {
          self.handleDisconnect(connection)
        } else {
          self.receiveNext(on: connection)
        }
      }
    }
  }

  private func appendAndProcess(data: Data, from connection: NWConnection) {
    let connId = ObjectIdentifier(connection)
    var buf = buffers[connId] ?? Data()
    buf.append(data)
    while let newlineIdx = buf.firstIndex(of: 0x0A) {
      let lineData = buf.prefix(upTo: newlineIdx)
      buf.removeSubrange(...newlineIdx)
      guard !lineData.isEmpty else { continue }
      if let message = try? FictionaryNetwork.makeDecoder().decode(ClientMessage.self, from: lineData) {
        handleClientMessage(message, from: connection)
      }
    }
    buffers[connId] = buf
  }

  private func handleClientMessage(_ message: ClientMessage, from connection: NWConnection) {
    switch message {
    case .joinRequest(let name, let emoji, let colorIndex):
      if fullGameState != nil {
        send(.joinRejected(reason: "Match already in progress."), over: connection)
        connection.cancel()
        return
      }
      if lobbyPlayers.count >= GameEngine.maxPlayers {
        send(.joinRejected(reason: "Room is full (max \(GameEngine.maxPlayers) players)."), over: connection)
        connection.cancel()
        return
      }
      let pid = "p_\(UUID().uuidString.prefix(8).lowercased())"
      let cleanName = name.trimmingCharacters(in: .whitespacesAndNewlines)
      let player = Player(
        id: pid,
        name: cleanName.isEmpty ? "Player \(lobbyPlayers.count + 1)" : cleanName,
        avatarColorIndex: colorIndex,
        avatarEmoji: emoji,
        isHost: false,
        isConnected: true
      )
      lobbyPlayers.append(player)
      clients[pid] = ClientSocket(playerId: pid, connection: connection)
      let snap = buildSnapshot(for: pid)
      send(.joinAccepted(assignedPlayerId: pid, snapshot: snap), over: connection)
      broadcastToAll()

    case .markReady(let pid):
      let resolvedId = playerId(for: connection) ?? pid
      markPlayerReady(resolvedId)

    case .submitGuess(let guesserId, let chosenId):
      let resolvedId = playerId(for: connection) ?? guesserId
      submitGuess(guesserId: resolvedId, chosenExplainerId: chosenId)

    case .leaveRoom:
      handleDisconnect(connection)
      connection.cancel()
    }
  }

  private func handleDisconnect(_ connection: NWConnection) {
    let connId = ObjectIdentifier(connection)
    buffers.removeValue(forKey: connId)
    guard let pid = playerId(for: connection) else { return }
    clients.removeValue(forKey: pid)
    if fullGameState == nil {
      lobbyPlayers.removeAll { $0.id == pid }
    } else {
      lobbyPlayers = lobbyPlayers.map { p in
        var copy = p
        if copy.id == pid { copy.isConnected = false }
        return copy
      }
      if var gs = fullGameState {
        gs.players = gs.players.map { p in
          var copy = p
          if copy.id == pid { copy.isConnected = false }
          return copy
        }
        fullGameState = gs
      }
    }
    broadcastToAll()
  }

  private func playerId(for connection: NWConnection) -> String? {
    clients.values.first { $0.connection === connection }?.playerId
  }

  private func broadcastToAll() {
    publishHostSnapshot()
    for (pid, sock) in clients {
      send(.stateUpdate(snapshot: buildSnapshot(for: pid)), over: sock.connection)
    }
  }

  private func publishHostSnapshot() {
    hostSnapshot = buildSnapshot(for: localPlayerId)
  }

  private func buildSnapshot(for viewerPlayerId: String) -> RoomSnapshot {
    RoomSnapshot(
      roomCode: roomCode,
      hostAddress: hostAddress,
      hostPort: actualPort,
      lobbyPlayers: lobbyPlayers,
      config: config,
      selectedDeckSummary: selectedDeckSummary,
      gameState: fullGameState.map { GameEngine.sanitizeForPlayer($0, viewerPlayerId: viewerPlayerId) }
    )
  }

  private func send(_ message: ServerMessage, over connection: NWConnection) {
    guard var data = try? FictionaryNetwork.makeEncoder().encode(message) else { return }
    data.append(0x0A)
    connection.send(content: data, completion: .idempotent)
  }
}
