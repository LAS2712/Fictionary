package com.example.fictionary.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.fictionary.domain.GameState
import com.example.fictionary.domain.Player
import com.example.fictionary.domain.WinCondition
import com.example.fictionary.domain.WordCard
import com.example.fictionary.ui.i18n.LocalStrings
import com.example.fictionary.ui.theme.CoralPunch
import com.example.fictionary.ui.theme.CoralPunchLight
import com.example.fictionary.ui.theme.ElectricViolet
import com.example.fictionary.ui.theme.ElectricVioletDark
import com.example.fictionary.ui.theme.MintEmerald
import com.example.fictionary.ui.theme.MintEmeraldDark
import com.example.fictionary.ui.theme.MintEmeraldLight
import com.example.fictionary.ui.theme.PartyPalette
import com.example.fictionary.ui.theme.SunnyAmber
import com.example.fictionary.ui.theme.SunnyAmberDark
import com.example.fictionary.ui.theme.SunnyAmberLight
import com.example.fictionary.ui.theme.partyColor
import kotlin.random.Random

@Composable
fun FlipCard(
  flipped: Boolean,
  onClick: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
  front: @Composable () -> Unit,
  back: @Composable () -> Unit,
) {
  val rotation by animateFloatAsState(
    targetValue = if (flipped) 180f else 0f,
    animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
    label = "cardFlip",
  )

  Box(
    modifier = modifier
      .graphicsLayer {
        rotationY = rotation
        cameraDistance = 14f * density
      }
      .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
  ) {
    if (rotation <= 90f) {
      front()
    } else {
      Box(
        modifier = Modifier.graphicsLayer {
          rotationY = 180f
        },
      ) {
        back()
      }
    }
  }
}

@Composable
fun PlayerAvatar(
  emoji: String,
  colorIndex: Int,
  size: Dp = 44.dp,
  modifier: Modifier = Modifier,
) {
  val bg = partyColor(colorIndex)
  Box(
    modifier = modifier
      .size(size)
      .clip(CircleShape)
      .background(bg.copy(alpha = 0.18f))
      .border(2.dp, bg, CircleShape),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = emoji,
      fontSize = (size.value * 0.48f).sp,
    )
  }
}

@Composable
fun ScoreDeltaPill(
  delta: Int,
  modifier: Modifier = Modifier,
) {
  if (delta == 0) return
  val positive = delta > 0
  val bg = if (positive) MintEmeraldLight else CoralPunchLight
  val fg = if (positive) MintEmeraldDark else CoralPunch
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(50),
    color = bg,
    border = BorderStroke(1.5.dp, fg.copy(alpha = 0.4f)),
  ) {
    Text(
      text = if (positive) "+$delta pts" else "$delta pt",
      color = fg,
      style = MaterialTheme.typography.labelLarge,
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
    )
  }
}

@Composable
fun RoleBadgePill(
  isTruth: Boolean,
  modifier: Modifier = Modifier,
) {
  val strings = LocalStrings.current
  val bg = if (isTruth) MintEmeraldLight else CoralPunchLight
  val fg = if (isTruth) MintEmeraldDark else CoralPunch
  val text = if (isTruth) strings.truthBadge else strings.bluffBadge
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(50),
    color = bg,
    border = BorderStroke(1.5.dp, fg.copy(alpha = 0.45f)),
  ) {
    Text(
      text = text,
      color = fg,
      style = MaterialTheme.typography.labelMedium,
      textAlign = TextAlign.Center,
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
    )
  }
}

