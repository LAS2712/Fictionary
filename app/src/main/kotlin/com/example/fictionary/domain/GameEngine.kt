package com.example.fictionary.domain

import java.security.SecureRandom
import kotlin.random.Random
import kotlin.random.asKotlinRandom

object GameEngine {

  const val MIN_PLAYERS = 3
  const val MAX_PLAYERS = 8
  const val POINTS_GUESSER_CORRECT = 2
  const val POINTS_TRUTH_EXPLAINER_CAUGHT = -1
  const val POINTS_GUESSER_WRONG = -1
  const val POINTS_BLUFF_EXPLAINER_WIN = 2

  fun secureRandom(): Random = SecureRandom().asKotlinRandom()

  fun startMatch(
    players: List<Player>,
    deckCards: List<WordCard>,
    config: GameConfig,
    mode: GameMode,
    random: Random = secureRandom(),
    recentlyUsedWordIds: Set<String> = emptySet(),
    lastWordId: String? = null,
    startingGuesserIndex: Int = 0,
  ): GameState {
    require(players.size >= MIN_PLAYERS) { "Need at least $MIN_PLAYERS players to play Fictionary." }
    require(deckCards.isNotEmpty()) { "Need at least one word card to play." }

    val resetPlayers = players.map { it.copy(score = 0) }
    val initialStats = resetPlayers.associate { it.id to PlayerStats() }
    val shuffledCards = deckCards.shuffled(random)
    val initialGuesser = startingGuesserIndex.coerceIn(0, resetPlayers.lastIndex)
    val firstCard = pickNextCard(
      allCards = shuffledCards,
      usedIds = recentlyUsedWordIds,
      lastWordId = lastWordId,
      explainerCount = resetPlayers.size - 1,
      random = random,
    )
    val assignments = dealDefinitions(
      players = resetPlayers,
      guesserIndex = initialGuesser,
      card = firstCard,
      random = random,
    )

    return GameState(
      mode = mode,
      config = config,
      players = resetPlayers,
      roundNumber = 1,
      guesserIndex = initialGuesser,
      currentCard = firstCard,
      assignments = assignments,
      currentPeekIndex = 0,
      phase = RoundPhase.WORD_INTRO,
      outcome = null,
      isSuddenDeath = false,
      stats = initialStats,
      usedWordIds = (recentlyUsedWordIds + firstCard.id).toList(),
      allDeckCards = shuffledCards,
    )
  }

  fun advanceFromWordIntro(state: GameState): GameState {
    if (state.phase != RoundPhase.WORD_INTRO) return state
    val nextPhase = when (state.mode) {
      GameMode.SINGLE_PHONE -> RoundPhase.PASS_AND_PEEK
      GameMode.MULTI_PHONE -> RoundPhase.ANNOUNCING
    }
    return state.copy(
      phase = nextPhase,
      currentPeekIndex = 0,
    )
  }

  fun markExplainerReady(state: GameState, playerId: String): GameState {
    val updatedAssignments = state.assignments.map { assignment ->
      if (assignment.playerId == playerId) {
        assignment.copy(hasViewed = true)
      } else {
        assignment
      }
    }
    return state.copy(assignments = updatedAssignments)
  }

  fun advanceSinglePhonePeek(state: GameState): GameState {
    if (state.phase != RoundPhase.PASS_AND_PEEK) return state
    val currentExplainer = state.assignments.getOrNull(state.currentPeekIndex)
    val updatedAssignments = if (currentExplainer != null) {
      state.assignments.mapIndexed { idx, assignment ->
        if (idx == state.currentPeekIndex) assignment.copy(hasViewed = true) else assignment
      }
    } else {
      state.assignments
    }

    val nextIndex = state.currentPeekIndex + 1
    return if (nextIndex < updatedAssignments.size) {
      state.copy(
        assignments = updatedAssignments,
        currentPeekIndex = nextIndex,
      )
    } else {
      state.copy(
        assignments = updatedAssignments,
        phase = RoundPhase.GUESSING,
      )
    }
  }

