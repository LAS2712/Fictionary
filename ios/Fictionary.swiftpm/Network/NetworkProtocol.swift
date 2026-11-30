import Foundation
import Darwin

public enum FictionaryNetwork {
  public static let bonjourServiceType = "_fictionary._tcp"
  public static let defaultPort: UInt16 = 45721

  public static func makeEncoder() -> JSONEncoder {
    JSONEncoder()
  }

  public static func makeDecoder() -> JSONDecoder {
    JSONDecoder()
  }

  public static func generateRoomCode() -> String {
    let chars = Array("ABCDEFGHJKLMNPQRSTUVWXYZ23456789")
    return String((0..<4).map { _ in chars.randomElement()! })
  }

  public static func findLocalIPv4Address() -> String {
    var ifaddr: UnsafeMutablePointer<ifaddrs>?
    guard getifaddrs(&ifaddr) == 0, let first = ifaddr else { return "127.0.0.1" }
    defer { freeifaddrs(ifaddr) }

    var candidates: [(Int, String)] = []
    var ptr: UnsafeMutablePointer<ifaddrs>? = first
    while let current = ptr {
      let flags = Int32(current.pointee.ifa_flags)
      let isUp = (flags & IFF_UP) != 0
      let isLoopback = (flags & IFF_LOOPBACK) != 0
      if isUp && !isLoopback, let sa = current.pointee.ifa_addr, sa.pointee.sa_family == UInt8(AF_INET) {
        let name = String(cString: current.pointee.ifa_name)
        var addr = sa.withMemoryRebound(to: sockaddr_in.self, capacity: 1) { $0.pointee.sin_addr }
        var buffer = [CChar](repeating: 0, count: Int(INET_ADDRSTRLEN))
        if inet_ntop(AF_INET, &addr, &buffer, socklen_t(INET_ADDRSTRLEN)) != nil {
          let ip = String(cString: buffer)
          let priority: Int
          if name == "en0" { priority = 0 }
          else if name.hasPrefix("bridge") { priority = 1 }
          else if name.hasPrefix("en") { priority = 2 }
          else { priority = 3 }
          candidates.append((priority, ip))
        }
      }
      ptr = current.pointee.ifa_next
    }
    return candidates.min(by: { $0.0 < $1.0 })?.1 ?? "127.0.0.1"
  }

  public static func parseDirectAddress(_ raw: String) -> (String, UInt16)? {
    let trimmed = raw.trimmingCharacters(in: .whitespacesAndNewlines)
    guard !trimmed.isEmpty else { return nil }
    let parts = trimmed.split(separator: ":").map(String.init)
    switch parts.count {
    case 1:
      return (parts[0], defaultPort)
    case 2:
      guard let port = UInt16(parts[1]), port > 0 else { return nil }
      return (parts[0], port)
    default:
      return nil
    }
  }
}

public struct RoomSnapshot: Codable, Equatable, Sendable {
  public var roomCode: String
  public var hostAddress: String
  public var hostPort: Int
  public var lobbyPlayers: [Player]
  public var config: GameConfig
  public var selectedDeckSummary: String
  public var gameState: GameState?

  public init(
    roomCode: String,
    hostAddress: String,
    hostPort: Int,
    lobbyPlayers: [Player],
    config: GameConfig,
    selectedDeckSummary: String,
    gameState: GameState? = nil
  ) {
    self.roomCode = roomCode
    self.hostAddress = hostAddress
    self.hostPort = hostPort
    self.lobbyPlayers = lobbyPlayers
    self.config = config
    self.selectedDeckSummary = selectedDeckSummary
    self.gameState = gameState
  }
}

/// Wire-compatible with Android ClientMessage (`type` discriminator).
public enum ClientMessage: Codable, Equatable, Sendable {
  case joinRequest(playerName: String, avatarEmoji: String, avatarColorIndex: Int)
  case markReady(playerId: String)
  case submitGuess(guesserId: String, chosenExplainerId: String)
  case leaveRoom(playerId: String)

  enum CodingKeys: String, CodingKey {
    case type, playerName, avatarEmoji, avatarColorIndex, playerId, guesserId, chosenExplainerId
  }