@Composable
fun WordHeroCard(
  card: WordCard,
  guesser: Player?,
  roundLabel: String,
  isSuddenDeath: Boolean = false,
  modifier: Modifier = Modifier,
) {
  val strings = LocalStrings.current
  Card(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(28.dp),
    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .background(
          Brush.linearGradient(
            colors = listOf(ElectricViolet, ElectricVioletDark, Color(0xFF8E2DE2)),
          ),
        )
        .padding(24.dp),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Surface(
            shape = RoundedCornerShape(50),
            color = Color.White.copy(alpha = 0.2f),
          ) {
            Text(
              text = roundLabel,
              color = Color.White,
              style = MaterialTheme.typography.labelMedium,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
            )
          }
          Surface(
            shape = RoundedCornerShape(50),
            color = SunnyAmber,
          ) {
            Text(
              text = card.partOfSpeech.uppercase(),
              color = Color(0xFF2B1B00),
              style = MaterialTheme.typography.labelMedium,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
            )
          }
          if (isSuddenDeath) {
            Surface(
              shape = RoundedCornerShape(50),
              color = CoralPunch,
            ) {
              Text(
                text = strings.suddenDeathBadge,
                color = Color.White,
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
              )
            }
          }
        }

        Spacer(Modifier.height(16.dp))

        Text(
          text = card.word,
          style = MaterialTheme.typography.displayMedium,
          color = Color.White,
          textAlign = TextAlign.Center,
        )

        if (card.pronunciation.isNotBlank()) {
          Spacer(Modifier.height(6.dp))
          Text(
            text = card.pronunciation,
            style = MaterialTheme.typography.titleMedium.copy(fontStyle = FontStyle.Italic),
            color = Color.White.copy(alpha = 0.85f),
            textAlign = TextAlign.Center,
          )
        }

        if (guesser != null) {
          Spacer(Modifier.height(18.dp))
          Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color.White.copy(alpha = 0.16f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f)),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Text(text = guesser.avatarEmoji, fontSize = 20.sp)
              Column {
                Text(
                  text = strings.roundGuesserLabel,
                  style = MaterialTheme.typography.labelSmall,
                  color = SunnyAmber,
                )
                Text(
                  text = guesser.name,
                  style = MaterialTheme.typography.titleMedium,
                  color = Color.White,
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun RevealPhaseContent(
  state: GameState,
  canAdvance: Boolean,
  waitingLabel: String,
  onNextRound: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = LocalStrings.current
  val outcome = state.outcome ?: return
  val realAssignment = state.assignments.firstOrNull { it.playerId == outcome.realExplainerId }
  val chosenAssignment = state.assignments.firstOrNull { it.playerId == outcome.chosenExplainerId }
  val guesser = state.guesser

  val bannerColor = if (outcome.guesserCorrect) MintEmerald else CoralPunch
  val bannerHeadline = if (outcome.guesserCorrect) {
    strings.spottedTruthHeadline(guesser.name)
  } else {
    strings.fooledGuesserHeadline(chosenAssignment?.playerName ?: "Bluffer", guesser.name)
  }
  val bannerSub = if (outcome.guesserCorrect) {
    strings.truthOutcomeSub(guesser.name, realAssignment?.playerName ?: "")
  } else {
    strings.bluffOutcomeSub(chosenAssignment?.playerName ?: "", guesser.name)
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 20.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    Card(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(26.dp),
      colors = CardDefaults.cardColors(containerColor = bannerColor),
      elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Text(
          text = if (outcome.guesserCorrect) strings.bullseyeBadge else strings.masterBluffBadge,
          style = MaterialTheme.typography.labelLarge,
          color = Color.White.copy(alpha = 0.9f),
        )
        Spacer(Modifier.height(6.dp))
        Text(
          text = bannerHeadline,
          style = MaterialTheme.typography.headlineMedium,
          color = Color.White,
          textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(6.dp))
        Text(
          text = bannerSub,
          style = MaterialTheme.typography.bodyMedium,
          color = Color.White.copy(alpha = 0.92f),
          textAlign = TextAlign.Center,
        )
      }
    }

    Card(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(22.dp),
      colors = CardDefaults.cardColors(containerColor = MintEmeraldLight),
      border = BorderStroke(2.dp, MintEmerald),
    ) {
      Column(modifier = Modifier.padding(18.dp)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.CheckCircle,
            contentDescription = null,
            tint = MintEmeraldDark,
            modifier = Modifier.size(20.dp),
          )
          Text(
            text = strings.realDefinitionOf(state.currentCard.word),
            style = MaterialTheme.typography.labelLarge,
            color = MintEmeraldDark,
          )
        }
        Spacer(Modifier.height(8.dp))
        Text(
          text = realAssignment?.definition ?: state.currentCard.trueDefinition,
          style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
          color = Color(0xFF0A2E20),
        )
        if (realAssignment != null) {
          Spacer(Modifier.height(6.dp))
          Text(
            text = strings.heldByPlayer(realAssignment.avatarEmoji, realAssignment.playerName),
            style = MaterialTheme.typography.labelMedium,
            color = MintEmeraldDark,
          )
        }
      }
    }

    Text(
      text = strings.allRoundCards,
      style = MaterialTheme.typography.titleMedium,
      color = MaterialTheme.colorScheme.onBackground,
    )

    state.assignments.forEach { assignment ->
      val isReal = assignment.isRealDefinition
      val wasPicked = assignment.playerId == outcome.chosenExplainerId
      val delta = outcome.scoreDeltas[assignment.playerId] ?: 0
      val borderColor = when {
        isReal -> MintEmerald
        wasPicked -> CoralPunch
        else -> MaterialTheme.colorScheme.outlineVariant
      }
      Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(if (isReal || wasPicked) 2.dp else 1.dp, borderColor),
      ) {
        Column(modifier = Modifier.padding(14.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              PlayerAvatar(
                emoji = assignment.avatarEmoji,
                colorIndex = assignment.avatarColorIndex,
                size = 36.dp,
              )
              Column {
                Text(
                  text = assignment.playerName,
                  style = MaterialTheme.typography.titleMedium,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                  Text(
                    text = if (isReal) strings.truthLabel else strings.bluffLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isReal) MintEmeraldDark else MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  if (wasPicked) {
                    Text(
                      text = strings.guessersPickTag,
                      style = MaterialTheme.typography.labelSmall,
                      color = CoralPunch,
                    )
                  }
                }
              }
            }
            ScoreDeltaPill(delta = delta)
          }
          Spacer(Modifier.height(8.dp))
          Text(
            text = assignment.definition,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }

    Text(
      text = strings.scoreboardTitle,
      style = MaterialTheme.typography.titleMedium,
      color = MaterialTheme.colorScheme.onBackground,
    )

    Card(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(22.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
      Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        state.rankedPlayers.forEachIndexed { idx, player ->
          val delta = outcome.scoreDeltas[player.id] ?: 0
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Text(
                text = "#${idx + 1}",
                style = MaterialTheme.typography.titleMedium,
                color = if (idx == 0) SunnyAmberDark else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.width(28.dp),
              )
              PlayerAvatar(player.avatarEmoji, player.avatarColorIndex, size = 34.dp)
              Text(
                text = player.name,
                style = MaterialTheme.typography.titleMedium,
              )
            }
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              if (delta != 0) ScoreDeltaPill(delta = delta)
              Text(
                text = strings.pointsShort(player.score),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = MaterialTheme.colorScheme.primary,
              )
            }
          }
        }
      }
    }

    Spacer(Modifier.height(4.dp))

    if (canAdvance) {
      Button(
        onClick = onNextRound,
        modifier = Modifier
          .fillMaxWidth()
          .height(58.dp),
        shape = RoundedCornerShape(20.dp),
      ) {
        Icon(
          imageVector = if (state.isMatchOverAfterReveal) Icons.Rounded.EmojiEvents else Icons.Rounded.PlayArrow,
          contentDescription = null,
        )
        Spacer(Modifier.width(8.dp))
        Text(
          text = if (state.isMatchOverAfterReveal) strings.seeFinalWinner else strings.nextRound,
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
          text = waitingLabel,
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
          modifier = Modifier.padding(16.dp),
        )
      }
    }

    Spacer(Modifier.height(16.dp))
  }
}

