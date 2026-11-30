package com.example.fictionary.ui.decks

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.fictionary.AppContainer
import com.example.fictionary.domain.AppLanguage
import com.example.fictionary.domain.DeckSource
import com.example.fictionary.domain.WordDeck
import com.example.fictionary.ui.i18n.LocalStrings
import com.example.fictionary.ui.theme.DeckEmojis
import com.example.fictionary.ui.theme.ElectricViolet
import com.example.fictionary.ui.theme.MintEmeraldDark
import com.example.fictionary.ui.theme.MintEmeraldLight
import com.example.fictionary.ui.theme.PartyPalette
import com.example.fictionary.ui.theme.partyColor

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DecksScreen(
  onBack: () -> Unit,
  onOpenDeck: (String) -> Unit,
  onOpenPackStore: () -> Unit,
) {
  val strings = LocalStrings.current
  val repo = AppContainer.deckRepository
  val currentLang by repo.appLanguage.collectAsState()
  val allDecks by repo.allDecksFlow.collectAsState(initial = repo.allDecksSnapshot())
  val activeDeckIds by repo.activeDeckIds.collectAsState()

  var selectedLangFilter by remember(currentLang) { mutableStateOf<String?>(currentLang.code) }
  var showCreateDialog by remember { mutableStateOf(false) }

  val filteredDecks = remember(allDecks, selectedLangFilter) {
    allDecks.filter { deck ->
      selectedLangFilter == null || deck.languageCode.equals(selectedLangFilter, ignoreCase = true)
    }
  }
  val customDecks = filteredDecks.filter { it.source == DeckSource.CUSTOM }
  val downloadedDecks = filteredDecks.filter { it.source == DeckSource.DOWNLOADED }
  val builtInDecks = filteredDecks.filter { it.source == DeckSource.BUILT_IN }

  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text(strings.decksScreenTitle, style = MaterialTheme.typography.titleLarge) },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back)
          }
        },
        actions = {
          IconButton(onClick = onOpenPackStore) {
            Icon(Icons.Rounded.CloudDownload, contentDescription = strings.packStoreTitle, tint = ElectricViolet)
          }
        },
      )
    },
    floatingActionButton = {
      ExtendedFloatingActionButton(
        onClick = { showCreateDialog = true },
        icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
        text = { Text(strings.newCustomDeck) },
        shape = RoundedCornerShape(20.dp),
      )
    },
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
      contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 96.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          FilterChip(
            selected = selectedLangFilter == null,
            onClick = { selectedLangFilter = null },
            label = { Text(strings.allLanguagesChip) },
          )
          AppLanguage.entries.forEach { lang ->
            FilterChip(
              selected = selectedLangFilter == lang.code,
              onClick = { selectedLangFilter = lang.code },
              label = { Text("${lang.flag} ${lang.nativeName}") },
            )
          }
        }
      }

      if (customDecks.isNotEmpty()) {
        item {
          Text(
            text = strings.yourCustomDecks,
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(top = 4.dp),
          )
        }
        items(customDecks, key = { it.id }) { deck ->
          DeckListCard(
            deck = deck,
            isActive = deck.id in activeDeckIds,
            onToggleActive = { repo.toggleDeckActive(deck.id) },
            onClick = { onOpenDeck(deck.id) },
          )
        }
      }

      if (downloadedDecks.isNotEmpty()) {
        item {
          Text(
            text = strings.downloadedPacksSection,
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(top = 8.dp),
          )
        }
        items(downloadedDecks, key = { it.id }) { deck ->
          DeckListCard(
            deck = deck,
            isActive = deck.id in activeDeckIds,
            onToggleActive = { repo.toggleDeckActive(deck.id) },
            onClick = { onOpenDeck(deck.id) },
          )
        }
      }

      item {
        Text(
          text = strings.builtInDecksSection(builtInDecks.sumOf { it.words.size }),
          style = MaterialTheme.typography.titleLarge,
          modifier = Modifier.padding(top = 8.dp),
        )
      }

      items(builtInDecks, key = { it.id }) { deck ->
        DeckListCard(
          deck = deck,
          isActive = deck.id in activeDeckIds,
          onToggleActive = { repo.toggleDeckActive(deck.id) },
          onClick = { onOpenDeck(deck.id) },
        )
      }
    }
  }

  if (showCreateDialog) {
    CreateDeckDialog(
      defaultLanguage = currentLang,
      onDismiss = { showCreateDialog = false },
      onCreate = { name, desc, emoji, colorIdx, langCode ->
        val created = repo.createCustomDeck(name, desc, emoji, colorIdx, langCode)
        showCreateDialog = false
        onOpenDeck(created.id)
      },
    )
  }
}

