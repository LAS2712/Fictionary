package com.example.fictionary.domain

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class WordCard(
  val id: String,
  val word: String,
  val partOfSpeech: String,
  val pronunciation: String = "",
  val trueDefinition: String,
  val fakeDefinitions: List<String>,
  val deckId: String,
)

@Serializable
data class WordDeck(
  val id: String,
  val name: String,
  val description: String,
  val emoji: String,
  val accentColorIndex: Int,
  val isBuiltIn: Boolean,
  val words: List<WordCard>,
  val languageCode: String = AppLanguage.ENGLISH.code,
  val source: DeckSource = if (isBuiltIn) DeckSource.BUILT_IN else DeckSource.CUSTOM,
  val packVersion: Int = 1,
)

@Serializable
data class Player(
  val id: String,
  val name: String,
  val avatarColorIndex: Int,
  val avatarEmoji: String,
  val score: Int = 0,
  val isHost: Boolean = false,
  val isConnected: Boolean = true,
)

@Serializable
sealed interface WinCondition {
  @Serializable
  @SerialName("fixed_rounds")
  data class FixedRounds(val rotations: Int) : WinCondition

  @Serializable
  @SerialName("target_score")
  data class TargetScore(val points: Int) : WinCondition
}

@Serializable
data class GameConfig(
  val winCondition: WinCondition = WinCondition.FixedRounds(rotations = 2),
  val selectedDeckIds: List<String> = emptyList(),
)

@Serializable
enum class GameMode {
  SINGLE_PHONE,
  MULTI_PHONE,
}

@Serializable
enum class RoundPhase {
  WORD_INTRO,
  PASS_AND_PEEK,
  ANNOUNCING,
  GUESSING,
  REVEAL,
  GAME_OVER,
}

@Serializable
data class ExplainerAssignment(
  val playerId: String,
  val playerName: String,
  val avatarColorIndex: Int,
  val avatarEmoji: String,
  val definition: String,
  val isRealDefinition: Boolean,
  val hasViewed: Boolean = false,
)

@Serializable
data class RoundOutcome(
  val chosenExplainerId: String,
  val realExplainerId: String,
  val guesserCorrect: Boolean,
  val scoreDeltas: Map<String, Int>,
)

@Serializable
data class PlayerStats(
  val correctGuesses: Int = 0,
  val successfulBluffs: Int = 0,
  val caughtTellingTruth: Int = 0,
)

@Serializable
data class GameState(
  val mode: GameMode,
  val config: GameConfig,
  val players: List<Player>,
  val roundNumber: Int,
  val guesserIndex: Int,
  val currentCard: WordCard,
  val assignments: List<ExplainerAssignment>,
  val currentPeekIndex: Int = 0,
  val phase: RoundPhase,
  val outcome: RoundOutcome? = null,
  val isSuddenDeath: Boolean = false,
  val stats: Map<String, PlayerStats> = emptyMap(),
  val usedWordIds: List<String> = emptyList(),
  val allDeckCards: List<WordCard> = emptyList(),
) {
  val guesser: Player
    get() = players[guesserIndex.coerceIn(0, players.lastIndex)]

  val guesserId: String
    get() = guesser.id

  val totalPlannedRounds: Int?
    get() = when (val wc = config.winCondition) {
      is WinCondition.FixedRounds -> wc.rotations * players.size
      is WinCondition.TargetScore -> null
    }

  val isMatchOverAfterReveal: Boolean
    get() {
      val maxScore = players.maxOfOrNull { it.score } ?: 0
      val leadersCount = players.count { it.score == maxScore }
      return when (val wc = config.winCondition) {
        is WinCondition.FixedRounds -> roundNumber >= wc.rotations * players.size
        is WinCondition.TargetScore -> maxScore >= wc.points && leadersCount == 1
      }
    }

  val rankedPlayers: List<Player>
    get() = players.sortedWith(
      compareByDescending<Player> { it.score }
        .thenByDescending { stats[it.id]?.successfulBluffs ?: 0 }
        .thenByDescending { stats[it.id]?.correctGuesses ?: 0 }
        .thenBy { it.name },
    )
}
