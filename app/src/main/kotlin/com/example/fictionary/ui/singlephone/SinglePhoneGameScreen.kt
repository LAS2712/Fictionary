package com.example.fictionary.ui.singlephone

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.fictionary.domain.GameState
import com.example.fictionary.domain.RoundPhase
import com.example.fictionary.domain.WinCondition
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
import com.example.fictionary.ui.theme.MintEmerald
import com.example.fictionary.ui.theme.SunnyAmber
import com.example.fictionary.ui.theme.partyColor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SinglePhoneGameScreen(
  viewModel: SinglePhoneGameViewModel,
  onExitGame: () -> Unit,
) {
  val strings = LocalStrings.current
  val stateOrNull by viewModel.gameState.collectAsState()
  val state = stateOrNull ?: return
  var showScoreboard by remember { mutableStateOf(false) }
  var showExitConfirm by remember { mutableStateOf(false) }

  val roundPillText = when (val wc = state.config.winCondition) {
    is WinCondition.FixedRounds -> strings.roundOfTotal(state.roundNumber, wc.rotations * state.players.size)
    is WinCondition.TargetScore -> strings.roundWithGoal(state.roundNumber, wc.points)
  }

  Scaffold(
    topBar = {
      TopAppBar(
        title = {
          Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.primaryContainer,
          ) {
            Text(
              text = roundPillText,
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
            )
          }
        },
        navigationIcon = {
          IconButton(onClick = { showExitConfirm = true }) {
            Icon(Icons.Rounded.Close, contentDescription = strings.leave)
          }
        },
        actions = {
          IconButton(onClick = { showScoreboard = true }) {
            Icon(Icons.Rounded.Leaderboard, contentDescription = strings.scoreboardTitle)
          }
        },
      )
    },
  ) { innerPadding ->
    AnimatedContent(
      targetState = state.phase,
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
      label = "singlePhonePhase",
    ) { phase ->
      when (phase) {
        RoundPhase.WORD_INTRO -> WordIntroStep(
          state = state,
          roundLabel = roundPillText,
          onStartPassing = viewModel::advanceFromWordIntro,
        )

        RoundPhase.PASS_AND_PEEK -> PassAndPeekStep(
          state = state,
          onNextExplainer = viewModel::advancePeek,
        )

        RoundPhase.GUESSING, RoundPhase.ANNOUNCING -> GuesserPickStep(
          state = state,
          onConfirmGuess = viewModel::submitGuess,
        )

        RoundPhase.REVEAL -> RevealPhaseContent(
          state = state,
          canAdvance = true,
          waitingLabel = "",
          onNextRound = viewModel::nextRoundOrFinish,
        )

        RoundPhase.GAME_OVER -> GameOverPodiumContent(
          state = state,
          canPlayAgain = true,
          onPlayAgain = viewModel::playAgain,
          onExit = {
            viewModel.endMatch()
            onExitGame()
          },
        )
      }
    }
  }

  if (showScoreboard) {
    ScoreboardSheet(state = state, onDismiss = { showScoreboard = false })
  }

  if (showExitConfirm) {
    AlertDialog(
      onDismissRequest = { showExitConfirm = false },
      title = { Text(strings.leaveMatchTitle) },
      text = { Text(strings.leaveMatchBody) },
      confirmButton = {
        TextButton(
          onClick = {
            showExitConfirm = false
            viewModel.endMatch()
            onExitGame()
          },
        ) {
          Text(strings.leave, color = CoralPunch)
        }
      },
      dismissButton = {
        TextButton(onClick = { showExitConfirm = false }) {
          Text(strings.keepPlaying)
        }
      },
    )
  }
}

@Composable
private fun WordIntroStep(
  state: GameState,
  roundLabel: String,
  onStartPassing: () -> Unit,
) {
  val strings = LocalStrings.current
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
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
      Column(
        modifier = Modifier.padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text = strings.howRoundPlaysTitle,
          style = MaterialTheme.typography.titleMedium,
        )
        Text(
          text = strings.howRoundPlaysBody(state.assignments.size, state.guesser.name),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    Spacer(Modifier.weight(1f))

    val firstExplainer = state.assignments.firstOrNull()
    Button(
      onClick = onStartPassing,
      modifier = Modifier
        .fillMaxWidth()
        .height(58.dp),
      shape = RoundedCornerShape(20.dp),
    ) {
      Icon(Icons.Rounded.PlayArrow, contentDescription = null)
      Spacer(Modifier.width(8.dp))
      Text(
        text = strings.passToPlayer(firstExplainer?.playerName ?: ""),
        style = MaterialTheme.typography.titleMedium,
      )
    }

    Spacer(Modifier.height(10.dp))
  }
}

