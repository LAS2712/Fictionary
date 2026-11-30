import Foundation

public enum GameEngine {
  public static let minPlayers = 3
  public static let maxPlayers = 8
  public static let pointsGuesserCorrect = 2
  public static let pointsTruthExplainerCaught = -1
  public static let pointsGuesserWrong = -1
  public static let pointsBluffExplainerWin = 2

  public static func startMatch<R: RandomNumberGenerator>(
    players: [Player],
    deckCards: [WordCard],
    config: GameConfig,
    mode: GameMode,
    recentlyUsedWordIds: Set<String> = [],
    lastWordId: String? = nil,
    startingGuesserIndex: Int? = nil,
    rng: inout R
  ) -> GameState {
    precondition(players.count >= minPlayers, "Need at least \(minPlayers) players.")
    precondition(!deckCards.isEmpty, "Need at least one word card.")

    let resetPlayers = players.map { p in
      Player(
        id: p.id,
        name: p.name,
        avatarColorIndex: p.avatarColorIndex,
        avatarEmoji: p.avatarEmoji,
        score: 0,
        isHost: p.isHost,
        isConnected: p.isConnected
      )
    }
    var initialStats: [String: PlayerStats] = [:]
    for p in resetPlayers { initialStats[p.id] = PlayerStats() }

    let shuffledCards = deckCards.shuffled(using: &rng)
    let initialGuesser = (startingGuesserIndex ?? Int.random(in: 0..<resetPlayers.count, using: &rng))
      .clamped(to: 0...(resetPlayers.count - 1))

    let firstCard = pickNextCard(
      allCards: shuffledCards,
      usedIds: recentlyUsedWordIds,
      lastWordId: lastWordId,
      explainerCount: resetPlayers.count - 1,
      rng: &rng
    )
    let assignments = dealDefinitions(
      players: resetPlayers,
      guesserIndex: initialGuesser,
      card: firstCard,
      rng: &rng
    )

    var usedList = Array(recentlyUsedWordIds)
    if !usedList.contains(firstCard.id) { usedList.append(firstCard.id) }

    return GameState(
      mode: mode,
      config: config,
      players: resetPlayers,
      roundNumber: 1,
      guesserIndex: initialGuesser,
      currentCard: firstCard,
      assignments: assignments,
      currentPeekIndex: 0,
      phase: .wordIntro,
      outcome: nil,
      isSuddenDeath: false,
      stats: initialStats,
      usedWordIds: usedList,
      allDeckCards: shuffledCards
    )
  }

  public static func startMatch(
    players: [Player],
    deckCards: [WordCard],
    config: GameConfig,
    mode: GameMode,
    recentlyUsedWordIds: Set<String> = [],
    lastWordId: String? = nil,
    startingGuesserIndex: Int? = nil
  ) -> GameState {
    var rng = SystemRandomNumberGenerator()
    return startMatch(
      players: players,
      deckCards: deckCards,
      config: config,
      mode: mode,
      recentlyUsedWordIds: recentlyUsedWordIds,
      lastWordId: lastWordId,
      startingGuesserIndex: startingGuesserIndex,
      rng: &rng
    )
  }

  public static func advanceFromWordIntro(_ state: GameState) -> GameState {
    guard state.phase == .wordIntro else { return state }
    var next = state
    next.phase = (state.mode == .singlePhone) ? .passAndPeek : .announcing
    next.currentPeekIndex = 0
    return next
  }

  public static func markExplainerReady(_ state: GameState, playerId: String) -> GameState {
    var next = state
    next.assignments = state.assignments.map { a in
      guard a.playerId == playerId else { return a }
      var copy = a
      copy.hasViewed = true
      return copy
    }
    return next
  }

