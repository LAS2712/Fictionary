package com.example.fictionary.ui.singlephone

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.fictionary.AppContainer
import com.example.fictionary.domain.AppLanguage
import com.example.fictionary.domain.GameEngine
import com.example.fictionary.ui.components.PlayerAvatar
import com.example.fictionary.ui.i18n.LocalStrings
import com.example.fictionary.ui.theme.partyColor

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SinglePhoneSetupScreen(
  viewModel: SinglePhoneGameViewModel,
  onBack: () -> Unit,
  onStartGame: () -> Unit,
) {
  val strings = LocalStrings.current
  val currentLang by AppContainer.deckRepository.appLanguage.collectAsState()
  val players by viewModel.draftPlayers.collectAsState()
  val useTargetScore by viewModel.useTargetScore.collectAsState()
  val rotations by viewModel.rotations.collectAsState()
  val targetScore by viewModel.targetScore.collectAsState()
  val allDecks by viewModel.allDecksFlow.collectAsState(
    initial = AppContainer.deckRepository.allDecksSnapshot(),
  )
  val activeDeckIds by viewModel.activeDeckIds.collectAsState()
  var showAllLanguages by remember { mutableStateOf(false) }

  val visibleDecks = remember(allDecks, currentLang, showAllLanguages) {
    if (showAllLanguages) allDecks else allDecks.filter { it.languageCode == currentLang.code }
  }
  val activeWordCount = allDecks.filter { it.id in activeDeckIds }.sumOf { it.words.size }

  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text(strings.singlePhoneSetupTitle, style = MaterialTheme.typography.titleLarge) },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back)
          }
        },
      )
    },
    bottomBar = {
      Surface(
        tonalElevation = 6.dp,
        shadowElevation = 8.dp,
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        ) {
          Button(
            onClick = {
              if (viewModel.startMatch()) onStartGame()
            },
            enabled = players.size >= GameEngine.MIN_PLAYERS && activeWordCount > 0,
            modifier = Modifier
              .fillMaxWidth()
              .height(56.dp),
            shape = RoundedCornerShape(20.dp),
          ) {
            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(
              text = strings.dealTheCards(activeWordCount),
              style = MaterialTheme.typography.titleMedium,
            )
          }
        }
      }
    },
  ) { innerPadding ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text(
            text = strings.playersHeader(players.size, GameEngine.MAX_PLAYERS),
            style = MaterialTheme.typography.titleLarge,
          )
          Text(
            text = strings.tapAvatarHint,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        if (players.size < GameEngine.MAX_PLAYERS) {
          OutlinedButton(
            onClick = viewModel::addPlayer,
            shape = RoundedCornerShape(14.dp),
          ) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text(strings.addPlayer)
          }
        }
      }

      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        players.forEachIndexed { idx, player ->
          Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, partyColor(player.avatarColorIndex).copy(alpha = 0.35f)),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              PlayerAvatar(
                emoji = player.avatarEmoji,
                colorIndex = player.avatarColorIndex,
                size = 44.dp,
                modifier = Modifier.clickable { viewModel.cyclePlayerAvatar(player.id) },
              )
              OutlinedTextField(
                value = player.name,
                onValueChange = { viewModel.updatePlayerName(player.id, it) },
                placeholder = { Text(strings.playerPlaceholder(idx + 1)) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f),
              )
              if (players.size > GameEngine.MIN_PLAYERS) {
                IconButton(onClick = { viewModel.removePlayer(player.id) }) {
                  Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = strings.delete,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          }
        }
      }

      Text(strings.matchEndHeader, style = MaterialTheme.typography.titleLarge)

      SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        SegmentedButton(
          selected = !useTargetScore,
          onClick = { viewModel.setUseTargetScore(false) },
          shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
        ) {
          Text(strings.fixedRounds)
        }
        SegmentedButton(
          selected = useTargetScore,
          onClick = { viewModel.setUseTargetScore(true) },
          shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
        ) {
          Text(strings.targetScore)
        }
      }

      Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          if (!useTargetScore) {
            Text(
              text = strings.fullRotationsInfo(rotations * players.size),
              style = MaterialTheme.typography.titleSmall,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              listOf(1, 2, 3, 4).forEach { r ->
                FilterChip(
                  selected = rotations == r,
                  onClick = { viewModel.setRotations(r) },
                  label = { Text(strings.rotationLabel(r, r * players.size)) },
                )
              }
            }
          } else {
            Text(
              text = strings.firstToPointsInfo(targetScore),
              style = MaterialTheme.typography.titleSmall,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              listOf(6, 10, 14, 20).forEach { pts ->
                FilterChip(
                  selected = targetScore == pts,
                  onClick = { viewModel.setTargetScore(pts) },
                  label = { Text(strings.pointsShort(pts)) },
                )
              }
            }
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "${strings.wordDecksHeader} (${currentLang.flag})",
          style = MaterialTheme.typography.titleLarge,
        )
        TextButton(onClick = { showAllLanguages = !showAllLanguages }) {
          Text(if (showAllLanguages) currentLang.nativeName else strings.showAllLanguages)
        }
      }

      FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        visibleDecks.forEach { deck ->
          val selected = deck.id in activeDeckIds
          val flagPrefix = if (showAllLanguages) "${AppLanguage.fromCode(deck.languageCode).flag} " else ""
          FilterChip(
            selected = selected,
            onClick = { viewModel.toggleDeck(deck.id) },
            label = { Text("$flagPrefix${deck.emoji} ${deck.name} (${deck.words.size})") },
          )
        }
      }

      Spacer(Modifier.height(12.dp))
    }
  }
}