@Composable
private fun PassAndPeekStep(
  state: GameState,
  onNextExplainer: () -> Unit,
) {
  val strings = LocalStrings.current
  val assignment = state.assignments.getOrNull(state.currentPeekIndex) ?: return
  var isFlipped by remember(state.roundNumber, state.currentPeekIndex) { mutableStateOf(false) }
  val accent = partyColor(assignment.avatarColorIndex)
  val isLastExplainer = state.currentPeekIndex == state.assignments.lastIndex
  val nextName = state.assignments.getOrNull(state.currentPeekIndex + 1)?.playerName ?: state.guesser.name

  Column(
    modifier = Modifier
      .fillMaxSize()
      .padding(horizontal = 20.dp, vertical = 12.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = strings.explainerProgress(state.currentPeekIndex + 1, state.assignments.size),
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.primary,
        )
        Text(
          text = strings.wordColon(state.currentCard.word),
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      LinearProgressIndicator(
        progress = { (state.currentPeekIndex + 1).toFloat() / state.assignments.size.toFloat() },
        modifier = Modifier
          .fillMaxWidth()
          .height(8.dp),
        color = accent,
      )
    }

    FlipCard(
      flipped = isFlipped,
      onClick = { if (!isFlipped) isFlipped = true },
      modifier = Modifier
        .fillMaxWidth()
        .weight(1f),
      front = {
        Card(
          modifier = Modifier.fillMaxSize(),
          shape = RoundedCornerShape(30.dp),
          elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
        ) {
          Box(
            modifier = Modifier
              .fillMaxSize()
              .background(Brush.linearGradient(listOf(accent, ElectricViolet)))
              .padding(28.dp),
            contentAlignment = Alignment.Center,
          ) {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
              Surface(
                shape = RoundedCornerShape(50),
                color = Color.White.copy(alpha = 0.22f),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp),
                  )
                  Text(
                    text = strings.eyesOnly,
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                  )
                }
              }

              Text(text = assignment.avatarEmoji, fontSize = 68.sp)

              Text(
                text = strings.passToPlayer(assignment.playerName),
                style = MaterialTheme.typography.displaySmall,
                color = Color.White,
                textAlign = TextAlign.Center,
              )

              Text(
                text = strings.noPeekingHint(state.guesser.name),
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.9f),
                textAlign = TextAlign.Center,
              )

              Spacer(Modifier.height(10.dp))

              Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color.White,
                shadowElevation = 4.dp,
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.TouchApp,
                    contentDescription = null,
                    tint = accent,
                  )
                  Text(
                    text = strings.tapCardToFlip,
                    style = MaterialTheme.typography.titleMedium,
                    color = accent,
                  )
                }
              }
            }
          }
        }
      },
      back = {
        Card(
          modifier = Modifier.fillMaxSize(),
          shape = RoundedCornerShape(30.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(3.dp, accent),
          elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
        ) {
          Column(
            modifier = Modifier
              .fillMaxSize()
              .verticalScroll(rememberScrollState())
              .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              PlayerAvatar(assignment.avatarEmoji, assignment.avatarColorIndex, size = 34.dp)
              Text(
                text = strings.playerCardTitle(assignment.playerName),
                style = MaterialTheme.typography.titleMedium,
                color = accent,
              )
            }

            Spacer(Modifier.height(14.dp))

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

            RoleBadgePill(isTruth = assignment.isRealDefinition)

            Spacer(Modifier.height(22.dp))

            Surface(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(22.dp),
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
            ) {
              Text(
                text = "\u201C${assignment.definition}\u201D",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(20.dp),
              )
            }

            Spacer(Modifier.height(16.dp))

            Text(
              text = strings.announceAloudHint,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              textAlign = TextAlign.Center,
            )
          }
        }
      },
    )

    if (isFlipped) {
      Button(
        onClick = {
          isFlipped = false
          onNextExplainer()
        },
        modifier = Modifier
          .fillMaxWidth()
          .height(58.dp),
        shape = RoundedCornerShape(20.dp),
        colors = ButtonDefaults.buttonColors(containerColor = accent),
      ) {
        Icon(Icons.Rounded.VisibilityOff, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text(
          text = if (isLastExplainer) strings.hideAndHandToGuesser(state.guesser.name) else strings.hideAndPassNext(nextName),
          style = MaterialTheme.typography.titleMedium,
        )
      }
    } else {
      Spacer(Modifier.height(58.dp))
    }
  }
}

@Composable
private fun GuesserPickStep(
  state: GameState,
  onConfirmGuess: (String) -> Unit,
) {
  val strings = LocalStrings.current
  var selectedExplainerId by remember(state.roundNumber) { mutableStateOf<String?>(null) }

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
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Text(text = state.guesser.avatarEmoji, fontSize = 36.sp)
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = strings.guesserTurnTitle(state.guesser.name),
              style = MaterialTheme.typography.titleLarge,
              color = Color(0xFF2B1B00),
            )
            Text(
              text = strings.whichDefinitionReal(state.currentCard.word),
              style = MaterialTheme.typography.bodyMedium,
              color = Color(0xFF4A3100),
            )
          }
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
          elevation = CardDefaults.cardElevation(defaultElevation = if (isSelected) 6.dp else 1.dp),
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
                Text(
                  text = assignment.playerName,
                  style = MaterialTheme.typography.titleMedium,
                )
              }
              if (isSelected) {
                Icon(
                  imageVector = Icons.Rounded.CheckCircle,
                  contentDescription = null,
                  tint = accent,
                )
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

      Spacer(Modifier.height(8.dp))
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
        text = if (pickedName != null) strings.lockInPick(pickedName) else strings.tapDefinitionAbove,
        style = MaterialTheme.typography.titleMedium,
      )
    }

    Spacer(Modifier.height(8.dp))
  }
}
