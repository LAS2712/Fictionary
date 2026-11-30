import XCTest
@testable import Fictionary

final class FictionaryTests: XCTestCase {

  private func samplePlayers(_ count: Int = 4) -> [Player] {
    (1...count).map { i in
      Player(id: "p\(i)", name: "Player \(i)", avatarColorIndex: i - 1, avatarEmoji: "🦊")
    }
  }

  private func sampleCards() -> [WordCard] {
    (1...12).map { i in
      WordCard(
        id: "c\(i)",
        word: "Word\(i)",
        partOfSpeech: "noun",
        pronunciation: "/wɜːrd/",
        trueDefinition: "Real definition \(i)",
        fakeDefinitions: (1...6).map { f in "Fake \(f) for word \(i)" },
        deckId: "test_deck"
      )
    }
  }

  func testScoringWhenGuesserPicksTruth() {
    let players = samplePlayers(4)
    var state = GameEngine.startMatch(
      players: players,
      deckCards: sampleCards(),
      config: GameConfig(winCondition: .fixedRounds(rotations: 1)),
      mode: .singlePhone,
      startingGuesserIndex: 0
    )

    state = GameEngine.advanceFromWordIntro(state)
    for _ in 0..<3 { state = GameEngine.advanceSinglePhonePeek(state) }
    XCTAssertEqual(state.phase, .guessing)

    let real = state.assignments.first { $0.isRealDefinition }!
    let bluffers = state.assignments.filter { !$0.isRealDefinition }

    state = GameEngine.submitGuess(state, chosenExplainerId: real.playerId)
    XCTAssertEqual(state.phase, .reveal)
    XCTAssertEqual(state.outcome?.guesserCorrect, true)

    let scores = Dictionary(uniqueKeysWithValues: state.players.map { ($0.id, $0.score) })
    XCTAssertEqual(scores[state.guesserId], 2)
    XCTAssertEqual(scores[real.playerId], -1)
    for b in bluffers {
      XCTAssertEqual(scores[b.playerId], 0)
    }
  }

  func testScoringWhenGuesserPicksBluff() {
    let players = samplePlayers(4)
    var state = GameEngine.startMatch(
      players: players,
      deckCards: sampleCards(),
      config: GameConfig(winCondition: .fixedRounds(rotations: 1)),
      mode: .multiPhone,
      startingGuesserIndex: 0
    )

    state = GameEngine.advanceFromWordIntro(state)
    XCTAssertEqual(state.phase, .announcing)

    let real = state.assignments.first { $0.isRealDefinition }!
    let bluffer = state.assignments.first { !$0.isRealDefinition }!

    state = GameEngine.submitGuess(state, chosenExplainerId: bluffer.playerId)
    XCTAssertEqual(state.phase, .reveal)
    XCTAssertEqual(state.outcome?.guesserCorrect, false)

    let scores = Dictionary(uniqueKeysWithValues: state.players.map { ($0.id, $0.score) })
    XCTAssertEqual(scores[state.guesserId], -1)
    XCTAssertEqual(scores[bluffer.playerId], 2)
    XCTAssertEqual(scores[real.playerId], 0)
  }

  func testSanitizeForPlayerHidesSecretTruthBeforeReveal() {
    let players = samplePlayers(4)
    var state = GameEngine.startMatch(
      players: players,
      deckCards: sampleCards(),
      config: GameConfig(),
      mode: .multiPhone,
      startingGuesserIndex: 0
    )
    state = GameEngine.advanceFromWordIntro(state)

    let guesserView = GameEngine.sanitizeForPlayer(state, viewerPlayerId: state.guesserId)
    XCTAssertTrue(guesserView.assignments.allSatisfy { !$0.isRealDefinition })
    XCTAssertTrue(guesserView.assignments.allSatisfy { !$0.definition.isEmpty })
    XCTAssertEqual(guesserView.currentCard.trueDefinition, "")

    let real = state.assignments.first { $0.isRealDefinition }!
    let explainerView = GameEngine.sanitizeForPlayer(state, viewerPlayerId: real.playerId)
    let own = explainerView.assignments.first { $0.playerId == real.playerId }!
    XCTAssertTrue(own.isRealDefinition)
    XCTAssertEqual(own.definition, real.definition)
    for other in explainerView.assignments where other.playerId != real.playerId {
      XCTAssertEqual(other.definition, "")
      XCTAssertFalse(other.isRealDefinition)
    }
  }

