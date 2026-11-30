package com.example.fictionary.ui.singlephone

import androidx.lifecycle.ViewModel
import com.example.fictionary.AppContainer
import com.example.fictionary.data.DeckRepository
import com.example.fictionary.domain.GameConfig
import com.example.fictionary.domain.GameEngine
import com.example.fictionary.domain.GameMode
import com.example.fictionary.domain.GameState
import com.example.fictionary.domain.Player
import com.example.fictionary.domain.WinCondition
import com.example.fictionary.ui.theme.PartyEmojis
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class PlayerDraft(
  val id: String = UUID.randomUUID().toString().take(8),
  val name: String,
  val avatarEmoji: String,
  val avatarColorIndex: Int,
)

class SinglePhoneGameViewModel(
  private val deckRepository: DeckRepository = AppContainer.deckRepository,
) : ViewModel() {

  private val _draftPlayers = MutableStateFlow(
    listOf(
      PlayerDraft(name = "Alex", avatarEmoji = PartyEmojis[0], avatarColorIndex = 0),
      PlayerDraft(name = "Maya", avatarEmoji = PartyEmojis[1], avatarColorIndex = 1),
      PlayerDraft(name = "Sam", avatarEmoji = PartyEmojis[2], avatarColorIndex = 2),
      PlayerDraft(name = "Jordan", avatarEmoji = PartyEmojis[3], avatarColorIndex = 3),
    ),
  )
  val draftPlayers: StateFlow<List<PlayerDraft>> = _draftPlayers.asStateFlow()

  private val _useTargetScore = MutableStateFlow(false)
  val useTargetScore: StateFlow<Boolean> = _useTargetScore.asStateFlow()

  private val _rotations = MutableStateFlow(2)
  val rotations: StateFlow<Int> = _rotations.asStateFlow()

  private val _targetScore = MutableStateFlow(10)
  val targetScore: StateFlow<Int> = _targetScore.asStateFlow()

  private val _gameState = MutableStateFlow<GameState?>(null)
  val gameState: StateFlow<GameState?> = _gameState.asStateFlow()

  val allDecksFlow = deckRepository.allDecksFlow
  val activeDeckIds: StateFlow<Set<String>> = deckRepository.activeDeckIds

  fun addPlayer() {
    _draftPlayers.update { current ->
      if (current.size >= GameEngine.MAX_PLAYERS) return@update current
      val idx = current.size
      current + PlayerDraft(
        name = "Player ${idx + 1}",
        avatarEmoji = PartyEmojis[idx % PartyEmojis.size],
        avatarColorIndex = idx % 8,
      )
    }
  }

  fun removePlayer(id: String) {
    _draftPlayers.update { current ->
      if (current.size <= GameEngine.MIN_PLAYERS) current else current.filterNot { it.id == id }
    }
  }

  fun updatePlayerName(id: String, name: String) {
    _draftPlayers.update { current ->
      current.map { if (it.id == id) it.copy(name = name) else it }
    }
  }

  fun cyclePlayerAvatar(id: String) {
    _draftPlayers.update { current ->
      current.map { p ->
        if (p.id == id) {
          val nextEmojiIdx = (PartyEmojis.indexOf(p.avatarEmoji) + 1) % PartyEmojis.size
          val nextColor = (p.avatarColorIndex + 1) % 8
          p.copy(avatarEmoji = PartyEmojis[nextEmojiIdx], avatarColorIndex = nextColor)
        } else {
          p
        }
      }
    }
  }

  fun setUseTargetScore(targetScoreMode: Boolean) {
    _useTargetScore.value = targetScoreMode
  }

  fun setRotations(value: Int) {
    _rotations.value = value.coerceIn(1, 5)
  }

  fun setTargetScore(value: Int) {
    _targetScore.value = value.coerceIn(4, 30)
  }

  fun toggleDeck(deckId: String) {
    deckRepository.toggleDeckActive(deckId)
  }

  fun startMatch(): Boolean {
    val players = _draftPlayers.value.mapIndexed { idx, draft ->
      Player(
        id = draft.id,
        name = draft.name.trim().ifEmpty { "Player ${idx + 1}" },
        avatarColorIndex = draft.avatarColorIndex,
        avatarEmoji = draft.avatarEmoji,
      )
    }
    if (players.size < GameEngine.MIN_PLAYERS) return false

    val selectedIds = deckRepository.activeDeckIds.value
    val cards = deckRepository.getWordsForDecks(selectedIds)
    if (cards.isEmpty()) return false

    val winCondition = if (_useTargetScore.value) {
      WinCondition.TargetScore(_targetScore.value)
    } else {
      WinCondition.FixedRounds(_rotations.value)
    }

    val config = GameConfig(
      winCondition = winCondition,
      selectedDeckIds = selectedIds.toList(),
    )

    val random = GameEngine.secureRandom()
    val state = GameEngine.startMatch(
      players = players,
      deckCards = cards,
      config = config,
      mode = GameMode.SINGLE_PHONE,
      random = random,
      recentlyUsedWordIds = deckRepository.getPlayedWordIds(),
      lastWordId = deckRepository.getLastPlayedWordId(),
      startingGuesserIndex = random.nextInt(players.size),
    )
    deckRepository.recordWordPlayed(state.currentCard.id, cards.map { it.id }.toSet())
    _gameState.value = state
    return true
  }

  fun advanceFromWordIntro() {
    _gameState.update { it?.let(GameEngine::advanceFromWordIntro) }
  }

  fun advancePeek() {
    _gameState.update { it?.let(GameEngine::advanceSinglePhonePeek) }
  }

  fun submitGuess(chosenExplainerId: String) {
    _gameState.update { it?.let { s -> GameEngine.submitGuess(s, chosenExplainerId) } }
  }

  fun nextRoundOrFinish() {
    _gameState.update { current ->
      current?.let { s ->
        val next = GameEngine.nextRoundOrFinish(s)
        if (next.currentCard.id != s.currentCard.id) {
          deckRepository.recordWordPlayed(next.currentCard.id, s.allDeckCards.map { it.id }.toSet())
        }
        next
      }
    }
  }

  fun playAgain() {
    val cards = deckRepository.getWordsForDecks(deckRepository.activeDeckIds.value)
    _gameState.update { current ->
      current?.let { s ->
        val next = GameEngine.playAgain(
          state = s,
          deckCards = cards,
          recentlyUsedWordIds = deckRepository.getPlayedWordIds(),
          lastWordId = deckRepository.getLastPlayedWordId() ?: s.currentCard.id,
        )
        deckRepository.recordWordPlayed(next.currentCard.id, cards.map { it.id }.toSet())
        next
      }
    }
  }

  fun endMatch() {
    _gameState.value = null
  }
}
