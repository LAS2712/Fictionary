import Foundation
import Network
import Combine

public enum ClientConnectionState: Equatable {
  case disconnected
  case connecting
  case connected(localPlayerId: String)
  case error(String)
}

/// Bonjour (_fictionary._tcp) room browser + TCP LAN client compatible with both iOS & Android hosts.
@MainActor
public final class LanClientManager: ObservableObject {
  @Published public private(set) var discoveredRooms: [DiscoveredRoom] = []
  @Published public private(set) var isDiscovering = false
  @Published public private(set) var connectionState: ClientConnectionState = .disconnected
  @Published public private(set) var roomSnapshot: RoomSnapshot?

  private let networkQueue = DispatchQueue(label: "com.example.fictionary.lanclient")
  private var browser: NWBrowser?
  private var endpointByServiceName: [String: NWEndpoint] = [:]
  private var connection: NWConnection?
  private var receiveBuffer = Data()

  public init() {}

  public func startDiscovery() {
    stopDiscovery()
    let descriptor = NWBrowser.Descriptor.bonjour(type: FictionaryNetwork.bonjourServiceType, domain: nil)
    let params = NWParameters()
    params.includePeerToPeer = true
    let nwBrowser = NWBrowser(for: descriptor, using: params)

    nwBrowser.stateUpdateHandler = { [weak self] state in
      Task { @MainActor [weak self] in
        guard let self = self else { return }
        switch state {
        case .ready: self.isDiscovering = true
        case .failed, .cancelled: self.isDiscovering = false
        default: break
        }
      }
    }

    nwBrowser.browseResultsChangedHandler = { [weak self] results, _ in
      Task { @MainActor [weak self] in
        guard let self = self else { return }
        var rooms: [DiscoveredRoom] = []
        var map: [String: NWEndpoint] = [:]
        for result in results {
          if case .service(let name, _, _, _) = result.endpoint {
            let parts = name.split(separator: "-", maxSplits: 2).map(String.init)
            let code = parts.count > 1 ? parts[1] : "ROOM"
            let hostName = parts.count > 2 ? parts[2] : name
            rooms.append(
              DiscoveredRoom(
                serviceName: name,
                roomCode: code,
                hostName: hostName,
                endpointDescription: "Bonjour • \(code)"
              )
            )
            map[name] = result.endpoint
          }
        }
        self.endpointByServiceName = map
        self.discoveredRooms = rooms.sorted { $0.hostName < $1.hostName }
      }
    }

    browser = nwBrowser
    nwBrowser.start(queue: networkQueue)
    isDiscovering = true
  }

  public func stopDiscovery() {
    browser?.cancel()
    browser = nil
    isDiscovering = false
  }

  public func connect(
    toDiscovered room: DiscoveredRoom,
    playerName: String,
    avatarEmoji: String,
    avatarColorIndex: Int
  ) {
    guard let endpoint = endpointByServiceName[room.serviceName] else {
      connectionState = .error("Room is no longer available.")
      return
    }
    connect(
      to: endpoint,
      playerName: playerName,
      avatarEmoji: avatarEmoji,
      avatarColorIndex: avatarColorIndex
    )
  }

  public func connectDirect(
    host: String,
    port: UInt16,
    playerName: String,
    avatarEmoji: String,
    avatarColorIndex: Int
  ) {
    guard let nwPort = NWEndpoint.Port(rawValue: port) else {
      connectionState = .error("Invalid port number.")
      return
    }
    let endpoint = NWEndpoint.hostPort(host: NWEndpoint.Host(host), port: nwPort)
    connect(
      to: endpoint,
      playerName: playerName,
      avatarEmoji: avatarEmoji,
      avatarColorIndex: avatarColorIndex
    )
  }

  private func connect(
    to endpoint: NWEndpoint,
    playerName: String,
    avatarEmoji: String,
    avatarColorIndex: Int
  ) {
    disconnect()
    connectionState = .connecting
    receiveBuffer.removeAll()

    let conn = NWConnection(to: endpoint, using: .tcp)
    connection = conn

    conn.stateUpdateHandler = { [weak self] state in
      Task { @MainActor [weak self] in
        guard let self = self, self.connection === conn else { return }
        switch state {
        case .ready:
          let clean = playerName.trimmingCharacters(in: .whitespacesAndNewlines)
          self.send(
            .joinRequest(
              playerName: clean.isEmpty ? "Player" : clean,
              avatarEmoji: avatarEmoji,
              avatarColorIndex: avatarColorIndex
            )
          )
          self.receiveNext(on: conn)
        case .failed(let err):
          self.connectionState = .error(err.localizedDescription)
          self.roomSnapshot = nil
        case .waiting(let err):
          self.connectionState = .error("Waiting for network: \(err.localizedDescription)")
        default:
          break
        }
      }
    }
    conn.start(queue: networkQueue)
  }

  public func sendMarkReady() {
    guard case .connected(let pid) = connectionState else { return }
    send(.markReady(playerId: pid))
  }

  public func sendGuess(chosenExplainerId: String) {
    guard case .connected(let pid) = connectionState else { return }
    send(.submitGuess(guesserId: pid, chosenExplainerId: chosenExplainerId))
  }

  public func disconnect() {
    if case .connected(let pid) = connectionState {
      send(.leaveRoom(playerId: pid))
    }
    connection?.cancel()
    connection = nil
    receiveBuffer.removeAll()
    roomSnapshot = nil
    connectionState = .disconnected
  }

  private func receiveNext(on conn: NWConnection) {
    conn.receive(minimumIncompleteLength: 1, maximumLength: 65536) { [weak self] data, _, isComplete, error in
      Task { @MainActor [weak self] in
        guard let self = self, self.connection === conn else { return }
        if let data = data, !data.isEmpty {
          self.receiveBuffer.append(data)
          while let nl = self.receiveBuffer.firstIndex(of: 0x0A) {
            let line = self.receiveBuffer.prefix(upTo: nl)
            self.receiveBuffer.removeSubrange(...nl)
            guard !line.isEmpty else { continue }
            if let msg = try? FictionaryNetwork.makeDecoder().decode(ServerMessage.self, from: line) {
              self.handleServerMessage(msg)
            }
          }
        }
        if isComplete || error != nil {
          if case .connected = self.connectionState {
            self.connectionState = .error("Disconnected from host.")
          }
          self.roomSnapshot = nil
        } else {
          self.receiveNext(on: conn)
        }
      }
    }
  }

  private func handleServerMessage(_ message: ServerMessage) {
    switch message {
    case .joinAccepted(let pid, let snapshot):
      connectionState = .connected(localPlayerId: pid)
      roomSnapshot = snapshot
    case .joinRejected(let reason):
      connectionState = .error(reason)
      roomSnapshot = nil
      connection?.cancel()
    case .stateUpdate(let snapshot):
      roomSnapshot = snapshot
    case .roomClosed(let reason):
      connectionState = .error(reason)
      roomSnapshot = nil
      connection?.cancel()
    }
  }

  private func send(_ message: ClientMessage) {
    guard let conn = connection,
          var data = try? FictionaryNetwork.makeEncoder().encode(message) else { return }
    data.append(0x0A)
    conn.send(content: data, completion: .idempotent)
  }
}