@Composable
private fun DeckListCard(
  deck: WordDeck,
  isActive: Boolean,
  onToggleActive: () -> Unit,
  onClick: () -> Unit,
) {
  val strings = LocalStrings.current
  val accent = partyColor(deck.accentColorIndex)
  val lang = AppLanguage.fromCode(deck.languageCode)

  Card(
    onClick = onClick,
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(if (isActive) 2.dp else 1.dp, if (isActive) accent else MaterialTheme.colorScheme.outlineVariant),
    elevation = CardDefaults.cardElevation(defaultElevation = if (isActive) 3.dp else 1.dp),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier = Modifier
          .size(50.dp)
          .clip(RoundedCornerShape(16.dp))
          .background(accent.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center,
      ) {
        Text(text = deck.emoji, fontSize = 26.sp)
      }

      Column(modifier = Modifier.weight(1f)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(text = deck.name, style = MaterialTheme.typography.titleMedium)
          when (deck.source) {
            DeckSource.CUSTOM -> Surface(
              shape = RoundedCornerShape(50),
              color = accent.copy(alpha = 0.16f),
            ) {
              Text(
                text = strings.customBadge,
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
              )
            }

            DeckSource.DOWNLOADED -> Surface(
              shape = RoundedCornerShape(50),
              color = MintEmeraldLight,
            ) {
              Text(
                text = strings.packBadge,
                style = MaterialTheme.typography.labelSmall,
                color = MintEmeraldDark,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
              )
            }

            DeckSource.BUILT_IN -> Unit
          }
        }
        Text(
          text = deck.description,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 2,
        )
        Spacer(Modifier.height(4.dp))
        Text(
          text = "${lang.flag} ${strings.wordCountLabel(deck.words.size)}",
          style = MaterialTheme.typography.labelMedium,
          color = accent,
        )
      }

      Switch(
        checked = isActive,
        onCheckedChange = { onToggleActive() },
      )
      Icon(
        imageVector = Icons.Rounded.ChevronRight,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreateDeckDialog(
  defaultLanguage: AppLanguage,
  onDismiss: () -> Unit,
  onCreate: (String, String, String, Int, String) -> Unit,
) {
  val strings = LocalStrings.current
  var name by remember { mutableStateOf("") }
  var description by remember { mutableStateOf("") }
  var emoji by remember { mutableStateOf(DeckEmojis.first()) }
  var colorIndex by remember { mutableIntStateOf(0) }
  var selectedLang by remember { mutableStateOf(defaultLanguage) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(strings.newCustomDeck) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text("Deck Name") },
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = description,
          onValueChange = { description = it },
          label = { Text("Description") },
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth(),
        )

        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          AppLanguage.entries.forEach { lang ->
            FilterChip(
              selected = selectedLang == lang,
              onClick = { selectedLang = lang },
              label = { Text("${lang.flag} ${lang.nativeName}") },
            )
          }
        }

        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          DeckEmojis.forEach { e ->
            val selected = emoji == e
            Box(
              modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(if (selected) partyColor(colorIndex).copy(alpha = 0.2f) else Color.Transparent)
                .border(
                  width = if (selected) 2.dp else 1.dp,
                  color = if (selected) partyColor(colorIndex) else MaterialTheme.colorScheme.outlineVariant,
                  shape = RoundedCornerShape(12.dp),
                )
                .clickable { emoji = e },
              contentAlignment = Alignment.Center,
            ) {
              Text(text = e, fontSize = 20.sp)
            }
          }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          PartyPalette.forEachIndexed { idx, color ->
            Box(
              modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(color)
                .border(
                  width = if (colorIndex == idx) 3.dp else 0.dp,
                  color = MaterialTheme.colorScheme.onSurface,
                  shape = CircleShape,
                )
                .clickable { colorIndex = idx },
            )
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onCreate(name, description, emoji, colorIndex, selectedLang.code) },
        enabled = name.isNotBlank(),
      ) {
        Text(strings.save)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(strings.cancel)
      }
    },
  )
}