  fun submitGuess(state: GameState, chosenExplainerId: String): GameState {
    if (state.phase != RoundPhase.GUESSING && state.phase != RoundPhase.ANNOUNCING) return state
    val chosen = state.assignments.firstOrNull { it.playerId == chosenExplainerId } ?: return state
    val real = state.assignments.firstOrNull { it.isRealDefinition } ?: return state
    val guesserId = state.guesserId
    val guesserCorrect = chosen.playerId == real.playerId

    val scoreDeltas = if (guesserCorrect) {
      mapOf(
        guesserId to POINTS_GUESSER_CORRECT,
        real.playerId to POINTS_TRUTH_EXPLAINER_CAUGHT,
      )
    } else {
      mapOf(
        guesserId to POINTS_GUESSER_WRONG,
        chosen.playerId to POINTS_BLUFF_EXPLAINER_WIN,
      )
    }

    val updatedPlayers = state.players.map { player ->
      val delta = scoreDeltas[player.id] ?: 0
      if (delta != 0) player.copy(score = player.score + delta) else player
    }

    val updatedStats = state.stats.toMutableMap()
    if (guesserCorrect) {
      val gStats = updatedStats[guesserId] ?: PlayerStats()
      updatedStats[guesserId] = gStats.copy(correctGuesses = gStats.correctGuesses + 1)
      val rStats = updatedStats[real.playerId] ?: PlayerStats()
      updatedStats[real.playerId] = rStats.copy(caughtTellingTruth = rStats.caughtTellingTruth + 1)
    } else {
      val cStats = updatedStats[chosen.playerId] ?: PlayerStats()
      updatedStats[chosen.playerId] = cStats.copy(successfulBluffs = cStats.successfulBluffs + 1)
    }

    val outcome = RoundOutcome(
      chosenExplainerId = chosen.playerId,
      realExplainerId = real.playerId,
      guesserCorrect = guesserCorrect,
      scoreDeltas = scoreDeltas,
    )

    return state.copy(
      players = updatedPlayers,
      phase = RoundPhase.REVEAL,
      outcome = outcome,
      stats = updatedStats,
    )
  }

  fun nextRoundOrFinish(
    state: GameState,
    random: Random = secureRandom(),
  ): GameState {
    if (state.phase != RoundPhase.REVEAL) return state

    if (state.isMatchOverAfterReveal) {
      return state.copy(phase = RoundPhase.GAME_OVER)
    }

    val nextGuesserIndex = (state.guesserIndex + 1) % state.players.size
    val maxScore = state.players.maxOfOrNull { it.score } ?: 0
    val suddenDeath = when (val wc = state.config.winCondition) {
      is WinCondition.TargetScore -> maxScore >= wc.points
      is WinCondition.FixedRounds -> false
    }

    val usedSet = state.usedWordIds.toSet()
    val nextCard = pickNextCard(
      allCards = state.allDeckCards,
      usedIds = usedSet,
      lastWordId = state.currentCard.id,
      explainerCount = state.players.size - 1,
      random = random,
    )
    val nextUsed = if (usedSet.size >= state.allDeckCards.size) {
      listOf(nextCard.id)
    } else {
      state.usedWordIds + nextCard.id
    }

    val assignments = dealDefinitions(
      players = state.players,
      guesserIndex = nextGuesserIndex,
      card = nextCard,
      random = random,
    )

    return state.copy(
      roundNumber = state.roundNumber + 1,
      guesserIndex = nextGuesserIndex,
      currentCard = nextCard,
      assignments = assignments,
      currentPeekIndex = 0,
      phase = RoundPhase.WORD_INTRO,
      outcome = null,
      isSuddenDeath = suddenDeath,
      usedWordIds = nextUsed,
    )
  }