@Composable
fun ConfettiOverlay(modifier: Modifier = Modifier) {
  data class Particle(
    val xFraction: Float,
    val startY: Float,
    val speed: Float,
    val size: Float,
    val color: Color,
    val spin: Float,
  )

  val particles = remember {
    val rng = Random(42)
    List(42) {
      Particle(
        xFraction = rng.nextFloat(),
        startY = rng.nextFloat(),
        speed = 0.55f + rng.nextFloat() * 0.9f,
        size = 10f + rng.nextFloat() * 14f,
        color = PartyPalette[it % PartyPalette.size],
        spin = (rng.nextFloat() - 0.5f) * 360f,
      )
    }
  }

  val transition = rememberInfiniteTransition(label = "confetti")
  val progress by transition.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 4800, easing = LinearEasing),
      repeatMode = RepeatMode.Restart,
    ),
    label = "confettiProgress",
  )

  Canvas(modifier = modifier.fillMaxSize()) {
    particles.forEach { p ->
      val y = ((p.startY + progress * p.speed) % 1.15f - 0.08f) * size.height
      val x = p.xFraction * size.width
      val angle = p.spin * progress
      rotate(degrees = angle, pivot = Offset(x, y)) {
        drawRect(
          color = p.color.copy(alpha = 0.72f),
          topLeft = Offset(x - p.size / 2f, y - p.size / 4f),
          size = Size(p.size, p.size * 0.55f),
        )
      }
    }
  }
}

