package com.example.fictionary.ui.multiphone

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.HourglassEmpty
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.fictionary.AppContainer
import com.example.fictionary.domain.GameEngine
import com.example.fictionary.domain.GameState
import com.example.fictionary.domain.RoundPhase
import com.example.fictionary.domain.WinCondition
import com.example.fictionary.network.ClientConnectionState
import com.example.fictionary.network.DiscoveredRoom
import com.example.fictionary.network.RoomSnapshot
import com.example.fictionary.ui.components.FlipCard
import com.example.fictionary.ui.components.GameOverPodiumContent
import com.example.fictionary.ui.components.PlayerAvatar
import com.example.fictionary.ui.components.RevealPhaseContent
import com.example.fictionary.ui.components.RoleBadgePill
import com.example.fictionary.ui.components.ScoreboardSheet
import com.example.fictionary.ui.components.WordHeroCard
import com.example.fictionary.ui.i18n.LocalStrings
import com.example.fictionary.ui.theme.CoralPunch
import com.example.fictionary.ui.theme.ElectricViolet
import com.example.fictionary.ui.theme.ElectricVioletDark
import com.example.fictionary.ui.theme.MintEmerald
import com.example.fictionary.ui.theme.MintEmeraldDark
import com.example.fictionary.ui.theme.MintEmeraldLight
import com.example.fictionary.ui.theme.SkyCyan
import com.example.fictionary.ui.theme.SunnyAmber
import com.example.fictionary.ui.theme.partyColor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MultiPhoneScreen(
  viewModel: MultiPhoneViewModel,
  onBack: () -> Unit,
) {
  val strings = LocalStrings.current
  val role by viewModel.role.collectAsState()
  val snapshot by viewModel.roomSnapshot.collectAsState()
  val localPlayerId by viewModel.localPlayerId.collectAsState()
  val clientConnState by viewModel.clientConnectionState.collectAsState()
  val errorBanner by viewModel.errorBanner.collectAsState()

  var showScoreboard by remember { mutableStateOf(false) }
  var showLeaveConfirm by remember { mutableStateOf(false) }

  val gameState = snapshot?.gameState

  DisposableEffect(Unit) {
    onDispose {
      viewModel.stopDiscovery()
    }
  }

  Scaffold(
    topBar = {
      TopAppBar(
        title = {
          val titleText = when {
            gameState != null -> "${snapshot?.roomCode.orEmpty()} \u2022 ${strings.roundOfTotal(gameState.roundNumber, gameState.totalPlannedRounds ?: gameState.roundNumber)}"
            role == MultiPhoneRole.HOST -> strings.hostLobbyTitle
            role == MultiPhoneRole.CLIENT -> strings.joinedRoomTitle
            else -> strings.multiPhoneHeader
          }
          Text(titleText, style = MaterialTheme.typography.titleLarge)
        },
        navigationIcon = {
          IconButton(
            onClick = {
              if (role != MultiPhoneRole.NONE) {
                showLeaveConfirm = true
              } else {
                onBack()
              }
            },
          ) {
            Icon(
              imageVector = if (role != MultiPhoneRole.NONE) Icons.Rounded.Close else Icons.AutoMirrored.Rounded.ArrowBack,
              contentDescription = strings.back,
            )
          }
        },
        actions = {
          if (gameState != null) {
            IconButton(onClick = { showScoreboard = true }) {
              Icon(Icons.Rounded.Leaderboard, contentDescription = strings.scoreboardTitle)
            }
          }
        },
      )
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
    ) {
      when {
        role == MultiPhoneRole.NONE -> MultiPhoneHubContent(
          viewModel = viewModel,
          errorBanner = errorBanner,
        )

        role == MultiPhoneRole.CLIENT && snapshot == null -> ClientConnectingContent(
          connectionState = clientConnState,
          onCancel = viewModel::leaveRoom,
        )

        snapshot != null && gameState == null -> MultiPhoneLobbyContent(
          viewModel = viewModel,
          snapshot = snapshot!!,
          isHost = role == MultiPhoneRole.HOST,
          localPlayerId = localPlayerId,
          errorBanner = errorBanner,
        )

        snapshot != null && gameState != null -> MultiPhoneGameContent(
          viewModel = viewModel,
          state = gameState,
          isHost = role == MultiPhoneRole.HOST,
          localPlayerId = localPlayerId.orEmpty(),
        )
      }
    }
  }

  if (showScoreboard && gameState != null) {
    ScoreboardSheet(state = gameState, onDismiss = { showScoreboard = false })
  }

  if (showLeaveConfirm) {
    AlertDialog(
      onDismissRequest = { showLeaveConfirm = false },
      title = { Text(if (role == MultiPhoneRole.HOST) strings.closeRoomConfirmTitle else strings.leaveRoomConfirmTitle) },
      text = {
        Text(
          if (role == MultiPhoneRole.HOST) strings.closeRoomConfirmBody else strings.leaveRoomConfirmBody,
        )
      },
      confirmButton = {
        TextButton(
          onClick = {
            showLeaveConfirm = false
            viewModel.leaveRoom()
          },
        ) {
          Text(if (role == MultiPhoneRole.HOST) strings.closeRoom else strings.leave, color = CoralPunch)
        }
      },
      dismissButton = {
        TextButton(onClick = { showLeaveConfirm = false }) {
          Text(strings.stay)
        }
      },
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MultiPhoneHubContent(
  viewModel: MultiPhoneViewModel,
  errorBanner: String?,
) {
  val strings = LocalStrings.current
  val currentLang by AppContainer.deckRepository.appLanguage.collectAsState()
  val playerName by viewModel.playerName.collectAsState()
  val avatarEmoji by viewModel.avatarEmoji.collectAsState()
  val avatarColorIndex by viewModel.avatarColorIndex.collectAsState()
  val directAddress by viewModel.directAddressInput.collectAsState()
  val discoveredRooms by viewModel.discoveredRooms.collectAsState()
  val isDiscovering by viewModel.isDiscovering.collectAsState()

  val useTargetScore by viewModel.useTargetScore.collectAsState()
  val rotations by viewModel.rotations.collectAsState()
  val targetScore by viewModel.targetScore.collectAsState()
  val allDecks by viewModel.allDecksFlow.collectAsState(
    initial = AppContainer.deckRepository.allDecksSnapshot(),
  )
  val activeDeckIds by viewModel.activeDeckIds.collectAsState()

  var selectedTab by remember { mutableIntStateOf(0) }
  var showAllLanguages by remember { mutableStateOf(false) }

  val visibleDecks = remember(allDecks, currentLang, showAllLanguages) {
    if (showAllLanguages) allDecks else allDecks.filter { it.languageCode == currentLang.code }
  }

  DisposableEffect(selectedTab) {
    if (selectedTab == 1) {
      viewModel.startDiscovery()
    } else {
      viewModel.stopDiscovery()
    }
    onDispose { }
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 20.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    Card(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(22.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        PlayerAvatar(
          emoji = avatarEmoji,
          colorIndex = avatarColorIndex,
          size = 52.dp,
          modifier = Modifier.clickable { viewModel.cycleAvatar() },
        )
        OutlinedTextField(
          value = playerName,
          onValueChange = viewModel::updatePlayerName,
          label = { Text(strings.yourNameLabel) },
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.weight(1f),
        )
      }
    }

    if (errorBanner != null) {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.errorContainer,
      ) {
        Text(
          text = errorBanner,
          color = MaterialTheme.colorScheme.onErrorContainer,
          style = MaterialTheme.typography.bodyMedium,
          modifier = Modifier.padding(14.dp),
        )
      }
    }

    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
      SegmentedButton(
        selected = selectedTab == 0,
        onClick = { selectedTab = 0 },
        shape = SegmentedButtonDefaults.itemShape(0, 2),
      ) {
        Text(strings.hostARoom)
      }
      SegmentedButton(
        selected = selectedTab == 1,
        onClick = { selectedTab = 1 },
        shape = SegmentedButtonDefaults.itemShape(1, 2),
      ) {
        Text(strings.joinARoom)
      }
    }

    if (selectedTab == 0) {
      Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(Icons.Rounded.WifiTethering, contentDescription = null, tint = ElectricViolet)
            Text(strings.localWifiHostTitle, style = MaterialTheme.typography.titleMedium)
          }
          Text(
            text = strings.localWifiHostHint,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )

          SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            SegmentedButton(
              selected = !useTargetScore,
              onClick = { viewModel.setUseTargetScore(false) },
              shape = SegmentedButtonDefaults.itemShape(0, 2),
            ) {
              Text(strings.fixedRounds)
            }
            SegmentedButton(
              selected = useTargetScore,
              onClick = { viewModel.setUseTargetScore(true) },
              shape = SegmentedButtonDefaults.itemShape(1, 2),
            ) {
              Text(strings.targetScore)
            }
          }

          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (!useTargetScore) {
              listOf(1, 2, 3, 4).forEach { r ->
                FilterChip(
                  selected = rotations == r,
                  onClick = { viewModel.setRotations(r) },
                  label = { Text(strings.rotationLabel(r, r * 3)) },
                )
              }
            } else {
              listOf(6, 10, 14, 20).forEach { pts ->
                FilterChip(
                  selected = targetScore == pts,
                  onClick = { viewModel.setTargetScore(pts) },
                  label = { Text(strings.pointsShort(pts)) },
                )
              }
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("${strings.decksLabel} (${currentLang.flag})", style = MaterialTheme.typography.labelLarge)
            TextButton(onClick = { showAllLanguages = !showAllLanguages }) {
              Text(if (showAllLanguages) currentLang.nativeName else strings.showAllLanguages)
            }
          }

          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            visibleDecks.forEach { deck ->
              FilterChip(
                selected = deck.id in activeDeckIds,
                onClick = { viewModel.toggleDeck(deck.id) },
                label = { Text("${deck.emoji} ${deck.name}") },
              )
            }
          }
        }
      }

      Button(
        onClick = viewModel::createHostRoom,
        modifier = Modifier
          .fillMaxWidth()
          .height(58.dp),
        shape = RoundedCornerShape(20.dp),
      ) {
        Icon(Icons.Rounded.WifiTethering, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text(strings.openRoomOnWifi, style = MaterialTheme.typography.titleMedium)
      }
    } else {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(Icons.Rounded.Wifi, contentDescription = null, tint = SkyCyan)
          Text(strings.nearbyRooms, style = MaterialTheme.typography.titleMedium)
        }
        TextButton(onClick = viewModel::startDiscovery) {
          Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(4.dp))
          Text(strings.scan)
        }
      }

      if (discoveredRooms.isEmpty()) {
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(20.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            if (isDiscovering) {
              CircularProgressIndicator(modifier = Modifier.size(26.dp), strokeWidth = 3.dp)
            }
            Text(
              text = if (isDiscovering) strings.searchingWifi else strings.noRoomsFound,
              style = MaterialTheme.typography.titleSmall,
              textAlign = TextAlign.Center,
            )
            Text(
              text = strings.noRoomsHint,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              textAlign = TextAlign.Center,
            )
          }
        }
      } else {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          discoveredRooms.forEach { room ->
            DiscoveredRoomCard(
              room = room,
              onJoin = { viewModel.joinDiscoveredRoom(room) },
            )
          }
        }
      }

      Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(strings.directConnectTitle, style = MaterialTheme.typography.titleMedium)
          Text(
            text = strings.directConnectHint,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          OutlinedTextField(
            value = directAddress,
            onValueChange = viewModel::updateDirectAddress,
            placeholder = { Text("192.168.1.42:45721") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
          )
          Button(
            onClick = viewModel::joinDirectAddress,
            enabled = directAddress.isNotBlank(),
            modifier = Modifier
              .fillMaxWidth()
              .height(50.dp),
            shape = RoundedCornerShape(16.dp),
          ) {
            Text(strings.connectToHost, style = MaterialTheme.typography.titleSmall)
          }
        }
      }
    }

    Spacer(Modifier.height(16.dp))
  }
}

