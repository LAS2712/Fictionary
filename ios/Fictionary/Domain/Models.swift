import Foundation

public enum AppLanguage: String, Codable, CaseIterable, Identifiable, Sendable {
  case english = "en"
  case hebrew = "he"
  case german = "de"

  public var id: String { rawValue }
  public var code: String { rawValue }

  public var nativeName: String {
    switch self {
    case .english: return "English"
    case .hebrew: return "עברית"
    case .german: return "Deutsch"
    }
  }

  public var flag: String {
    switch self {
    case .english: return "🇬🇧"
    case .hebrew: return "🇮🇱"
    case .german: return "🇩🇪"
    }
  }

  public var isRtl: Bool {
    self == .hebrew
  }

  public static func fromCode(_ code: String?) -> AppLanguage {
    guard let code = code else { return .english }
    return AppLanguage.allCases.first { $0.code.caseInsensitiveCompare(code) == .orderedSame } ?? .english
  }
}

public enum DeckSource: String, Codable, Sendable {
  case builtIn = "BUILT_IN"
  case downloaded = "DOWNLOADED"
  case custom = "CUSTOM"
}

public struct WordCard: Codable, Identifiable, Equatable, Hashable, Sendable {
  public var id: String
  public var word: String
  public var partOfSpeech: String
  public var pronunciation: String
  public var trueDefinition: String
  public var fakeDefinitions: [String]
  public var deckId: String

  public init(
    id: String,
    word: String,
    partOfSpeech: String,
    pronunciation: String = "",
    trueDefinition: String,
    fakeDefinitions: [String],
    deckId: String
  ) {
    self.id = id
    self.word = word
    self.partOfSpeech = partOfSpeech
    self.pronunciation = pronunciation
    self.trueDefinition = trueDefinition
    self.fakeDefinitions = fakeDefinitions
    self.deckId = deckId
  }

  enum CodingKeys: String, CodingKey {
    case id, word, partOfSpeech, pronunciation, trueDefinition, fakeDefinitions, deckId
  }

  public init(from decoder: Decoder) throws {
    let c = try decoder.container(keyedBy: CodingKeys.self)
    id = try c.decode(String.self, forKey: .id)
    word = try c.decode(String.self, forKey: .word)
    partOfSpeech = try c.decode(String.self, forKey: .partOfSpeech)
    pronunciation = try c.decodeIfPresent(String.self, forKey: .pronunciation) ?? ""
    trueDefinition = try c.decode(String.self, forKey: .trueDefinition)
    fakeDefinitions = try c.decode([String].self, forKey: .fakeDefinitions)
    deckId = try c.decode(String.self, forKey: .deckId)
  }
}

public struct WordDeck: Codable, Identifiable, Equatable, Sendable {
  public var id: String
  public var name: String
  public var description: String
  public var emoji: String
  public var accentColorIndex: Int
  public var isBuiltIn: Bool
  public var words: [WordCard]
  public var languageCode: String
  public var source: DeckSource
  public var packVersion: Int

  public init(
    id: String,
    name: String,
    description: String,
    emoji: String,
    accentColorIndex: Int,
    isBuiltIn: Bool,
    words: [WordCard],
    languageCode: String = AppLanguage.english.code,
    source: DeckSource? = nil,
    packVersion: Int = 1
  ) {
    self.id = id
    self.name = name
    self.description = description
    self.emoji = emoji
    self.accentColorIndex = accentColorIndex
    self.isBuiltIn = isBuiltIn
    self.words = words
    self.languageCode = languageCode
    self.source = source ?? (isBuiltIn ? .builtIn : .custom)
    self.packVersion = packVersion
  }

  enum CodingKeys: String, CodingKey {
    case id, name, description, emoji, accentColorIndex, isBuiltIn, words, languageCode, source, packVersion
  }