  fun playAgain(
    state: GameState,
    deckCards: List<WordCard> = state.allDeckCards,
    random: Random = secureRandom(),
    recentlyUsedWordIds: Set<String> = state.usedWordIds.toSet(),
    lastWordId: String? = state.currentCard.id,
  ): GameState {
    return startMatch(
      players = state.players,
      deckCards = deckCards,
      config = state.config,
      mode = state.mode,
      random = random,
      recentlyUsedWordIds = recentlyUsedWordIds,
      lastWordId = lastWordId,
      startingGuesserIndex = random.nextInt(state.players.size),
    )
  }

  /**
   * Produces a privacy-safe copy of [state] for a specific player on their own phone.
   * Prevents leaking which definition is real or leaking upcoming cards over the LAN.
   */
  fun sanitizeForPlayer(state: GameState, viewerPlayerId: String): GameState {
    val revealAnswers = state.phase == RoundPhase.REVEAL || state.phase == RoundPhase.GAME_OVER
    val sanitizedCard = if (revealAnswers) {
      state.currentCard
    } else {
      state.currentCard.copy(
        trueDefinition = "",
        fakeDefinitions = emptyList(),
      )
    }

    val sanitizedAssignments = if (revealAnswers) {
      state.assignments
    } else {
      val viewerIsGuesser = viewerPlayerId == state.guesserId
      state.assignments.map { assignment ->
        when {
          assignment.playerId == viewerPlayerId -> assignment
          viewerIsGuesser -> assignment.copy(isRealDefinition = false)
          else -> assignment.copy(definition = "", isRealDefinition = false)
        }
      }
    }

    return state.copy(
      currentCard = sanitizedCard,
      assignments = sanitizedAssignments,
      allDeckCards = emptyList(),
      usedWordIds = emptyList(),
    )
  }

  internal fun pickNextCard(
    allCards: List<WordCard>,
    usedIds: Set<String>,
    lastWordId: String? = null,
    explainerCount: Int,
    random: Random,
  ): WordCard {
    val neededFakes = (explainerCount - 1).coerceAtLeast(1)
    val unused = allCards.filter { it.id !in usedIds }
    val pool = unused.ifEmpty {
      // Deck exhausted: start a fresh cycle, still avoiding immediate repeat of lastWordId
      val withoutLast = if (lastWordId != null && allCards.size > 1) {
        allCards.filterNot { it.id == lastWordId }
      } else {
        allCards
      }
      withoutLast.ifEmpty { allCards }
    }
    val richEnough = pool.filter { it.fakeDefinitions.size >= neededFakes }
    val candidates = richEnough.ifEmpty { pool }
    return candidates[random.nextInt(candidates.size)]
  }

  internal fun dealDefinitions(
    players: List<Player>,
    guesserIndex: Int,
    card: WordCard,
    random: Random,
  ): List<ExplainerAssignment> {
    val explainers = players.filterIndexed { index, _ -> index != guesserIndex }
    val neededFakes = (explainers.size - 1).coerceAtLeast(0)

    val shuffledFakes = card.fakeDefinitions.filter { it.isNotBlank() }.shuffled(random)
    val selectedFakes = buildList {
      if (shuffledFakes.isNotEmpty()) {
        for (i in 0 until neededFakes) {
          add(shuffledFakes[i % shuffledFakes.size])
        }
      } else {
        repeat(neededFakes) { idx ->
          add("A completely fabricated definition #${idx + 1}.")
        }
      }
    }

    // Build pool of (definition, isReal) pairs and shuffle so a random explainer gets the truth
    val definitionsPool = buildList {
      add(card.trueDefinition to true)
      selectedFakes.forEach { add(it to false) }
    }.shuffled(random)

    return explainers.zip(definitionsPool).map { (player, defPair) ->
      ExplainerAssignment(
        playerId = player.id,
        playerName = player.name,
        avatarColorIndex = player.avatarColorIndex,
        avatarEmoji = player.avatarEmoji,
        definition = defPair.first,
        isRealDefinition = defPair.second,
        hasViewed = false,
      )
    }
  }
}
