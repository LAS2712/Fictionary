package com.example.fictionary.ui.multiphone

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.fictionary.AppContainer
import com.example.fictionary.data.DeckRepository
import com.example.fictionary.domain.GameConfig
import com.example.fictionary.domain.WinCondition
import com.example.fictionary.network.ClientConnectionState
import com.example.fictionary.network.DiscoveredRoom
import com.example.fictionary.network.LanClientManager
import com.example.fictionary.network.LanHostServer
import com.example.fictionary.network.LocalIpUtils
import com.example.fictionary.network.RoomSnapshot
import com.example.fictionary.ui.theme.PartyEmojis
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

enum class MultiPhoneRole {
  NONE,
  HOST,
  CLIENT,
}

class MultiPhoneViewModel(
  private val deckRepository: DeckRepository = AppContainer.deckRepository,
) : ViewModel() {

  private val hostServer = LanHostServer(AppContainer.appContext)
  private val clientManager = LanClientManager(AppContainer.appContext)

  private val _role = MutableStateFlow(MultiPhoneRole.NONE)
  val role: StateFlow<MultiPhoneRole> = _role.asStateFlow()

  private val _playerName = MutableStateFlow("Player")
  val playerName: StateFlow<String> = _playerName.asStateFlow()

  private val _avatarEmoji = MutableStateFlow(PartyEmojis.first())
  val avatarEmoji: StateFlow<String> = _avatarEmoji.asStateFlow()

  private val _avatarColorIndex = MutableStateFlow(0)
  val avatarColorIndex: StateFlow<Int> = _avatarColorIndex.asStateFlow()

  private val _directAddressInput = MutableStateFlow("")
  val directAddressInput: StateFlow<String> = _directAddressInput.asStateFlow()

  private val _useTargetScore = MutableStateFlow(false)
  val useTargetScore: StateFlow<Boolean> = _useTargetScore.asStateFlow()

  private val _rotations = MutableStateFlow(2)
  val rotations: StateFlow<Int> = _rotations.asStateFlow()

  private val _targetScore = MutableStateFlow(10)
  val targetScore: StateFlow<Int> = _targetScore.asStateFlow()

  private val _errorBanner = MutableStateFlow<String?>(null)
  val errorBanner: StateFlow<String?> = _errorBanner.asStateFlow()

  val allDecksFlow = deckRepository.allDecksFlow
  val activeDeckIds: StateFlow<Set<String>> = deckRepository.activeDeckIds
  val discoveredRooms: StateFlow<List<DiscoveredRoom>> = clientManager.discoveredRooms
  val isDiscovering: StateFlow<Boolean> = clientManager.isDiscovering
  val nsdBroadcastActive: StateFlow<Boolean> = hostServer.nsdActive
  val clientConnectionState: StateFlow<ClientConnectionState> = clientManager.connectionState

  val roomSnapshot: StateFlow<RoomSnapshot?> = combine(
    _role,
    hostServer.hostSnapshot,
    clientManager.roomSnapshot,
  ) { r, hostSnap, clientSnap ->
    when (r) {
      MultiPhoneRole.HOST -> hostSnap
      MultiPhoneRole.CLIENT -> clientSnap
      MultiPhoneRole.NONE -> null
    }
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

  val localPlayerId: StateFlow<String?> = combine(
    _role,
    clientManager.connectionState,
    hostServer.isRunning,
  ) { r, clientConn, hostRunning ->
    when (r) {
      MultiPhoneRole.HOST -> if (hostRunning) hostServer.localPlayerId else null
      MultiPhoneRole.CLIENT -> (clientConn as? ClientConnectionState.Connected)?.localPlayerId
      MultiPhoneRole.NONE -> null
    }
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

  fun updatePlayerName(name: String) {
    _playerName.value = name
  }

  fun cycleAvatar() {
    val nextEmoji = (PartyEmojis.indexOf(_avatarEmoji.value) + 1) % PartyEmojis.size
    _avatarEmoji.value = PartyEmojis[nextEmoji]
    _avatarColorIndex.update { (it + 1) % 8 }
  }

  fun updateDirectAddress(input: String) {
    _directAddressInput.value = input
  }

  fun clearError() {
    _errorBanner.value = null
  }

  fun startDiscovery() {
    clientManager.startDiscovery()
  }

  fun stopDiscovery() {
    clientManager.stopDiscovery()
  }

  fun setUseTargetScore(enabled: Boolean) {
    _useTargetScore.value = enabled
    pushHostConfigIfHosting()
  }

  fun setRotations(value: Int) {
    _rotations.value = value.coerceIn(1, 5)
    pushHostConfigIfHosting()
  }

  fun setTargetScore(value: Int) {
    _targetScore.value = value.coerceIn(4, 30)
    pushHostConfigIfHosting()
  }

  fun toggleDeck(deckId: String) {
    deckRepository.toggleDeckActive(deckId)
    pushHostConfigIfHosting()
  }

  fun createHostRoom() {
    _errorBanner.value = null
    clientManager.stopDiscovery()
    clientManager.disconnect()

    val config = buildCurrentConfig()
    val summary = buildDeckSummary()
    val result = hostServer.start(
      hostName = _playerName.value.trim().ifEmpty { "Host" },
      hostEmoji = _avatarEmoji.value,
      hostColorIndex = _avatarColorIndex.value,
      initialConfig = config,
      deckSummary = summary,
    )
    if (result.isSuccess) {
      _role.value = MultiPhoneRole.HOST
    } else {
      _errorBanner.value = result.exceptionOrNull()?.message ?: "Could not start room on Wi-Fi."
    }
  }

  fun joinDiscoveredRoom(room: DiscoveredRoom) {
    joinByAddress(room.hostAddress, room.port)
  }

  fun joinDirectAddress() {
    val parsed = LocalIpUtils.parseDirectAddress(_directAddressInput.value)
    if (parsed == null) {
      _errorBanner.value = "Enter a valid address like 192.168.1.42:45721"
      return
    }
    joinByAddress(parsed.first, parsed.second)
  }

  private fun joinByAddress(host: String, port: Int) {
    _errorBanner.value = null
    hostServer.stop()
    clientManager.stopDiscovery()
    _role.value = MultiPhoneRole.CLIENT
    clientManager.connect(
      host = host,
      port = port,
      playerName = _playerName.value.trim().ifEmpty { "Player" },
      avatarEmoji = _avatarEmoji.value,
      avatarColorIndex = _avatarColorIndex.value,
    )
  }

  fun hostStartGame() {
    if (_role.value != MultiPhoneRole.HOST) return
    val cards = deckRepository.getWordsForDecks(deckRepository.activeDeckIds.value)
    val poolIds = cards.map { it.id }.toSet()
    val err = hostServer.startGame(
      deckCards = cards,
      recentlyUsedWordIds = deckRepository.getPlayedWordIds(),
      lastWordId = deckRepository.getLastPlayedWordId(),
      onWordDealt = { id -> deckRepository.recordWordPlayed(id, poolIds) },
    )
    if (err != null) {
      _errorBanner.value = err
    } else {
      _errorBanner.value = null
    }
  }

  fun hostAdvanceFromWordIntro() {
    if (_role.value == MultiPhoneRole.HOST) {
      hostServer.advanceFromWordIntro()
    }
  }

  fun markSelfAnnounced() {
    when (_role.value) {
      MultiPhoneRole.HOST -> hostServer.markPlayerReady(hostServer.localPlayerId)
      MultiPhoneRole.CLIENT -> clientManager.sendMarkReady()
      MultiPhoneRole.NONE -> Unit
    }
  }

  fun submitGuess(chosenExplainerId: String) {
    when (_role.value) {
      MultiPhoneRole.HOST -> hostServer.submitGuess(hostServer.localPlayerId, chosenExplainerId)
      MultiPhoneRole.CLIENT -> clientManager.sendGuess(chosenExplainerId)
      MultiPhoneRole.NONE -> Unit
    }
  }

  fun hostNextRound() {
    if (_role.value == MultiPhoneRole.HOST) {
      val cards = deckRepository.getWordsForDecks(deckRepository.activeDeckIds.value)
      val poolIds = cards.map { it.id }.toSet()
      hostServer.nextRoundOrFinish { id -> deckRepository.recordWordPlayed(id, poolIds) }
    }
  }

  fun hostPlayAgain() {
    if (_role.value == MultiPhoneRole.HOST) {
      val cards = deckRepository.getWordsForDecks(deckRepository.activeDeckIds.value)
      val poolIds = cards.map { it.id }.toSet()
      hostServer.playAgain(
        deckCards = cards,
        recentlyUsedWordIds = deckRepository.getPlayedWordIds(),
        lastWordId = deckRepository.getLastPlayedWordId(),
        onWordDealt = { id -> deckRepository.recordWordPlayed(id, poolIds) },
      )
    }
  }

  fun hostReturnToLobby() {
    if (_role.value == MultiPhoneRole.HOST) {
      hostServer.returnToLobby()
    }
  }

  fun hostKickPlayer(playerId: String) {
    if (_role.value == MultiPhoneRole.HOST) {
      hostServer.kickPlayer(playerId)
    }
  }

  fun leaveRoom() {
    hostServer.stop()
    clientManager.disconnect()
    _role.value = MultiPhoneRole.NONE
    _errorBanner.value = null
  }

  private fun buildCurrentConfig(): GameConfig {
    val wc = if (_useTargetScore.value) {
      WinCondition.TargetScore(_targetScore.value)
    } else {
      WinCondition.FixedRounds(_rotations.value)
    }
    return GameConfig(
      winCondition = wc,
      selectedDeckIds = deckRepository.activeDeckIds.value.toList(),
    )
  }

  private fun buildDeckSummary(): String {
    val active = deckRepository.activeDeckIds.value
    val decks = deckRepository.allDecksSnapshot().filter { it.id in active }
    val count = decks.sumOf { it.words.size }
    return "${decks.size} deck${if (decks.size == 1) "" else "s"} \u2022 $count words"
  }

  private fun pushHostConfigIfHosting() {
    if (_role.value == MultiPhoneRole.HOST) {
      hostServer.updateConfig(buildCurrentConfig(), buildDeckSummary())
    }
  }

  override fun onCleared() {
    super.onCleared()
    hostServer.destroy()
    clientManager.destroy()
  }
}
