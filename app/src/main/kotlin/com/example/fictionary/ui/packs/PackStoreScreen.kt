package com.example.fictionary.ui.packs

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SystemUpdateAlt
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
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.fictionary.AppContainer
import com.example.fictionary.domain.AppLanguage
import com.example.fictionary.packs.PackCatalogEntry
import com.example.fictionary.packs.PackPriceModel
import com.example.fictionary.ui.i18n.LocalStrings
import com.example.fictionary.ui.theme.CoralPunch
import com.example.fictionary.ui.theme.MintEmerald
import com.example.fictionary.ui.theme.MintEmeraldDark
import com.example.fictionary.ui.theme.MintEmeraldLight
import com.example.fictionary.ui.theme.SunnyAmber
import com.example.fictionary.ui.theme.SunnyAmberDark
import com.example.fictionary.ui.theme.SunnyAmberLight
import com.example.fictionary.ui.theme.partyColor
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PackStoreScreen(
  onBack: () -> Unit,
) {
  val strings = LocalStrings.current
  val context = LocalContext.current
  val storeRepo = AppContainer.packStoreRepository
  val deckRepo = AppContainer.deckRepository
  val scope = rememberCoroutineScope()
  val snackbarHostState = remember { SnackbarHostState() }

  val catalog by storeRepo.catalog.collectAsState()
  val isLoading by storeRepo.isLoadingCatalog.collectAsState()
  val statusNote by storeRepo.catalogStatusNote.collectAsState()
  val downloadingIds by storeRepo.downloadingPackIds.collectAsState()
  val catalogUrl by storeRepo.catalogUrl.collectAsState()
  val downloadedDecks by deckRepo.downloadedDecks.collectAsState()
  val ownedProductIds by storeRepo.billingProvider.ownedProductIds.collectAsState()

  var selectedLangFilter by remember { mutableStateOf<String?>(null) } // null = All
  var showImportUrlDialog by remember { mutableStateOf(false) }
  var showCatalogSettingsDialog by remember { mutableStateOf(false) }

  LaunchedEffect(Unit) {
    storeRepo.refreshCatalog()
  }

  val fileImportLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument(),
  ) { uri ->
    if (uri != null) {
      scope.launch {
        val raw = runCatching {
          context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
        }.getOrNull()
        if (raw.isNullOrBlank()) {
          snackbarHostState.showSnackbar("Could not read selected file.")
        } else {
          val res = storeRepo.importPackFromJsonString(raw)
          if (res.isSuccess) {
            snackbarHostState.showSnackbar(strings.packInstalledMsg(res.getOrThrow().name))
          } else {
            snackbarHostState.showSnackbar(res.exceptionOrNull()?.message ?: "Invalid pack file.")
          }
        }
      }
    }
  }

  val visiblePacks = remember(catalog, selectedLangFilter) {
    catalog.packs.filter { entry ->
      selectedLangFilter == null || entry.languageCode.equals(selectedLangFilter, ignoreCase = true)
    }
  }

  Scaffold(
    snackbarHost = { SnackbarHost(snackbarHostState) },
    topBar = {
      TopAppBar(
        title = { Text(strings.packStoreHeader, style = MaterialTheme.typography.titleLarge) },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back)
          }
        },
        actions = {
          IconButton(onClick = { showCatalogSettingsDialog = true }) {
            Icon(Icons.Rounded.Settings, contentDescription = strings.catalogUrlSettings)
          }
          IconButton(onClick = { scope.launch { storeRepo.refreshCatalog() } }) {
            Icon(Icons.Rounded.Refresh, contentDescription = strings.refreshCatalog)
          }
        },
      )
    },
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
      contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Import actions row (URL & File)
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedButton(
            onClick = { showImportUrlDialog = true },
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(16.dp),
          ) {
            Icon(Icons.Rounded.Link, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(strings.importFromUrl)
          }
          OutlinedButton(
            onClick = { fileImportLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(16.dp),
          ) {
            Icon(Icons.Rounded.FileOpen, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(strings.importFromFile)
          }
        }
      }

      // Language filter chips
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

      if (statusNote != null) {
        item {
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
          ) {
            Text(
              text = statusNote!!,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            )
          }
        }
      }

      if (isLoading) {
        item {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .padding(vertical = 32.dp),
            contentAlignment = Alignment.Center,
          ) {
            CircularProgressIndicator()
          }
        }
      } else {
        items(visiblePacks, key = { it.id }) { entry ->
          val installedDeck = downloadedDecks.firstOrNull { it.id == entry.id }
          val isDownloading = entry.id in downloadingIds
          val isPremiumLocked = entry.priceModel is PackPriceModel.Premium &&
            entry.priceModel.productId !in ownedProductIds

          PackCatalogCard(
            entry = entry,
            installedVersion = installedDeck?.packVersion,
            isDownloading = isDownloading,
            isPremiumLocked = isPremiumLocked,
            onDownloadOrUpdate = {
              scope.launch {
                val res = storeRepo.downloadAndInstallPack(entry)
                if (res.isSuccess) {
                  snackbarHostState.showSnackbar(strings.packInstalledMsg(entry.name))
                } else {
                  snackbarHostState.showSnackbar(res.exceptionOrNull()?.message ?: "Download failed.")
                }
              }
            },
            onUnlockPremium = { productId ->
              scope.launch {
                val unlockRes = storeRepo.billingProvider.purchase(productId)
                if (unlockRes.isSuccess) {
                  val dlRes = storeRepo.downloadAndInstallPack(entry)
                  if (dlRes.isSuccess) {
                    snackbarHostState.showSnackbar(strings.packInstalledMsg(entry.name))
                  }
                }
              }
            },
            onUninstall = {
              storeRepo.uninstallPack(entry.id)
            },
          )
        }
      }

      item { Spacer(Modifier.height(20.dp)) }
    }
  }

  if (showImportUrlDialog) {
    var urlInput by remember { mutableStateOf("") }
    AlertDialog(
      onDismissRequest = { showImportUrlDialog = false },
      title = { Text(strings.importFromUrl) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = "Paste a direct HTTPS link to any .fictpack.json file.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          OutlinedTextField(
            value = urlInput,
            onValueChange = { urlInput = it },
            placeholder = { Text("https://example.com/my-pack.fictpack.json") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            showImportUrlDialog = false
            scope.launch {
              val res = storeRepo.importPackFromUrl(urlInput)
              if (res.isSuccess) {
                snackbarHostState.showSnackbar(strings.packInstalledMsg(res.getOrThrow().name))
              } else {
                snackbarHostState.showSnackbar(res.exceptionOrNull()?.message ?: "Import failed.")
              }
            }
          },
          enabled = urlInput.isNotBlank(),
        ) {
          Text(strings.downloadPack)
        }
      },
      dismissButton = {
        TextButton(onClick = { showImportUrlDialog = false }) {
          Text(strings.cancel)
        }
      },
    )
  }

  if (showCatalogSettingsDialog) {
    var inputUrl by remember { mutableStateOf(catalogUrl) }
    AlertDialog(
      onDismissRequest = { showCatalogSettingsDialog = false },
      title = { Text(strings.catalogUrlSettings) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = "Point to your own GitHub Pages / HTTPS catalog.json URL, or leave blank to use the built-in starter catalog.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          OutlinedTextField(
            value = inputUrl,
            onValueChange = { inputUrl = it },
            placeholder = { Text("https://yourname.github.io/fictionary/catalog.json") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            storeRepo.setCatalogUrl(inputUrl)
            showCatalogSettingsDialog = false
            scope.launch { storeRepo.refreshCatalog() }
          },
        ) {
          Text(strings.save)
        }
      },
      dismissButton = {
        TextButton(onClick = { showCatalogSettingsDialog = false }) {
          Text(strings.cancel)
        }
      },
    )
  }
}