  public init(from decoder: Decoder) throws {
    let c = try decoder.container(keyedBy: CodingKeys.self)
    id = try c.decode(String.self, forKey: .id)
    name = try c.decode(String.self, forKey: .name)
    description = try c.decode(String.self, forKey: .description)
    emoji = try c.decode(String.self, forKey: .emoji)
    accentColorIndex = try c.decode(Int.self, forKey: .accentColorIndex)
    isBuiltIn = try c.decode(Bool.self, forKey: .isBuiltIn)
    words = try c.decode([WordCard].self, forKey: .words)
    languageCode = try c.decodeIfPresent(String.self, forKey: .languageCode) ?? AppLanguage.english.code
    source = try c.decodeIfPresent(DeckSource.self, forKey: .source) ?? (isBuiltIn ? .builtIn : .custom)
    packVersion = try c.decodeIfPresent(Int.self, forKey: .packVersion) ?? 1
  }
}

public struct Player: Codable, Identifiable, Equatable, Hashable, Sendable {
  public var id: String
  public var name: String
  public var avatarColorIndex: Int
  public var avatarEmoji: String
  public var score: Int
  public var isHost: Bool
  public var isConnected: Bool

  public init(
    id: String,
    name: String,
    avatarColorIndex: Int,
    avatarEmoji: String,
    score: Int = 0,
    isHost: Bool = false,
    isConnected: Bool = true
  ) {
    self.id = id
    self.name = name
    self.avatarColorIndex = avatarColorIndex
    self.avatarEmoji = avatarEmoji
    self.score = score
    self.isHost = isHost
    self.isConnected = isConnected
  }

  enum CodingKeys: String, CodingKey {
    case id, name, avatarColorIndex, avatarEmoji, score, isHost, isConnected
  }

  public init(from decoder: Decoder) throws {
    let c = try decoder.container(keyedBy: CodingKeys.self)
    id = try c.decode(String.self, forKey: .id)
    name = try c.decode(String.self, forKey: .name)
    avatarColorIndex = try c.decode(Int.self, forKey: .avatarColorIndex)
    avatarEmoji = try c.decode(String.self, forKey: .avatarEmoji)
    score = try c.decodeIfPresent(Int.self, forKey: .score) ?? 0
    isHost = try c.decodeIfPresent(Bool.self, forKey: .isHost) ?? false
    isConnected = try c.decodeIfPresent(Bool.self, forKey: .isConnected) ?? true
  }
}

/// Wire-compatible with Android kotlinx.serialization (`type` discriminator).
public enum WinCondition: Codable, Equatable, Sendable {
  case fixedRounds(rotations: Int)
  case targetScore(points: Int)

  enum CodingKeys: String, CodingKey {
    case type, rotations, points
  }

  public init(from decoder: Decoder) throws {
    let c = try decoder.container(keyedBy: CodingKeys.self)
    let type = try c.decode(String.self, forKey: .type)
    if type.contains("target_score") || type.contains("TargetScore") {
      self = .targetScore(points: try c.decode(Int.self, forKey: .points))
    } else {
      self = .fixedRounds(rotations: try c.decode(Int.self, forKey: .rotations))
    }
  }

  public func encode(to encoder: Encoder) throws {
    var c = encoder.container(keyedBy: CodingKeys.self)
    switch self {
    case .fixedRounds(let rotations):
      try c.encode("fixed_rounds", forKey: .type)
      try c.encode(rotations, forKey: .rotations)
    case .targetScore(let points):
      try c.encode("target_score", forKey: .type)
      try c.encode(points, forKey: .points)
    }
  }
}

public struct GameConfig: Codable, Equatable, Sendable {
  public var winCondition: WinCondition
  public var selectedDeckIds: [String]

  public init(
    winCondition: WinCondition = .fixedRounds(rotations: 2),
    selectedDeckIds: [String] = []
  ) {
    self.winCondition = winCondition
    self.selectedDeckIds = selectedDeckIds
  }
}

public enum GameMode: String, Codable, Sendable {
  case singlePhone = "SINGLE_PHONE"
  case multiPhone = "MULTI_PHONE"
}

