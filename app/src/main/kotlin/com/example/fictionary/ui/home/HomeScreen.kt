package com.example.fictionary.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.fictionary.AppContainer
import com.example.fictionary.domain.AppLanguage
import com.example.fictionary.ui.components.HowToPlaySheet
import com.example.fictionary.ui.components.ReportBugDialog
import com.example.fictionary.ui.components.getAppVersionLabel
import com.example.fictionary.ui.i18n.LocalStrings
import com.example.fictionary.ui.theme.CoralPunch
import com.example.fictionary.ui.theme.ElectricViolet
import com.example.fictionary.ui.theme.ElectricVioletDark
import com.example.fictionary.ui.theme.MintEmerald
import com.example.fictionary.ui.theme.SkyCyan
import com.example.fictionary.ui.theme.SunnyAmber

@Composable
fun HomeScreen(
  onSinglePhoneClick: () -> Unit,
  onMultiPhoneClick: () -> Unit,
  onDecksClick: () -> Unit,
  onPackStoreClick: () -> Unit,
) {
  val strings = LocalStrings.current
  val repo = AppContainer.deckRepository
  val currentLanguage by repo.appLanguage.collectAsState()
  val allDecks by repo.allDecksFlow.collectAsState(initial = repo.allDecksSnapshot())
  val activeDeckIds by repo.activeDeckIds.collectAsState()
  val activeDecksCount = remember(allDecks, activeDeckIds) {
    allDecks.count { it.id in activeDeckIds }
  }
  val activeWordCount = remember(allDecks, activeDeckIds) {
    allDecks.filter { it.id in activeDeckIds }.sumOf { it.words.size }
  }

  val context = LocalContext.current
  val appVersion = remember(context) { getAppVersionLabel(context) }

  var showRules by remember { mutableStateOf(false) }
  var showLanguageDialog by remember { mutableStateOf(false) }
  var showBugReportDialog by remember { mutableStateOf(false) }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .safeDrawingPadding()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 20.dp, vertical = 14.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // Top Quick Bar with Beta Pill + Language Switcher
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Surface(
        onClick = { showBugReportDialog = true },
        shape = RoundedCornerShape(50),
        color = CoralPunch.copy(alpha = 0.14f),
        border = BorderStroke(1.5.dp, CoralPunch.copy(alpha = 0.55f)),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Science,
            contentDescription = null,
            tint = CoralPunch,
            modifier = Modifier.size(16.dp),
          )
          Text(
            text = "${strings.betaBadge} \u2022 v$appVersion",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = CoralPunch,
          )
        }
      }

      Surface(
        onClick = { showLanguageDialog = true },
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
        shadowElevation = 2.dp,
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Language,
            contentDescription = null,
            tint = ElectricViolet,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text = "${currentLanguage.flag} ${currentLanguage.nativeName}",
            style = MaterialTheme.typography.labelLarge,
          )
        }
      }
    }

    // Playful Party Card-Fan Hero
    HeroBanner(wordCount = activeWordCount, deckCount = activeDecksCount)

    Text(
      text = strings.chooseGameMode,
      style = MaterialTheme.typography.titleLarge,
      color = MaterialTheme.colorScheme.onBackground,
    )

    ModeActionCard(
      title = strings.singlePhoneTitle,
      subtitle = strings.singlePhoneSubtitle,
      badge = strings.singlePhoneBadge,
      icon = Icons.Rounded.PhoneAndroid,
      gradientColors = listOf(CoralPunch, Color(0xFFFF7A3D)),
      onClick = onSinglePhoneClick,
    )

    ModeActionCard(
      title = strings.multiPhoneTitle,
      subtitle = strings.multiPhoneSubtitle,
      badge = strings.multiPhoneBadge,
      icon = Icons.Rounded.Wifi,
      gradientColors = listOf(ElectricViolet, SkyCyan),
      onClick = onMultiPhoneClick,
    )

    // Secondary Utility Row
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      UtilityTile(
        title = strings.wordDecksTitle,
        subtitle = strings.wordDecksSubtitle(activeWordCount),
        icon = Icons.Rounded.Style,
        accent = MintEmerald,
        onClick = onDecksClick,
        modifier = Modifier.weight(1f),
      )
      UtilityTile(
        title = strings.packStoreTitle,
        subtitle = strings.packStoreSubtitle,
        icon = Icons.Rounded.CloudDownload,
        accent = ElectricViolet,
        onClick = onPackStoreClick,
        modifier = Modifier.weight(1f),
      )
    }

    // How to Play Banner Tile
    Card(
      onClick = { showRules = true },
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(20.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(1.5.dp, SunnyAmber.copy(alpha = 0.5f)),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Box(
          modifier = Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(SunnyAmber.copy(alpha = 0.2f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
            contentDescription = null,
            tint = SunnyAmber,
            modifier = Modifier.size(22.dp),
          )
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(text = strings.howToPlayTitle, style = MaterialTheme.typography.titleMedium)
          Text(
            text = strings.howToPlaySubtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Icon(
          imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    // Report a Bug Banner Tile
    Card(
      onClick = { showBugReportDialog = true },
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(20.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(1.5.dp, CoralPunch.copy(alpha = 0.45f)),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Box(
          modifier = Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(CoralPunch.copy(alpha = 0.16f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.BugReport,
            contentDescription = null,
            tint = CoralPunch,
            modifier = Modifier.size(22.dp),
          )
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(text = strings.reportBugTitle, style = MaterialTheme.typography.titleMedium)
          Text(
            text = strings.reportBugSubtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Icon(
          imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    Spacer(Modifier.height(10.dp))
  }

  if (showRules) {
    HowToPlaySheet(onDismiss = { showRules = false })
  }

  if (showBugReportDialog) {
    ReportBugDialog(
      currentLanguage = currentLanguage,
      activeDecksCount = activeDecksCount,
      activeWordCount = activeWordCount,
      onDismiss = { showBugReportDialog = false },
    )
  }

  if (showLanguageDialog) {
    LanguagePickerDialog(
      currentLanguage = currentLanguage,
      onSelect = { lang ->
        repo.setAppLanguage(lang)
        showLanguageDialog = false
      },
      onDismiss = { showLanguageDialog = false },
    )
  }
}

@Composable
private fun LanguagePickerDialog(
  currentLanguage: AppLanguage,
  onSelect: (AppLanguage) -> Unit,
  onDismiss: () -> Unit,
) {
  val strings = LocalStrings.current
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(strings.languageDialogTitle) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = strings.languageDialogSubtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        AppLanguage.entries.forEach { lang ->
          val selected = lang == currentLanguage
          Card(
            onClick = { onSelect(lang) },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
              containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
            ),
            border = BorderStroke(
              width = if (selected) 2.dp else 1.dp,
              color = if (selected) ElectricViolet else MaterialTheme.colorScheme.outlineVariant,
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
                Text(text = lang.flag, fontSize = 24.sp)
                Column {
                  Text(text = lang.nativeName, style = MaterialTheme.typography.titleMedium)
                  if (lang.isRtl) {
                    Text(
                      text = "RTL \u2022 \u05DE\u05D9\u05DE\u05D9\u05DF \u05DC\u05E9\u05DE\u05D0\u05DC",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              }
              if (selected) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = ElectricViolet)
              }
            }
          }
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) {
        Text(strings.close)
      }
    },
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HeroBanner(wordCount: Int, deckCount: Int) {
  val strings = LocalStrings.current
  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(30.dp),
    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .background(
          Brush.linearGradient(
            listOf(ElectricViolet, ElectricVioletDark, Color(0xFF9C27B0)),
          ),
        )
        .padding(22.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Surface(
              shape = RoundedCornerShape(50),
              color = SunnyAmber,
            ) {
              Text(
                text = strings.heroBadge,
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF2B1B00),
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              )
            }
            Surface(
              shape = RoundedCornerShape(50),
              color = CoralPunch,
              border = BorderStroke(1.dp, Color.White.copy(alpha = 0.7f)),
            ) {
              Text(
                text = strings.betaBadge,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Black,
                color = Color.White,
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
              )
            }
          }
          Spacer(Modifier.height(10.dp))
          Text(
            text = strings.appTitle,
            style = MaterialTheme.typography.displayLarge,
            color = Color.White,
          )
          Spacer(Modifier.height(6.dp))
          Text(
            text = strings.heroTagline,
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.88f),
          )
          Spacer(Modifier.height(12.dp))
          Text(
            text = strings.decksAndWordsReady(deckCount, wordCount),
            style = MaterialTheme.typography.labelMedium,
            color = SunnyAmber,
          )
        }

        Box(
          modifier = Modifier
            .size(96.dp)
            .padding(start = 6.dp),
          contentAlignment = Alignment.Center,
        ) {
          MiniCardBadge(
            text = "?",
            color = CoralPunch,
            modifier = Modifier
              .offset(x = (-14).dp, y = 4.dp)
              .rotate(-14f),
          )
          MiniCardBadge(
            text = "!",
            color = MintEmerald,
            modifier = Modifier
              .offset(x = 14.dp, y = 4.dp)
              .rotate(14f),
          )
          MiniCardBadge(
            text = "\uD83C\uDFAD",
            color = SunnyAmber,
            modifier = Modifier.offset(y = (-4).dp),
          )
        }
      }
    }
  }
}

@Composable
private fun MiniCardBadge(
  text: String,
  color: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier.size(width = 48.dp, height = 64.dp),
    shape = RoundedCornerShape(14.dp),
    color = color,
    border = BorderStroke(2.dp, Color.White),
    shadowElevation = 4.dp,
  ) {
    Box(contentAlignment = Alignment.Center) {
      Text(
        text = text,
        fontSize = 22.sp,
        fontWeight = FontWeight.Black,
        color = Color.White,
      )
    }
  }
}

@Composable
private fun ModeActionCard(
  title: String,
  subtitle: String,
  badge: String,
  icon: ImageVector,
  gradientColors: List<Color>,
  onClick: () -> Unit,
) {
  Card(
    onClick = onClick,
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(26.dp),
    elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .background(Brush.linearGradient(gradientColors))
        .padding(20.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        Box(
          modifier = Modifier
            .size(58.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White.copy(alpha = 0.22f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(30.dp),
          )
        }

        Column(modifier = Modifier.weight(1f)) {
          Surface(
            shape = RoundedCornerShape(50),
            color = Color.White.copy(alpha = 0.24f),
          ) {
            Text(
              text = badge,
              style = MaterialTheme.typography.labelSmall,
              color = Color.White,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
            )
          }
          Spacer(Modifier.height(6.dp))
          Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = Color.White,
          )
          Spacer(Modifier.height(3.dp))
          Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.92f),
          )
        }

        Box(
          modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.25f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(20.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun UtilityTile(
  title: String,
  subtitle: String,
  icon: ImageVector,
  accent: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Card(
    onClick = onClick,
    modifier = modifier,
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.5.dp, accent.copy(alpha = 0.35f)),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Box(
        modifier = Modifier
          .size(42.dp)
          .clip(RoundedCornerShape(14.dp))
          .background(accent.copy(alpha = 0.18f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = accent,
          modifier = Modifier.size(24.dp),
        )
      }
      Text(text = title, style = MaterialTheme.typography.titleMedium)
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}