@Composable
private fun DiscoveredRoomCard(
  room: DiscoveredRoom,
  onJoin: () -> Unit,
) {
  val strings = LocalStrings.current
  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.5.dp, ElectricViolet.copy(alpha = 0.4f)),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = room.hostName,
          style = MaterialTheme.typography.titleMedium,
        )
        Text(
          text = "${room.roomCode}  \u2022  ${room.hostAddress}:${room.port}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Button(
        onClick = onJoin,
        shape = RoundedCornerShape(14.dp),
      ) {
        Text(strings.join)
      }
    }
  }
}

@Composable
private fun ClientConnectingContent(
  connectionState: ClientConnectionState,
  onCancel: () -> Unit,
) {
  val strings = LocalStrings.current
  Column(
    modifier = Modifier
      .fillMaxSize()
      .padding(28.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    when (connectionState) {
      is ClientConnectionState.Error -> {
        Text(text = "\u26A0\uFE0F", fontSize = 48.sp)
        Spacer(Modifier.height(12.dp))
        Text(strings.connectionInterrupted, style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(8.dp))
        Text(
          text = connectionState.message,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(22.dp))
        Button(onClick = onCancel, shape = RoundedCornerShape(16.dp)) {
          Text(strings.backToMultiPhone)
        }
      }

      else -> {
        CircularProgressIndicator()
        Spacer(Modifier.height(16.dp))
        Text(strings.joiningRoom, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(18.dp))
        OutlinedButton(onClick = onCancel, shape = RoundedCornerShape(16.dp)) {
          Text(strings.cancel)
        }
      }
    }
  }
}

@Composable
private fun MultiPhoneLobbyContent(
  viewModel: MultiPhoneViewModel,
  snapshot: RoomSnapshot,
  isHost: Boolean,
  localPlayerId: String?,
  errorBanner: String?,
) {
  val strings = LocalStrings.current
  val nsdActive by viewModel.nsdBroadcastActive.collectAsState()
  val players = snapshot.lobbyPlayers
  val needed = (GameEngine.MIN_PLAYERS - players.size).coerceAtLeast(0)

  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 20.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    Card(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(28.dp),
      elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
    ) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .background(Brush.linearGradient(listOf(ElectricViolet, ElectricVioletDark, SkyCyan)))
          .padding(22.dp),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth(),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Text(
            text = strings.roomCodeLabel,
            style = MaterialTheme.typography.labelMedium,
            color = SunnyAmber,
          )
          Text(
            text = snapshot.roomCode,
            style = MaterialTheme.typography.displayLarge,
            color = Color.White,
          )
          Spacer(Modifier.height(8.dp))
          Surface(
            shape = RoundedCornerShape(50),
            color = Color.White.copy(alpha = 0.2f),
          ) {
            Text(
              text = strings.wifiAddressLabel(snapshot.hostAddress, snapshot.hostPort),
              style = MaterialTheme.typography.labelLarge,
              color = Color.White,
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
            )
          }
          if (isHost) {
            Spacer(Modifier.height(8.dp))
            Text(
              text = if (nsdActive) strings.autoDiscoverableHint else strings.manualConnectHint,
              style = MaterialTheme.typography.bodySmall,
              color = Color.White.copy(alpha = 0.88f),
            )
          }
        }
      }
    }

    if (errorBanner != null) {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.errorContainer,
      ) {
        Text(
          text = errorBanner,
          color = MaterialTheme.colorScheme.onErrorContainer,
          style = MaterialTheme.typography.bodyMedium,
          modifier = Modifier.padding(14.dp),
        )
      }
    }

    val winSummary = when (val wc = snapshot.config.winCondition) {
      is WinCondition.FixedRounds -> strings.rotationLabel(wc.rotations, wc.rotations * players.size.coerceAtLeast(3))
      is WinCondition.TargetScore -> strings.pointsShort(wc.points)
    }
    Card(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(20.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column {
          Text(strings.matchModeLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          Text(winSummary, style = MaterialTheme.typography.titleSmall)
        }
        Column(horizontalAlignment = Alignment.End) {
          Text(strings.decksLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          Text(snapshot.selectedDeckSummary, style = MaterialTheme.typography.titleSmall)
        }
      }
    }

    Text(
      text = strings.playersInRoom(players.size, GameEngine.MAX_PLAYERS),
      style = MaterialTheme.typography.titleLarge,
    )

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
      players.forEach { player ->
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              PlayerAvatar(player.avatarEmoji, player.avatarColorIndex, size = 40.dp)
              Column {
                Text(
                  text = buildString {
                    append(player.name)
                    if (player.id == localPlayerId) append(strings.youSuffix)
                  },
                  style = MaterialTheme.typography.titleMedium,
                )
                if (player.isHost) {
                  Text(
                    text = strings.hostBadge,
                    style = MaterialTheme.typography.labelSmall,
                    color = ElectricViolet,
                  )
                }
              }
            }
            if (isHost && !player.isHost) {
              IconButton(onClick = { viewModel.hostKickPlayer(player.id) }) {
                Icon(Icons.Rounded.Close, contentDescription = strings.delete)
              }
            }
          }
        }
      }
    }

    Spacer(Modifier.height(6.dp))

    if (isHost) {
      Button(
        onClick = viewModel::hostStartGame,
        enabled = players.size >= GameEngine.MIN_PLAYERS,
        modifier = Modifier
          .fillMaxWidth()
          .height(58.dp),
        shape = RoundedCornerShape(20.dp),
      ) {
        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text(
          text = if (needed > 0) strings.waitingMorePlayers(needed) else strings.startGame,
          style = MaterialTheme.typography.titleMedium,
        )
      }
    } else {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
      ) {
        Text(
          text = strings.waitingHostStart,
          style = MaterialTheme.typography.titleSmall,
          textAlign = TextAlign.Center,
          modifier = Modifier.padding(16.dp),
        )
      }
    }

    Spacer(Modifier.height(14.dp))
  }
}