  public static func advanceSinglePhonePeek(_ state: GameState) -> GameState {
    guard state.phase == .passAndPeek else { return state }
    var next = state
    if state.currentPeekIndex < next.assignments.count {
      next.assignments[state.currentPeekIndex].hasViewed = true
    }
    let nextIdx = state.currentPeekIndex + 1
    if nextIdx < next.assignments.count {
      next.currentPeekIndex = nextIdx
    } else {
      next.phase = .guessing
    }
    return next
  }

  public static func submitGuess(_ state: GameState, chosenExplainerId: String) -> GameState {
    guard state.phase == .guessing || state.phase == .announcing else { return state }
    guard let chosen = state.assignments.first(where: { $0.playerId == chosenExplainerId }),
          let real = state.assignments.first(where: { $0.isRealDefinition }) else {
      return state
    }

    let guesserId = state.guesserId
    let guesserCorrect = (chosen.playerId == real.playerId)

    let scoreDeltas: [String: Int] = guesserCorrect
      ? [guesserId: pointsGuesserCorrect, real.playerId: pointsTruthExplainerCaught]
      : [guesserId: pointsGuesserWrong, chosen.playerId: pointsBluffExplainerWin]

    var next = state
    next.players = state.players.map { p in
      var copy = p
      copy.score += (scoreDeltas[p.id] ?? 0)
      return copy
    }

    if guesserCorrect {
      var gStats = next.stats[guesserId] ?? PlayerStats()
      gStats.correctGuesses += 1
      next.stats[guesserId] = gStats

      var rStats = next.stats[real.playerId] ?? PlayerStats()
      rStats.caughtTellingTruth += 1
      next.stats[real.playerId] = rStats
    } else {
      var cStats = next.stats[chosen.playerId] ?? PlayerStats()
      cStats.successfulBluffs += 1
      next.stats[chosen.playerId] = cStats
    }

    next.outcome = RoundOutcome(
      chosenExplainerId: chosen.playerId,
      realExplainerId: real.playerId,
      guesserCorrect: guesserCorrect,
      scoreDeltas: scoreDeltas
    )
    next.phase = .reveal
    return next
  }

  public static func nextRoundOrFinish<R: RandomNumberGenerator>(
    _ state: GameState,
    rng: inout R
  ) -> GameState {
    guard state.phase == .reveal else { return state }
    if state.isMatchOverAfterReveal {
      var done = state
      done.phase = .gameOver
      return done
    }

    let nextGuesserIndex = (state.guesserIndex + 1) % state.players.count
    let maxScore = state.players.map(\.score).max() ?? 0
    let suddenDeath: Bool
    switch state.config.winCondition {
    case .targetScore(let pts): suddenDeath = maxScore >= pts
    case .fixedRounds: suddenDeath = false
    }

    let usedSet = Set(state.usedWordIds)
    let nextCard = pickNextCard(
      allCards: state.allDeckCards,
      usedIds: usedSet,
      lastWordId: state.currentCard.id,
      explainerCount: state.players.count - 1,
      rng: &rng
    )
    let nextUsed = usedSet.count >= state.allDeckCards.count
      ? [nextCard.id]
      : (state.usedWordIds + [nextCard.id])

    let assignments = dealDefinitions(
      players: state.players,
      guesserIndex: nextGuesserIndex,
      card: nextCard,
      rng: &rng
    )

    var next = state
    next.roundNumber += 1
    next.guesserIndex = nextGuesserIndex
    next.currentCard = nextCard
    next.assignments = assignments
    next.currentPeekIndex = 0
    next.phase = .wordIntro
    next.outcome = nil
    next.isSuddenDeath = suddenDeath
    next.usedWordIds = nextUsed
    return next
  }

  public static func nextRoundOrFinish(_ state: GameState) -> GameState {
    var rng = SystemRandomNumberGenerator()
    return nextRoundOrFinish(state, rng: &rng)
  }

