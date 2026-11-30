#if DEBUG
import Foundation
import SwiftUI

/// Isolated sample data & view-model builders for SwiftUI Canvas / Swift Playgrounds previews.
/// Never hits live disk storage or network endpoints.
@MainActor
enum PreviewData {
  static let samplePlayers: [Player] = [
    Player(id: "p1", name: "Alex", avatarColorIndex: 0, avatarEmoji: "🦊", score: 4, isHost: true),
    Player(id: "p2", name: "Maya", avatarColorIndex: 1, avatarEmoji: "🐙", score: 2),
    Player(id: "p3", name: "Sam", avatarColorIndex: 2, avatarEmoji: "🦉", score: 1),
    Player(id: "p4", name: "Jordan", avatarColorIndex: 3, avatarEmoji: "🦁", score: -1),
  ]

  static let sampleCard: WordCard = WordCard(
    id: "preview_zarf",
    word: "Zarf",
    partOfSpeech: "noun",
    pronunciation: "/zɑːrf/",
    trueDefinition: "A decorative holder or insulating sleeve placed around a hot, handleless coffee cup to protect the drinker's fingers.",
    fakeDefinitions: [
      "The thin papery skin that flakes off a roasted hazelnut when rubbed between the palms.",
      "A brass shoehorn fitted with a hooked tip for fastening tall leather boots.",
      "The narrow wooden rail nailed beneath a chalkboard to catch falling chalk dust.",
      "A weighted cloth ribbon sewn into the hem of a theater curtain to keep it hanging straight."
    ],
    deckId: "builtin_en_everyday"
  )

  static let sampleAssignments: [ExplainerAssignment] = [
    ExplainerAssignment(
      playerId: "p2",
      playerName: "Maya",
      avatarColorIndex: 1,
      avatarEmoji: "🐙",
      definition: sampleCard.trueDefinition,
      isRealDefinition: true,
      hasViewed: true
    ),
    ExplainerAssignment(
      playerId: "p3",
      playerName: "Sam",
      avatarColorIndex: 2,
      avatarEmoji: "🦉",
      definition: sampleCard.fakeDefinitions[0],
      isRealDefinition: false,
      hasViewed: true
    ),
    ExplainerAssignment(
      playerId: "p4",
      playerName: "Jordan",
      avatarColorIndex: 3,
      avatarEmoji: "🦁",
      definition: sampleCard.fakeDefinitions[1],
      isRealDefinition: false,
      hasViewed: false
    ),
  ]

  static func sampleGameState(phase: RoundPhase = .wordIntro, guesserCorrect: Bool = true) -> GameState {
    let outcome: RoundOutcome? = (phase == .reveal || phase == .gameOver)
      ? RoundOutcome(
          chosenExplainerId: guesserCorrect ? "p2" : "p3",
          realExplainerId: "p2",
          guesserCorrect: guesserCorrect,
          scoreDeltas: guesserCorrect ? ["p1": 2, "p2": -1] : ["p1": -1, "p3": 2]
        )
      : nil

    return GameState(
      mode: .singlePhone,
      config: GameConfig(winCondition: .fixedRounds(rotations: 2), selectedDeckIds: ["builtin_en_everyday"]),
      players: samplePlayers,
      roundNumber: 3,
      guesserIndex: 0,
      currentCard: sampleCard,
      assignments: sampleAssignments,
      currentPeekIndex: 0,
      phase: phase,
      outcome: outcome,
      isSuddenDeath: false,
      stats: [
        "p1": PlayerStats(correctGuesses: 2, successfulBluffs: 1, caughtTellingTruth: 0),
        "p2": PlayerStats(correctGuesses: 1, successfulBluffs: 2, caughtTellingTruth: 1),
        "p3": PlayerStats(correctGuesses: 0, successfulBluffs: 1, caughtTellingTruth: 0),
        "p4": PlayerStats(correctGuesses: 0, successfulBluffs: 0, caughtTellingTruth: 1),
      ],
      usedWordIds: [sampleCard.id],
      allDeckCards: FallbackStarterDecks.all.flatMap(\.words)
    )
  }

  static func makeDeckRepo(language: AppLanguage = .english) -> DeckRepository {
    let tempDir = FileManager.default.temporaryDirectory
      .appendingPathComponent("FictionaryPreview_\(language.code)", isDirectory: true)
    let repo = DeckRepository(storageDir: tempDir)
    repo.setAppLanguage(language)
    return repo
  }

  static func makeBillingProvider() -> LocalPreviewBillingProvider {
    let tempDir = FileManager.default.temporaryDirectory
      .appendingPathComponent("FictionaryPreviewBilling", isDirectory: true)
    return LocalPreviewBillingProvider(storageDir: tempDir)
  }

  static func makePackStore(language: AppLanguage = .english) -> PackStoreRepository {
    let repo = makeDeckRepo(language: language)
    let billing = makeBillingProvider()
    let tempDir = FileManager.default.temporaryDirectory
      .appendingPathComponent("FictionaryPreviewStore_\(language.code)", isDirectory: true)
    return PackStoreRepository(storageDir: tempDir, deckRepository: repo, billingProvider: billing)
  }

  static func makeDependencies(language: AppLanguage = .english) -> AppDependencies {
    let repo = makeDeckRepo(language: language)
    let billing = makeBillingProvider()
    let tempDir = FileManager.default.temporaryDirectory
      .appendingPathComponent("FictionaryPreviewStore_\(language.code)", isDirectory: true)
    let store = PackStoreRepository(storageDir: tempDir, deckRepository: repo, billingProvider: billing)
    return AppDependencies(deckRepo: repo, billingProvider: billing, packStore: store)
  }

  static func makeSinglePhoneVM(phase: RoundPhase? = nil, guesserCorrect: Bool = true) -> SinglePhoneViewModel {
    let vm = SinglePhoneViewModel()
    if let phase = phase {
      vm.gameState = sampleGameState(phase: phase, guesserCorrect: guesserCorrect)
    }
    return vm
  }
}
#endif