public enum RoundPhase: String, Codable, Sendable {
  case wordIntro = "WORD_INTRO"
  case passAndPeek = "PASS_AND_PEEK"
  case announcing = "ANNOUNCING"
  case guessing = "GUESSING"
  case reveal = "REVEAL"
  case gameOver = "GAME_OVER"
}

public struct ExplainerAssignment: Codable, Identifiable, Equatable, Sendable {
  public var id: String { playerId }
  public var playerId: String
  public var playerName: String
  public var avatarColorIndex: Int
  public var avatarEmoji: String
  public var definition: String
  public var isRealDefinition: Bool
  public var hasViewed: Bool

  public init(
    playerId: String,
    playerName: String,
    avatarColorIndex: Int,
    avatarEmoji: String,
    definition: String,
    isRealDefinition: Bool,
    hasViewed: Bool = false
  ) {
    self.playerId = playerId
    self.playerName = playerName
    self.avatarColorIndex = avatarColorIndex
    self.avatarEmoji = avatarEmoji
    self.definition = definition
    self.isRealDefinition = isRealDefinition
    self.hasViewed = hasViewed
  }
}

public struct RoundOutcome: Codable, Equatable, Sendable {
  public var chosenExplainerId: String
  public var realExplainerId: String
  public var guesserCorrect: Bool
  public var scoreDeltas: [String: Int]

  public init(
    chosenExplainerId: String,
    realExplainerId: String,
    guesserCorrect: Bool,
    scoreDeltas: [String: Int]
  ) {
    self.chosenExplainerId = chosenExplainerId
    self.realExplainerId = realExplainerId
    self.guesserCorrect = guesserCorrect
    self.scoreDeltas = scoreDeltas
  }
}

public struct PlayerStats: Codable, Equatable, Sendable {
  public var correctGuesses: Int
  public var successfulBluffs: Int
  public var caughtTellingTruth: Int

  public init(
    correctGuesses: Int = 0,
    successfulBluffs: Int = 0,
    caughtTellingTruth: Int = 0
  ) {
    self.correctGuesses = correctGuesses
    self.successfulBluffs = successfulBluffs
    self.caughtTellingTruth = caughtTellingTruth
  }
}

public struct GameState: Codable, Equatable, Sendable {
  public var mode: GameMode
  public var config: GameConfig
  public var players: [Player]
  public var roundNumber: Int
  public var guesserIndex: Int
  public var currentCard: WordCard
  public var assignments: [ExplainerAssignment]
  public var currentPeekIndex: Int
  public var phase: RoundPhase
  public var outcome: RoundOutcome?
  public var isSuddenDeath: Bool
  public var stats: [String: PlayerStats]
  public var usedWordIds: [String]
  public var allDeckCards: [WordCard]

  public var guesser: Player {
    let idx = max(0, min(guesserIndex, players.count - 1))
    return players[idx]
  }

  public var guesserId: String { guesser.id }

  public var totalPlannedRounds: Int? {
    switch config.winCondition {
    case .fixedRounds(let rotations): return rotations * players.count
    case .targetScore: return nil
    }
  }

  public var isMatchOverAfterReveal: Bool {
    let maxScore = players.map(\.score).max() ?? 0
    let leadersCount = players.filter { $0.score == maxScore }.count
    switch config.winCondition {
    case .fixedRounds(let rotations):
      return roundNumber >= rotations * players.count
    case .targetScore(let target):
      return maxScore >= target && leadersCount == 1
    }
  }

  public var rankedPlayers: [Player] {
    players.sorted { a, b in
      if a.score != b.score { return a.score > b.score }
      let aBluffs = stats[a.id]?.successfulBluffs ?? 0
      let bBluffs = stats[b.id]?.successfulBluffs ?? 0
      if aBluffs != bBluffs { return aBluffs > bBluffs }
      let aTruths = stats[a.id]?.correctGuesses ?? 0
      let bTruths = stats[b.id]?.correctGuesses ?? 0
      if aTruths != bTruths { return aTruths > bTruths }
      return a.name < b.name
    }
  }
}