  public static func playAgain(
    _ state: GameState,
    deckCards: [WordCard]? = nil,
    recentlyUsedWordIds: Set<String>? = nil,
    lastWordId: String? = nil
  ) -> GameState {
    startMatch(
      players: state.players,
      deckCards: deckCards ?? state.allDeckCards,
      config: state.config,
      mode: state.mode,
      recentlyUsedWordIds: recentlyUsedWordIds ?? Set(state.usedWordIds),
      lastWordId: lastWordId ?? state.currentCard.id
    )
  }

  /// Privacy-sanitized snapshot for Multi-Phone LAN broadcast (matches Android).
  public static func sanitizeForPlayer(_ state: GameState, viewerPlayerId: String) -> GameState {
    let revealAnswers = (state.phase == .reveal || state.phase == .gameOver)
    var copy = state
    if !revealAnswers {
      copy.currentCard = WordCard(
        id: state.currentCard.id,
        word: state.currentCard.word,
        partOfSpeech: state.currentCard.partOfSpeech,
        pronunciation: state.currentCard.pronunciation,
        trueDefinition: "",
        fakeDefinitions: [],
        deckId: state.currentCard.deckId
      )
      let viewerIsGuesser = (viewerPlayerId == state.guesserId)
      copy.assignments = state.assignments.map { a in
        if a.playerId == viewerPlayerId {
          return a
        } else if viewerIsGuesser {
          var masked = a
          masked.isRealDefinition = false
          return masked
        } else {
          var hidden = a
          hidden.definition = ""
          hidden.isRealDefinition = false
          return hidden
        }
      }
    }
    copy.allDeckCards = []
    copy.usedWordIds = []
    return copy
  }

  static func pickNextCard<R: RandomNumberGenerator>(
    allCards: [WordCard],
    usedIds: Set<String>,
    lastWordId: String?,
    explainerCount: Int,
    rng: inout R
  ) -> WordCard {
    let neededFakes = max(1, explainerCount - 1)
    let unused = allCards.filter { !usedIds.contains($0.id) }
    let pool: [WordCard]
    if !unused.isEmpty {
      pool = unused
    } else if let lastWordId = lastWordId, allCards.count > 1 {
      let withoutLast = allCards.filter { $0.id != lastWordId }
      pool = withoutLast.isEmpty ? allCards : withoutLast
    } else {
      pool = allCards
    }
    let richEnough = pool.filter { $0.fakeDefinitions.count >= neededFakes }
    let candidates = richEnough.isEmpty ? pool : richEnough
    return candidates[Int.random(in: 0..<candidates.count, using: &rng)]
  }

  static func dealDefinitions<R: RandomNumberGenerator>(
    players: [Player],
    guesserIndex: Int,
    card: WordCard,
    rng: inout R
  ) -> [ExplainerAssignment] {
    let explainers = players.enumerated().compactMap { $0.offset == guesserIndex ? nil : $0.element }
    let neededFakes = max(0, explainers.count - 1)
    let shuffledFakes = card.fakeDefinitions
      .filter { !$0.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty }
      .shuffled(using: &rng)

    var selectedFakes: [String] = []
    if !shuffledFakes.isEmpty {
      for i in 0..<neededFakes {
        selectedFakes.append(shuffledFakes[i % shuffledFakes.count])
      }
    } else {
      for i in 0..<neededFakes {
        selectedFakes.append("A fabricated definition #\(i + 1).")
      }
    }

    var pool: [(String, Bool)] = [(card.trueDefinition, true)]
    for f in selectedFakes { pool.append((f, false)) }
    pool.shuffle(using: &rng)

    return zip(explainers, pool).map { player, pair in
      ExplainerAssignment(
        playerId: player.id,
        playerName: player.name,
        avatarColorIndex: player.avatarColorIndex,
        avatarEmoji: player.avatarEmoji,
        definition: pair.0,
        isRealDefinition: pair.1,
        hasViewed: false
      )
    }
  }
}

private extension Int {
  func clamped(to range: ClosedRange<Int>) -> Int {
    Swift.min(Swift.max(self, range.lowerBound), range.upperBound)
  }
}