@Composable
private fun MultiPhoneGameContent(
  viewModel: MultiPhoneViewModel,
  state: GameState,
  isHost: Boolean,
  localPlayerId: String,
) {
  val strings = LocalStrings.current
  val roundPillText = when (val wc = state.config.winCondition) {
    is WinCondition.FixedRounds -> strings.roundOfTotal(state.roundNumber, wc.rotations * state.players.size)
    is WinCondition.TargetScore -> strings.roundWithGoal(state.roundNumber, wc.points)
  }

  AnimatedContent(
    targetState = state.phase,
    modifier = Modifier.fillMaxSize(),
    label = "multiPhonePhase",
  ) { phase ->
    when (phase) {
      RoundPhase.WORD_INTRO -> MultiPhoneWordIntro(
        state = state,
        roundLabel = roundPillText,
        isHost = isHost,
        localPlayerId = localPlayerId,
        onDealCards = viewModel::hostAdvanceFromWordIntro,
      )

      RoundPhase.ANNOUNCING, RoundPhase.PASS_AND_PEEK, RoundPhase.GUESSING -> {
        if (localPlayerId == state.guesserId) {
          MultiPhoneGuesserView(
            state = state,
            onConfirmGuess = viewModel::submitGuess,
          )
        } else {
          MultiPhoneExplainerView(
            state = state,
            localPlayerId = localPlayerId,
            onMarkAnnounced = viewModel::markSelfAnnounced,
          )
        }
      }

      RoundPhase.REVEAL -> RevealPhaseContent(
        state = state,
        canAdvance = isHost,
        waitingLabel = strings.waitingHostNextRound,
        onNextRound = viewModel::hostNextRound,
      )

      RoundPhase.GAME_OVER -> GameOverPodiumContent(
        state = state,
        canPlayAgain = isHost,
        onPlayAgain = viewModel::hostPlayAgain,
        onExit = {
          if (isHost) viewModel.hostReturnToLobby() else viewModel.leaveRoom()
        },
        exitLabel = if (isHost) strings.backToLobby else strings.leaveRoom,
      )
    }
  }
}