@Composable
fun GameOverPodiumContent(
  state: GameState,
  canPlayAgain: Boolean,
  onPlayAgain: () -> Unit,
  onExit: () -> Unit,
  exitLabel: String? = null,
  modifier: Modifier = Modifier,
) {
  val strings = LocalStrings.current
  val resolvedExitLabel = exitLabel ?: strings.backToHome
  val ranked = state.rankedPlayers
  val winner = ranked.firstOrNull()
  val bestBluffer = state.players.maxByOrNull { state.stats[it.id]?.successfulBluffs ?: 0 }
  val bestBluffs = bestBluffer?.let { state.stats[it.id]?.successfulBluffs ?: 0 } ?: 0
  val sharpestGuesser = state.players.maxByOrNull { state.stats[it.id]?.correctGuesses ?: 0 }
  val bestGuesses = sharpestGuesser?.let { state.stats[it.id]?.correctGuesses ?: 0 } ?: 0

  Box(modifier = modifier.fillMaxSize()) {
    ConfettiOverlay()

    Column(
      modifier = Modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 16.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Spacer(Modifier.height(8.dp))

      if (winner != null) {
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(30.dp),
          elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
        ) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .background(
                Brush.linearGradient(
                  listOf(SunnyAmber, Color(0xFFFF8C00), CoralPunch),
                ),
              )
              .padding(24.dp),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth(),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Text(text = "\uD83C\uDFC6", fontSize = 48.sp)
              Spacer(Modifier.height(6.dp))
              Text(
                text = strings.championBadge,
                style = MaterialTheme.typography.labelLarge,
                color = Color.White.copy(alpha = 0.92f),
              )
              Spacer(Modifier.height(10.dp))
              Text(text = winner.avatarEmoji, fontSize = 54.sp)
              Spacer(Modifier.height(6.dp))
              Text(
                text = winner.name,
                style = MaterialTheme.typography.displaySmall,
                color = Color.White,
                textAlign = TextAlign.Center,
              )
              Spacer(Modifier.height(6.dp))
              Surface(
                shape = RoundedCornerShape(50),
                color = Color.White.copy(alpha = 0.25f),
              ) {
                Text(
                  text = strings.pointsAndRounds(winner.score, state.roundNumber),
                  style = MaterialTheme.typography.titleMedium,
                  color = Color.White,
                  modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                )
              }
            }
          }
        }
      }

      if (bestBluffs > 0 || bestGuesses > 0) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          if (bestBluffer != null && bestBluffs > 0) {
            Card(
              modifier = Modifier.weight(1f),
              shape = RoundedCornerShape(22.dp),
              colors = CardDefaults.cardColors(containerColor = CoralPunchLight),
            ) {
              Column(
                modifier = Modifier.padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
              ) {
                Text(text = "\uD83C\uDFAD", fontSize = 26.sp)
                Text(
                  text = strings.masterBlufferAward,
                  style = MaterialTheme.typography.labelSmall,
                  color = CoralPunch,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                  text = bestBluffer.name,
                  style = MaterialTheme.typography.titleMedium,
                  color = Color(0xFF3E0012),
                  textAlign = TextAlign.Center,
                )
                Text(
                  text = strings.fooledCount(bestBluffs),
                  style = MaterialTheme.typography.bodySmall,
                  color = CoralPunch,
                )
              }
            }
          }
          if (sharpestGuesser != null && bestGuesses > 0) {
            Card(
              modifier = Modifier.weight(1f),
              shape = RoundedCornerShape(22.dp),
              colors = CardDefaults.cardColors(containerColor = MintEmeraldLight),
            ) {
              Column(
                modifier = Modifier.padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
              ) {
                Text(text = "\uD83D\uDD75\uFE0F", fontSize = 26.sp)
                Text(
                  text = strings.truthSeekerAward,
                  style = MaterialTheme.typography.labelSmall,
                  color = MintEmeraldDark,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                  text = sharpestGuesser.name,
                  style = MaterialTheme.typography.titleMedium,
                  color = Color(0xFF002B1B),
                  textAlign = TextAlign.Center,
                )
                Text(
                  text = strings.spottedCount(bestGuesses),
                  style = MaterialTheme.typography.bodySmall,
                  color = MintEmeraldDark,
                )
              }
            }
          }
        }
      }

      Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Text(
            text = strings.finalStandings,
            style = MaterialTheme.typography.titleLarge,
          )
          ranked.forEachIndexed { idx, player ->
            val medal = when (idx) {
              0 -> "\uD83E\uDD47"
              1 -> "\uD83E\uDD48"
              2 -> "\uD83E\uDD49"
              else -> "#${idx + 1}"
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Text(
                  text = medal,
                  style = MaterialTheme.typography.titleMedium,
                  modifier = Modifier.width(32.dp),
                  textAlign = TextAlign.Center,
                )
                PlayerAvatar(player.avatarEmoji, player.avatarColorIndex, size = 38.dp)
                Column {
                  Text(text = player.name, style = MaterialTheme.typography.titleMedium)
                  val st = state.stats[player.id]
                  if (st != null) {
                    Text(
                      text = strings.bluffsAndTruths(st.successfulBluffs, st.correctGuesses),
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              }
              Text(
                text = strings.pointsShort(player.score),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary,
              )
            }
          }
        }
      }

      if (canPlayAgain) {
        Button(
          onClick = onPlayAgain,
          modifier = Modifier
            .fillMaxWidth()
            .height(58.dp),
          shape = RoundedCornerShape(20.dp),
        ) {
          Icon(Icons.Rounded.Replay, contentDescription = null)
          Spacer(Modifier.width(8.dp))
          Text(strings.playAgain, style = MaterialTheme.typography.titleMedium)
        }
      }

      OutlinedButton(
        onClick = onExit,
        modifier = Modifier
          .fillMaxWidth()
          .height(54.dp),
        shape = RoundedCornerShape(20.dp),
      ) {
        Text(resolvedExitLabel, style = MaterialTheme.typography.titleMedium)
      }

      Spacer(Modifier.height(16.dp))
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScoreboardSheet(
  state: GameState,
  onDismiss: () -> Unit,
) {
  val strings = LocalStrings.current
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(strings.liveScoreboardTitle, style = MaterialTheme.typography.headlineSmall)
        val goalLabel = when (val wc = state.config.winCondition) {
          is WinCondition.FixedRounds -> strings.roundOfTotal(state.roundNumber, wc.rotations * state.players.size)
          is WinCondition.TargetScore -> strings.roundWithGoal(state.roundNumber, wc.points)
        }
        Surface(
          shape = RoundedCornerShape(50),
          color = MaterialTheme.colorScheme.primaryContainer,
        ) {
          Text(
            text = goalLabel,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
          )
        }
      }

      LazyColumn(
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        itemsIndexed(state.rankedPlayers) { idx, player ->
          Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(
              containerColor = if (player.id == state.guesserId) {
                SunnyAmberLight
              } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
              },
            ),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Text(
                  text = "#${idx + 1}",
                  style = MaterialTheme.typography.titleMedium,
                  modifier = Modifier.width(26.dp),
                )
                PlayerAvatar(player.avatarEmoji, player.avatarColorIndex, size = 38.dp)
                Column {
                  Text(
                    text = player.name,
                    style = MaterialTheme.typography.titleMedium,
                  )
                  if (player.id == state.guesserId) {
                    Text(
                      text = strings.currentGuesserLabel,
                      style = MaterialTheme.typography.labelSmall,
                      color = SunnyAmberDark,
                    )
                  }
                }
              }
              Text(
                text = strings.pointsShort(player.score),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary,
              )
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HowToPlaySheet(onDismiss: () -> Unit) {
  val strings = LocalStrings.current
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 22.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.AutoAwesome,
          contentDescription = null,
          tint = ElectricViolet,
          modifier = Modifier.size(28.dp),
        )
        Text(strings.rulesTitle, style = MaterialTheme.typography.headlineSmall)
      }

      RuleCard(
        step = "1",
        title = strings.rulesStep1Title,
        body = strings.rulesStep1Body,
        accent = ElectricViolet,
      )
      RuleCard(
        step = "2",
        title = strings.rulesStep2Title,
        body = strings.rulesStep2Body,
        accent = SunnyAmberDark,
      )
      RuleCard(
        step = "3",
        title = strings.rulesStep3Title,
        body = strings.rulesStep3Body,
        accent = CoralPunch,
      )

      Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(strings.scoringTwistTitle, style = MaterialTheme.typography.titleMedium)
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = strings.ruleGuesserRight,
              style = MaterialTheme.typography.bodyMedium,
              modifier = Modifier.weight(1f),
            )
            Text(
              text = strings.ruleGuesserRightPts,
              style = MaterialTheme.typography.labelLarge,
              color = MintEmeraldDark,
            )
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = strings.ruleGuesserWrong,
              style = MaterialTheme.typography.bodyMedium,
              modifier = Modifier.weight(1f),
            )
            Text(
              text = strings.ruleGuesserWrongPts,
              style = MaterialTheme.typography.labelLarge,
              color = CoralPunch,
            )
          }
          Text(
            text = strings.ruleProTip,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Surface(
          modifier = Modifier.weight(1f),
          shape = RoundedCornerShape(16.dp),
          color = CoralPunchLight,
        ) {
          Column(modifier = Modifier.padding(12.dp)) {
            Icon(Icons.Rounded.Visibility, contentDescription = null, tint = CoralPunch)
            Spacer(Modifier.height(4.dp))
            Text(strings.singlePhoneTitle, style = MaterialTheme.typography.labelLarge, color = CoralPunch)
            Text(
              strings.singlePhoneSubtitle,
              style = MaterialTheme.typography.bodySmall,
              color = Color(0xFF4A0A1B),
            )
          }
        }
        Surface(
          modifier = Modifier.weight(1f),
          shape = RoundedCornerShape(16.dp),
          color = MintEmeraldLight,
        ) {
          Column(modifier = Modifier.padding(12.dp)) {
            Icon(Icons.Rounded.Groups, contentDescription = null, tint = MintEmeraldDark)
            Spacer(Modifier.height(4.dp))
            Text(strings.multiPhoneTitle, style = MaterialTheme.typography.labelLarge, color = MintEmeraldDark)
            Text(
              strings.multiPhoneSubtitle,
              style = MaterialTheme.typography.bodySmall,
              color = Color(0xFF002B1B),
            )
          }
        }
      }

      Button(
        onClick = onDismiss,
        modifier = Modifier
          .fillMaxWidth()
          .height(52.dp),
        shape = RoundedCornerShape(18.dp),
      ) {
        Text(strings.gotItLetsPlay, style = MaterialTheme.typography.titleMedium)
      }
      Spacer(Modifier.height(20.dp))
    }
  }
}

@Composable
private fun RuleCard(
  step: String,
  title: String,
  body: String,
  accent: Color,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(12.dp),
    verticalAlignment = Alignment.Top,
  ) {
    Box(
      modifier = Modifier
        .size(32.dp)
        .clip(CircleShape)
        .background(accent),
      contentAlignment = Alignment.Center,
    ) {
      Text(text = step, color = Color.White, style = MaterialTheme.typography.titleSmall)
    }
    Column(modifier = Modifier.weight(1f)) {
      Text(text = title, style = MaterialTheme.typography.titleMedium)
      Spacer(Modifier.height(2.dp))
      Text(
        text = body,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}