@Composable
private fun PackCatalogCard(
  entry: PackCatalogEntry,
  installedVersion: Int?,
  isDownloading: Boolean,
  isPremiumLocked: Boolean,
  onDownloadOrUpdate: () -> Unit,
  onUnlockPremium: (String) -> Unit,
  onUninstall: () -> Unit,
) {
  val strings = LocalStrings.current
  val accent = partyColor(entry.accentColorIndex)
  val lang = AppLanguage.fromCode(entry.languageCode)
  val isInstalled = installedVersion != null
  val hasUpdate = installedVersion != null && installedVersion < entry.version

  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(
      width = if (isInstalled) 2.dp else 1.dp,
      color = if (isInstalled) MintEmerald else accent.copy(alpha = 0.35f),
    ),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Box(
          modifier = Modifier
            .size(54.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(accent.copy(alpha = 0.16f)),
          contentAlignment = Alignment.Center,
        ) {
          Text(text = entry.emoji, fontSize = 28.sp)
        }
        Column(modifier = Modifier.weight(1f)) {
          Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Surface(
              shape = RoundedCornerShape(50),
              color = accent.copy(alpha = 0.16f),
            ) {
              Text(
                text = "${lang.flag} ${lang.nativeName}",
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
              )
            }
            when (val price = entry.priceModel) {
              PackPriceModel.Free -> Surface(
                shape = RoundedCornerShape(50),
                color = MintEmeraldLight,
              ) {
                Text(
                  text = strings.freeBadge,
                  style = MaterialTheme.typography.labelSmall,
                  color = MintEmeraldDark,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                )
              }

              is PackPriceModel.Premium -> Surface(
                shape = RoundedCornerShape(50),
                color = SunnyAmberLight,
              ) {
                Text(
                  text = price.displayPrice,
                  style = MaterialTheme.typography.labelSmall,
                  color = SunnyAmberDark,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                )
              }
            }
          }
          Spacer(Modifier.height(4.dp))
          Text(text = entry.name, style = MaterialTheme.typography.titleMedium)
          Text(
            text = "${strings.wordCountLabel(entry.wordCount)}  \u2022  v${entry.version}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Text(
        text = entry.description,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        when {
          isDownloading -> {
            Button(
              onClick = {},
              enabled = false,
              modifier = Modifier.weight(1f),
              shape = RoundedCornerShape(14.dp),
            ) {
              CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
            }
          }

          isPremiumLocked -> {
            val premium = entry.priceModel as PackPriceModel.Premium
            Button(
              onClick = { onUnlockPremium(premium.productId) },
              modifier = Modifier.weight(1f),
              shape = RoundedCornerShape(14.dp),
              colors = ButtonDefaults.buttonColors(
                containerColor = SunnyAmber,
                contentColor = Color(0xFF2B1B00),
              ),
            ) {
              Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text(strings.unlockPremium(premium.displayPrice))
            }
          }

          hasUpdate -> {
            Button(
              onClick = onDownloadOrUpdate,
              modifier = Modifier.weight(1f),
              shape = RoundedCornerShape(14.dp),
            ) {
              Icon(Icons.Rounded.SystemUpdateAlt, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text(strings.updatePack)
            }
          }

          isInstalled -> {
            Surface(
              modifier = Modifier.weight(1f),
              shape = RoundedCornerShape(14.dp),
              color = MintEmeraldLight,
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
              ) {
                Icon(
                  imageVector = Icons.Rounded.CheckCircle,
                  contentDescription = null,
                  tint = MintEmeraldDark,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                  text = strings.installedBadge,
                  style = MaterialTheme.typography.labelLarge,
                  color = MintEmeraldDark,
                )
              }
            }
            IconButton(onClick = onUninstall) {
              Icon(Icons.Rounded.Delete, contentDescription = strings.uninstall, tint = CoralPunch)
            }
          }

          else -> {
            Button(
              onClick = onDownloadOrUpdate,
              modifier = Modifier.weight(1f),
              shape = RoundedCornerShape(14.dp),
              colors = ButtonDefaults.buttonColors(containerColor = accent),
            ) {
              Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text(strings.downloadPack)
            }
          }
        }
      }
    }
  }
}