@Composable
private fun MultiPhoneWordIntro(
  state: GameState,
  roundLabel: String,
  isHost: Boolean,
  localPlayerId: String,
  onDealCards: () -> Unit,
) {
  val strings = LocalStrings.current
  val isGuesser = localPlayerId == state.guesserId
  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 20.dp, vertical = 14.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(18.dp),
  ) {
    WordHeroCard(
      card = state.currentCard,
      guesser = state.guesser,
      roundLabel = roundLabel,
      isSuddenDeath = state.isSuddenDeath,
    )

    Card(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(22.dp),
      colors = CardDefaults.cardColors(
        containerColor = if (isGuesser) SunnyAmber else MaterialTheme.colorScheme.surface,
      ),
    ) {
      Column(
        modifier = Modifier.padding(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Text(
          text = if (isGuesser) strings.youAreGuesser else strings.youAreExplainer,
          style = MaterialTheme.typography.titleMedium,
          color = if (isGuesser) Color(0xFF2B1B00) else MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(6.dp))
        Text(
          text = if (isGuesser) strings.guesserWaitHint else strings.explainerWaitHint(state.guesser.name),
          style = MaterialTheme.typography.bodyMedium,
          color = if (isGuesser) Color(0xFF4A3100) else MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
        )
      }
    }

    Spacer(Modifier.weight(1f))

    if (isHost) {
      Button(
        onClick = onDealCards,
        modifier = Modifier
          .fillMaxWidth()
          .height(58.dp),
        shape = RoundedCornerShape(20.dp),
      ) {
        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text(strings.dealCardsEveryone, style = MaterialTheme.typography.titleMedium)
      }
    } else {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
      ) {
        Text(
          text = strings.waitingHostDeal,
          style = MaterialTheme.typography.titleSmall,
          textAlign = TextAlign.Center,
          modifier = Modifier.padding(16.dp),
        )
      }
    }
  }
}

