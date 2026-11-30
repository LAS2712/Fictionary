package com.example.fictionary.ui.decks

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.fictionary.AppContainer
import com.example.fictionary.domain.AppLanguage
import com.example.fictionary.domain.DeckSource
import com.example.fictionary.domain.WordCard
import com.example.fictionary.ui.i18n.LocalStrings
import com.example.fictionary.ui.theme.CoralPunch
import com.example.fictionary.ui.theme.MintEmeraldDark
import com.example.fictionary.ui.theme.MintEmeraldLight
import com.example.fictionary.ui.theme.partyColor
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeckDetailScreen(
  deckId: String,
  onBack: () -> Unit,
) {
  val strings = LocalStrings.current
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val snackbarHostState = remember { SnackbarHostState() }
  val repo = AppContainer.deckRepository
  val storeRepo = AppContainer.packStoreRepository
  val allDecks by repo.allDecksFlow.collectAsState(initial = repo.allDecksSnapshot())
  val deck = allDecks.firstOrNull { it.id == deckId }

  if (deck == null) {
    onBack()
    return
  }

  val isEditableCustom = deck.source == DeckSource.CUSTOM
  val isDownloadedPack = deck.source == DeckSource.DOWNLOADED
  val accent = partyColor(deck.accentColorIndex)
  val lang = AppLanguage.fromCode(deck.languageCode)

  var revealSpoilers by remember { mutableStateOf(false) }
  var editingWord by remember { mutableStateOf<WordCard?>(null) }
  var showWordEditor by remember { mutableStateOf(false) }
  var showDeleteDeckConfirm by remember { mutableStateOf(false) }

  val exportLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("application/json"),
  ) { uri ->
    if (uri != null) {
      scope.launch {
        val ok = runCatching {
          val payloadJson = storeRepo.serializeDeckAsPackJson(deck)
          context.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(payloadJson.toByteArray(Charsets.UTF_8))
          }
        }.isSuccess
        snackbarHostState.showSnackbar(
          if (ok) strings.exportSuccess else "Export failed.",
        )
      }
    }
  }

  Scaffold(
    snackbarHost = { SnackbarHost(snackbarHostState) },
    topBar = {
      TopAppBar(
        title = { Text("${deck.emoji} ${deck.name}", style = MaterialTheme.typography.titleLarge) },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back)
          }
        },
        actions = {
          if (deck.words.isNotEmpty() && isEditableCustom) {
            IconButton(
              onClick = {
                val safeName = deck.name.replace(Regex("[^A-Za-z0-9_-]"), "_").lowercase().ifBlank { "deck" }
                exportLauncher.launch("$safeName.fictpack.json")
              },
            ) {
              Icon(Icons.Rounded.FileUpload, contentDescription = strings.exportPack)
            }
          }
          if (isEditableCustom || isDownloadedPack) {
            IconButton(onClick = { showDeleteDeckConfirm = true }) {
              Icon(Icons.Rounded.Delete, contentDescription = strings.delete, tint = CoralPunch)
            }
          }
        },
      )
    },
    floatingActionButton = {
      if (isEditableCustom) {
        ExtendedFloatingActionButton(
          onClick = {
            editingWord = null
            showWordEditor = true
          },
          icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
          text = { Text(strings.addWordCard) },
          shape = RoundedCornerShape(20.dp),
        )
      }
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
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(22.dp),
          colors = CardDefaults.cardColors(containerColor = accent.copy(alpha = 0.12f)),
          border = BorderStroke(1.5.dp, accent.copy(alpha = 0.35f)),
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(text = deck.description, style = MaterialTheme.typography.bodyMedium)
            Text(
              text = "${lang.flag} ${lang.nativeName}  \u2022  ${strings.wordCountLabel(deck.words.size)}",
              style = MaterialTheme.typography.labelLarge,
              color = accent,
            )
          }
        }
      }

      if (!isEditableCustom && !revealSpoilers) {
        item {
          Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Text(text = "\uD83D\uDE48", fontSize = 42.sp)
              Text(strings.spoilerShieldTitle, style = MaterialTheme.typography.titleLarge)
              Text(
                text = strings.spoilerShieldBody,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
              )
              OutlinedButton(
                onClick = { revealSpoilers = true },
                shape = RoundedCornerShape(16.dp),
              ) {
                Icon(Icons.Rounded.Visibility, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(strings.peekAtWords(deck.words.size))
              }
            }
          }
        }
      } else {
        if (!isEditableCustom) {
          item {
            OutlinedButton(
              onClick = { revealSpoilers = false },
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(16.dp),
            ) {
              Icon(Icons.Rounded.VisibilityOff, contentDescription = null)
              Spacer(Modifier.width(8.dp))
              Text(strings.hideSpoilers)
            }
          }
        }

        if (deck.words.isEmpty()) {
          item {
            Card(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(22.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(26.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Text(text = "\u270D\uFE0F", fontSize = 40.sp)
                Text(strings.addWordCard, style = MaterialTheme.typography.titleLarge)
                Text(
                  text = "Tap '+' below to add your first word with 1 true definition and 2\u20136 fake definitions!",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  textAlign = TextAlign.Center,
                )
              }
            }
          }
        } else {
          items(deck.words, key = { it.id }) { card ->
            WordPreviewCard(
              card = card,
              editable = isEditableCustom,
              onEdit = {
                editingWord = card
                showWordEditor = true
              },
              onDelete = { repo.deleteWordFromCustomDeck(deck.id, card.id) },
            )
          }
        }
      }
    }
  }

  if (showWordEditor) {
    WordEditorDialog(
      initialCard = editingWord,
      onDismiss = { showWordEditor = false },
      onSave = { word, pos, pron, trueDef, fakeDefs ->
        repo.upsertWordInCustomDeck(
          deckId = deck.id,
          wordId = editingWord?.id,
          word = word,
          partOfSpeech = pos,
          pronunciation = pron,
          trueDefinition = trueDef,
          fakeDefinitions = fakeDefs,
        )
        showWordEditor = false
      },
    )
  }

  if (showDeleteDeckConfirm) {
    AlertDialog(
      onDismissRequest = { showDeleteDeckConfirm = false },
      title = { Text("${if (isDownloadedPack) strings.uninstall else strings.delete} '${deck.name}'?") },
      text = { Text(strings.wordCountLabel(deck.words.size)) },
      confirmButton = {
        TextButton(
          onClick = {
            showDeleteDeckConfirm = false
            if (isDownloadedPack) {
              repo.uninstallDownloadedPack(deck.id)
            } else {
              repo.deleteCustomDeck(deck.id)
            }
            onBack()
          },
        ) {
          Text(if (isDownloadedPack) strings.uninstall else strings.delete, color = CoralPunch)
        }
      },
      dismissButton = {
        TextButton(onClick = { showDeleteDeckConfirm = false }) {
          Text(strings.cancel)
        }
      },
    )
  }
}