  public init(from decoder: Decoder) throws {
    let c = try decoder.container(keyedBy: CodingKeys.self)
    let type = try c.decode(String.self, forKey: .type)
    switch type {
    case "join_request":
      self = .joinRequest(
        playerName: try c.decode(String.self, forKey: .playerName),
        avatarEmoji: try c.decode(String.self, forKey: .avatarEmoji),
        avatarColorIndex: try c.decode(Int.self, forKey: .avatarColorIndex)
      )
    case "mark_ready":
      self = .markReady(playerId: try c.decode(String.self, forKey: .playerId))
    case "submit_guess":
      self = .submitGuess(
        guesserId: try c.decode(String.self, forKey: .guesserId),
        chosenExplainerId: try c.decode(String.self, forKey: .chosenExplainerId)
      )
    case "leave_room":
      self = .leaveRoom(playerId: try c.decode(String.self, forKey: .playerId))
    default:
      throw DecodingError.dataCorruptedError(forKey: .type, in: c, debugDescription: "Unknown ClientMessage type \(type)")
    }
  }

  public func encode(to encoder: Encoder) throws {
    var c = encoder.container(keyedBy: CodingKeys.self)
    switch self {
    case .joinRequest(let name, let emoji, let color):
      try c.encode("join_request", forKey: .type)
      try c.encode(name, forKey: .playerName)
      try c.encode(emoji, forKey: .avatarEmoji)
      try c.encode(color, forKey: .avatarColorIndex)
    case .markReady(let pid):
      try c.encode("mark_ready", forKey: .type)
      try c.encode(pid, forKey: .playerId)
    case .submitGuess(let guesserId, let chosenId):
      try c.encode("submit_guess", forKey: .type)
      try c.encode(guesserId, forKey: .guesserId)
      try c.encode(chosenId, forKey: .chosenExplainerId)
    case .leaveRoom(let pid):
      try c.encode("leave_room", forKey: .type)
      try c.encode(pid, forKey: .playerId)
    }
  }
}

/// Wire-compatible with Android ServerMessage (`type` discriminator).
public enum ServerMessage: Codable, Equatable, Sendable {
  case joinAccepted(assignedPlayerId: String, snapshot: RoomSnapshot)
  case joinRejected(reason: String)
  case stateUpdate(snapshot: RoomSnapshot)
  case roomClosed(reason: String)

  enum CodingKeys: String, CodingKey {
    case type, assignedPlayerId, snapshot, reason
  }

  public init(from decoder: Decoder) throws {
    let c = try decoder.container(keyedBy: CodingKeys.self)
    let type = try c.decode(String.self, forKey: .type)
    switch type {
    case "join_accepted":
      self = .joinAccepted(
        assignedPlayerId: try c.decode(String.self, forKey: .assignedPlayerId),
        snapshot: try c.decode(RoomSnapshot.self, forKey: .snapshot)
      )
    case "join_rejected":
      self = .joinRejected(reason: try c.decode(String.self, forKey: .reason))
    case "state_update":
      self = .stateUpdate(snapshot: try c.decode(RoomSnapshot.self, forKey: .snapshot))
    case "room_closed":
      self = .roomClosed(reason: try c.decode(String.self, forKey: .reason))
    default:
      throw DecodingError.dataCorruptedError(forKey: .type, in: c, debugDescription: "Unknown ServerMessage type \(type)")
    }
  }

  public func encode(to encoder: Encoder) throws {
    var c = encoder.container(keyedBy: CodingKeys.self)
    switch self {
    case .joinAccepted(let pid, let snapshot):
      try c.encode("join_accepted", forKey: .type)
      try c.encode(pid, forKey: .assignedPlayerId)
      try c.encode(snapshot, forKey: .snapshot)
    case .joinRejected(let reason):
      try c.encode("join_rejected", forKey: .type)
      try c.encode(reason, forKey: .reason)
    case .stateUpdate(let snapshot):
      try c.encode("state_update", forKey: .type)
      try c.encode(snapshot, forKey: .snapshot)
    case .roomClosed(let reason):
      try c.encode("room_closed", forKey: .type)
      try c.encode(reason, forKey: .reason)
    }
  }
}

public struct DiscoveredRoom: Identifiable, Equatable, Sendable {
  public var id: String { serviceName }
  public let serviceName: String
  public let roomCode: String
  public let hostName: String
  public let endpointDescription: String
}