@Composable
private fun MultiPhoneExplainerView(
  state: GameState,
  localPlayerId: String,
  onMarkAnnounced: () -> Unit,
) {
  val strings = LocalStrings.current
  val myCard = state.assignments.firstOrNull { it.playerId == localPlayerId } ?: return
  var isFlipped by remember(state.roundNumber) { mutableStateOf(true) }
  val accent = partyColor(myCard.avatarColorIndex)

  Column(
    modifier = Modifier
      .fillMaxSize()
      .padding(horizontal = 20.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = strings.yourSecretCard,
        style = MaterialTheme.typography.titleMedium,
      )
      TextButton(onClick = { isFlipped = !isFlipped }) {
        Text(if (isFlipped) strings.hideCard else strings.showCard)
      }
    }

    FlipCard(
      flipped = isFlipped,
      onClick = { isFlipped = !isFlipped },
      modifier = Modifier
        .fillMaxWidth()
        .weight(1f),
      front = {
        Card(
          modifier = Modifier.fillMaxSize(),
          shape = RoundedCornerShape(28.dp),
        ) {
          Box(
            modifier = Modifier
              .fillMaxSize()
              .background(Brush.linearGradient(listOf(accent, ElectricViolet)))
              .padding(24.dp),
            contentAlignment = Alignment.Center,
          ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
              Icon(Icons.Rounded.Lock, contentDescription = null, tint = Color.White, modifier = Modifier.size(36.dp))
              Text(strings.cardHidden, style = MaterialTheme.typography.headlineMedium, color = Color.White)
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.TouchApp, contentDescription = null, tint = Color.White)
                Text(strings.tapToFlipBack, color = Color.White, style = MaterialTheme.typography.titleSmall)
              }
            }
          }
        }
      },
      back = {
        Card(
          modifier = Modifier.fillMaxSize(),
          shape = RoundedCornerShape(28.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(3.dp, accent),
          elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
        ) {
          Column(
            modifier = Modifier
              .fillMaxSize()
              .verticalScroll(rememberScrollState())
              .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
          ) {
            Text(
              text = state.currentCard.word,
              style = MaterialTheme.typography.displaySmall,
              textAlign = TextAlign.Center,
            )
            if (state.currentCard.pronunciation.isNotBlank()) {
              Text(
                text = "${state.currentCard.partOfSpeech}  \u2022  ${state.currentCard.pronunciation}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Spacer(Modifier.height(14.dp))
            RoleBadgePill(isTruth = myCard.isRealDefinition)
            Spacer(Modifier.height(20.dp))
            Surface(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(20.dp),
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
            ) {
              Text(
                text = "\u201C${myCard.definition}\u201D",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(20.dp),
              )
            }
            Spacer(Modifier.height(14.dp))
            Text(
              text = strings.announceToGuesserHint(state.guesser.name),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              textAlign = TextAlign.Center,
            )
          }
        }
      },
    )

    if (!myCard.hasViewed) {
      Button(
        onClick = onMarkAnnounced,
        modifier = Modifier
          .fillMaxWidth()
          .height(56.dp),
        shape = RoundedCornerShape(20.dp),
        colors = ButtonDefaults.buttonColors(containerColor = accent),
      ) {
        Icon(Icons.Rounded.CheckCircle, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text(strings.announcedButton, style = MaterialTheme.typography.titleMedium)
      }
    } else {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MintEmeraldLight,
      ) {
        Text(
          text = strings.announcedDoneBanner(state.guesser.name),
          style = MaterialTheme.typography.titleSmall,
          color = MintEmeraldDark,
          textAlign = TextAlign.Center,
          modifier = Modifier.padding(14.dp),
        )
      }
    }
  }
}