@Composable
private fun WordPreviewCard(
  card: WordCard,
  editable: Boolean,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
) {
  val strings = LocalStrings.current
  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(text = card.word, style = MaterialTheme.typography.titleLarge)
          Text(
            text = buildString {
              append(card.partOfSpeech)
              if (card.pronunciation.isNotBlank()) append("  \u2022  ${card.pronunciation}")
            },
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        if (editable) {
          Row {
            IconButton(onClick = onEdit) {
              Icon(Icons.Rounded.Edit, contentDescription = null)
            }
            IconButton(onClick = onDelete) {
              Icon(Icons.Rounded.Delete, contentDescription = strings.delete, tint = CoralPunch)
            }
          }
        }
      }

      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MintEmeraldLight,
      ) {
        Column(modifier = Modifier.padding(10.dp)) {
          Text(
            text = strings.truthLabel,
            style = MaterialTheme.typography.labelSmall,
            color = MintEmeraldDark,
          )
          Text(
            text = card.trueDefinition,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = MintEmeraldDark,
          )
        }
      }

      Text(
        text = "${card.fakeDefinitions.size} ${strings.bluffLabel}",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WordEditorDialog(
  initialCard: WordCard?,
  onDismiss: () -> Unit,
  onSave: (String, String, String, String, List<String>) -> Unit,
) {
  val strings = LocalStrings.current
  var word by remember { mutableStateOf(initialCard?.word.orEmpty()) }
  var partOfSpeech by remember { mutableStateOf(initialCard?.partOfSpeech ?: "noun") }
  var pronunciation by remember { mutableStateOf(initialCard?.pronunciation.orEmpty()) }
  var trueDef by remember { mutableStateOf(initialCard?.trueDefinition.orEmpty()) }
  val fakeDefs = remember {
    mutableStateListOf<String>().apply {
      val initial = initialCard?.fakeDefinitions.orEmpty()
      if (initial.size >= 2) {
        addAll(initial)
      } else {
        addAll(initial)
        while (size < 3) add("")
      }
    }
  }

  val validFakeCount = fakeDefs.count { it.isNotBlank() }
  val canSave = word.isNotBlank() && trueDef.isNotBlank() && validFakeCount >= 1

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(strings.addWordCard) },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedTextField(
          value = word,
          onValueChange = { word = it },
          label = { Text("Word *") },
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth(),
        )

        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          listOf("noun", "verb", "adjective", "adverb").forEach { pos ->
            FilterChip(
              selected = partOfSpeech == pos,
              onClick = { partOfSpeech = pos },
              label = { Text(pos) },
            )
          }
        }

        OutlinedTextField(
          value = pronunciation,
          onValueChange = { pronunciation = it },
          label = { Text("Pronunciation (optional)") },
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth(),
        )

        OutlinedTextField(
          value = trueDef,
          onValueChange = { trueDef = it },
          label = { Text("${strings.truthLabel} *") },
          minLines = 2,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth(),
        )

        fakeDefs.forEachIndexed { idx, value ->
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            OutlinedTextField(
              value = value,
              onValueChange = { fakeDefs[idx] = it },
              label = { Text("${strings.bluffLabel} #${idx + 1}") },
              minLines = 2,
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.weight(1f),
            )
            if (fakeDefs.size > 2) {
              IconButton(onClick = { fakeDefs.removeAt(idx) }) {
                Icon(Icons.Rounded.Delete, contentDescription = strings.delete, tint = CoralPunch)
              }
            }
          }
        }

        if (fakeDefs.size < 6) {
          OutlinedButton(
            onClick = { fakeDefs.add("") },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
          ) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("+ ${strings.bluffLabel}")
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onSave(word, partOfSpeech, pronunciation, trueDef, fakeDefs.toList())
        },
        enabled = canSave,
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