  func testCrossPlatformAndroidWireProtocolJsonCompatibility() throws {
    let encoder = FictionaryNetwork.makeEncoder()
    let decoder = FictionaryNetwork.makeDecoder()

    // Exact Android JSON payload for ClientMessage.JoinRequest
    let androidJoinJson = """
    {"type":"join_request","playerName":"Maya","avatarEmoji":"🐙","avatarColorIndex":1}
    """.data(using: .utf8)!
    let decodedJoin = try decoder.decode(ClientMessage.self, from: androidJoinJson)
    XCTAssertEqual(decodedJoin, .joinRequest(playerName: "Maya", avatarEmoji: "🐙", avatarColorIndex: 1))

    // Exact Android JSON payload for WinCondition.TargetScore
    let androidWinJson = """
    {"type":"target_score","points":12}
    """.data(using: .utf8)!
    let decodedWin = try decoder.decode(WinCondition.self, from: androidWinJson)
    XCTAssertEqual(decodedWin, .targetScore(points: 12))

    // Re-encode and verify "type" discriminator matches Android
    let reEncoded = String(data: try encoder.encode(decodedJoin), encoding: .utf8)!
    XCTAssertTrue(reEncoded.contains("\"type\":\"join_request\""))
  }

  @MainActor
  func testAllThreeLanguagesHave50BaseAnd500CombinedUniqueWords() async throws {
    let tempDir = FileManager.default.temporaryDirectory.appendingPathComponent("fict_ios_test_\(UUID().uuidString)")
    try FileManager.default.createDirectory(at: tempDir, withIntermediateDirectories: true)
    defer { try? FileManager.default.removeItem(at: tempDir) }

    let deckRepo = DeckRepository(storageDir: tempDir)
    let billing = LocalPreviewBillingProvider(storageDir: tempDir)
    let store = PackStoreRepository(storageDir: tempDir, deckRepository: deckRepo, billingProvider: billing)

    // 1) Base decks >= 50 per language
    for lang in AppLanguage.allCases {
      let baseWords = deckRepo.builtInDecks.filter { $0.languageCode == lang.code }.flatMap(\.words)
      XCTAssertGreaterThanOrEqual(baseWords.count, 50, "Language \(lang.code) must have >= 50 base words")
    }

    // 2) Install all 27 extension packs
    await store.refreshCatalog()
    XCTAssertEqual(store.catalog.packs.count, 27)
    for entry in store.catalog.packs {
      if case .premium(let productId, _) = entry.priceModel {
        _ = await billing.purchase(productId)
      }
      let res = await store.downloadAndInstallPack(entry)
      XCTAssertNoThrow(try res.get())
    }

    // 3) >= 500 unique words combined per language
    var globalIds = Set<String>()
    for lang in AppLanguage.allCases {
      let words = deckRepo.allDecks.filter { $0.languageCode == lang.code }.flatMap(\.words)
      XCTAssertGreaterThanOrEqual(words.count, 500, "Language \(lang.code) must have >= 500 total words")
      let uniqueNames = Set(words.map { $0.word.trimmingCharacters(in: .whitespacesAndNewlines).lowercased() })
      XCTAssertEqual(words.count, uniqueNames.count, "Duplicate words found in \(lang.code)")
      for card in words {
        XCTAssertTrue(globalIds.insert(card.id).inserted, "Duplicate card ID \(card.id)")
        XCTAssertGreaterThanOrEqual(card.fakeDefinitions.count, 6)
      }
    }
    XCTAssertGreaterThanOrEqual(globalIds.count, 1500)
  }

  @MainActor
  func testConsecutiveMatchesAvoidRepeatingStartingWords() throws {
    let tempDir = FileManager.default.temporaryDirectory.appendingPathComponent("fict_hist_\(UUID().uuidString)")
    try FileManager.default.createDirectory(at: tempDir, withIntermediateDirectories: true)
    defer { try? FileManager.default.removeItem(at: tempDir) }

    let repo = DeckRepository(storageDir: tempDir)
    let cards = repo.getWords(for: repo.activeDeckIds)
    let poolIds = Set(cards.map(\.id))
    let players = samplePlayers(4)

    var openingIds: [String] = []
    for _ in 0..<10 {
      let state = GameEngine.startMatch(
        players: players,
        deckCards: cards,
        config: GameConfig(),
        mode: .singlePhone,
        recentlyUsedWordIds: repo.getPlayedWordIds(),
        lastWordId: repo.getLastPlayedWordId()
      )
      repo.recordWordPlayed(state.currentCard.id, availablePoolIds: poolIds)
      openingIds.append(state.currentCard.id)
    }

    XCTAssertEqual(Set(openingIds).count, 10)
  }
}