@Composable
private fun MultiPhoneGuesserView(
  state: GameState,
  onConfirmGuess: (String) -> Unit,
) {
  val strings = LocalStrings.current
  var selectedExplainerId by remember(state.roundNumber) { mutableStateOf<String?>(null) }
  val announcedCount = state.assignments.count { it.hasViewed }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .padding(horizontal = 20.dp, vertical = 10.dp),
  ) {
    Column(
      modifier = Modifier
        .weight(1f)
        .verticalScroll(rememberScrollState()),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = SunnyAmber),
      ) {
        Column(modifier = Modifier.padding(16.dp)) {
          Text(
            text = strings.youAreGuesser,
            style = MaterialTheme.typography.labelLarge,
            color = Color(0xFF5A3B00),
          )
          Text(
            text = state.currentCard.word,
            style = MaterialTheme.typography.headlineLarge,
            color = Color(0xFF2B1B00),
          )
          Spacer(Modifier.height(4.dp))
          Text(
            text = strings.guesserAnnouncedProgress(announcedCount, state.assignments.size),
            style = MaterialTheme.typography.bodySmall,
            color = Color(0xFF4A3100),
          )
        }
      }

      state.assignments.forEach { assignment ->
        val isSelected = selectedExplainerId == assignment.playerId
        val accent = partyColor(assignment.avatarColorIndex)
        Card(
          onClick = { selectedExplainerId = assignment.playerId },
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(22.dp),
          colors = CardDefaults.cardColors(
            containerColor = if (isSelected) accent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface,
          ),
          border = BorderStroke(
            width = if (isSelected) 3.dp else 1.5.dp,
            color = if (isSelected) accent else MaterialTheme.colorScheme.outlineVariant,
          ),
        ) {
          Column(modifier = Modifier.padding(16.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                PlayerAvatar(assignment.avatarEmoji, assignment.avatarColorIndex, size = 38.dp)
                Column {
                  Text(text = assignment.playerName, style = MaterialTheme.typography.titleMedium)
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                  ) {
                    Icon(
                      imageVector = if (assignment.hasViewed) Icons.Rounded.CheckCircle else Icons.Rounded.HourglassEmpty,
                      contentDescription = null,
                      tint = if (assignment.hasViewed) MintEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                      modifier = Modifier.size(14.dp),
                    )
                    Text(
                      text = if (assignment.hasViewed) strings.announcedStatus else strings.readingStatus,
                      style = MaterialTheme.typography.labelSmall,
                      color = if (assignment.hasViewed) MintEmeraldDark else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              }
              if (isSelected) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = accent)
              }
            }
            Spacer(Modifier.height(10.dp))
            Text(
              text = assignment.definition,
              style = MaterialTheme.typography.bodyLarge,
            )
          }
        }
      }
    }

    Spacer(Modifier.height(10.dp))

    val pickedName = state.assignments.firstOrNull { it.playerId == selectedExplainerId }?.playerName
    Button(
      onClick = { selectedExplainerId?.let(onConfirmGuess) },
      enabled = selectedExplainerId != null,
      modifier = Modifier
        .fillMaxWidth()
        .height(58.dp),
      shape = RoundedCornerShape(20.dp),
      colors = ButtonDefaults.buttonColors(containerColor = MintEmerald),
    ) {
      Text(
        text = if (pickedName != null) strings.lockInPick(pickedName) else strings.pickRealDefinition,
        style = MaterialTheme.typography.titleMedium,
      )
    }
  }
}
