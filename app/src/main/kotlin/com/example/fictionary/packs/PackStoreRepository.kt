package com.example.fictionary.packs

import android.content.Context
import com.example.fictionary.data.DeckRepository
import com.example.fictionary.domain.DeckSource
import com.example.fictionary.domain.WordDeck
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

class PackStoreRepository(
  private val storageDir: File,
  private val deckRepository: DeckRepository,
  val billingProvider: PackBillingProvider,
  private val assetReader: ((String) -> String)? = null,
) {

  constructor(
    context: Context,
    deckRepository: DeckRepository,
    billingProvider: PackBillingProvider,
  ) : this(
    storageDir = context.filesDir,
    deckRepository = deckRepository,
    billingProvider = billingProvider,
    assetReader = { path -> context.assets.open(path).bufferedReader(Charsets.UTF_8).use { it.readText() } },
  )

  private val json = Json {
    ignoreUnknownKeys = true
    prettyPrint = true
    encodeDefaults = true
    classDiscriminator = "type"
  }

  private val catalogConfigFile = File(storageDir, "fictionary_catalog_url.txt")

  private val _catalogUrl = MutableStateFlow(loadCatalogUrl())
  val catalogUrl: StateFlow<String> = _catalogUrl.asStateFlow()

  private val _catalog = MutableStateFlow(PackCatalog())
  val catalog: StateFlow<PackCatalog> = _catalog.asStateFlow()

  private val _isLoadingCatalog = MutableStateFlow(false)
  val isLoadingCatalog: StateFlow<Boolean> = _isLoadingCatalog.asStateFlow()

  private val _catalogStatusNote = MutableStateFlow<String?>(null)
  val catalogStatusNote: StateFlow<String?> = _catalogStatusNote.asStateFlow()

  private val _downloadingPackIds = MutableStateFlow<Set<String>>(emptySet())
  val downloadingPackIds: StateFlow<Set<String>> = _downloadingPackIds.asStateFlow()

  fun setCatalogUrl(url: String) {
    val clean = url.trim()
    _catalogUrl.value = clean
    runCatching {
      storageDir.mkdirs()
      catalogConfigFile.writeText(clean)
    }
  }

  suspend fun refreshCatalog() {
    _isLoadingCatalog.value = true
    _catalogStatusNote.value = null
    try {
      val remoteUrl = _catalogUrl.value
      val remoteCatalog = if (remoteUrl.startsWith("http://") || remoteUrl.startsWith("https://")) {
        withContext(Dispatchers.IO) {
          runCatching {
            val raw = fetchUrlText(remoteUrl)
            json.decodeFromString<PackCatalog>(raw)
          }.getOrNull()
        }
      } else {
        null
      }

      if (remoteCatalog != null) {
        _catalog.value = remoteCatalog
        _catalogStatusNote.value = "Synced from remote catalog"
      } else {
        val bundled = loadBundledCatalog()
        _catalog.value = bundled
        _catalogStatusNote.value = if (remoteUrl.isNotBlank()) {
          "Could not reach remote catalog \u2014 showing built-in pack catalog"
        } else {
          "Showing starter pack catalog (connect a GitHub / HTTPS catalog URL anytime)"
        }
      }
    } finally {
      _isLoadingCatalog.value = false
    }
  }

  suspend fun downloadAndInstallPack(entry: PackCatalogEntry): Result<WordDeck> {
    if (entry.priceModel is PackPriceModel.Premium && !billingProvider.isOwned(entry.priceModel.productId)) {
      return Result.failure(IllegalStateException("Unlock this pack first to download it."))
    }
    _downloadingPackIds.value = _downloadingPackIds.value + entry.id
    return try {
      val raw = withContext(Dispatchers.IO) {
        if (entry.downloadUrl.startsWith("asset://")) {
          val assetPath = entry.downloadUrl.removePrefix("asset://")
          assetReader?.invoke(assetPath)
            ?: throw IllegalStateException("Bundled asset reader unavailable.")
        } else {
          fetchUrlText(entry.downloadUrl)
        }
      }
      installFromJson(raw, overrideVersion = entry.version, overridePackId = entry.id)
    } catch (e: Exception) {
      Result.failure(e)
    } finally {
      _downloadingPackIds.value = _downloadingPackIds.value - entry.id
    }
  }

  suspend fun importPackFromUrl(url: String): Result<WordDeck> {
    val clean = url.trim()
    if (!clean.startsWith("http://") && !clean.startsWith("https://")) {
      return Result.failure(IllegalArgumentException("Enter a valid https:// link to a .json pack file."))
    }
    return withContext(Dispatchers.IO) {
      runCatching {
        val raw = fetchUrlText(clean)
        installFromJson(raw).getOrThrow()
      }
    }
  }

  fun importPackFromJsonString(rawJson: String): Result<WordDeck> = installFromJson(rawJson)

  fun uninstallPack(packId: String) {
    deckRepository.uninstallDownloadedPack(packId)
  }

  fun serializeDeckAsPackJson(deck: WordDeck): String {
    val payload = ExtensionPackPayload(
      schemaVersion = 1,
      packId = deck.id,
      version = deck.packVersion,
      deck = deck.copy(isBuiltIn = false, source = DeckSource.DOWNLOADED),
    )
    return json.encodeToString(payload)
  }

  private fun installFromJson(
    rawJson: String,
    overrideVersion: Int? = null,
    overridePackId: String? = null,
  ): Result<WordDeck> {
    return runCatching {
      val payload = runCatching {
        json.decodeFromString<ExtensionPackPayload>(rawJson)
      }.getOrElse {
        // Also gracefully accept a raw WordDeck JSON directly!
        val directDeck = json.decodeFromString<WordDeck>(rawJson)
        ExtensionPackPayload(packId = directDeck.id, version = directDeck.packVersion, deck = directDeck)
      }

      val cleanWords = payload.deck.words.filter {
        it.word.isNotBlank() && it.trueDefinition.isNotBlank() && it.fakeDefinitions.any { f -> f.isNotBlank() }
      }
      require(cleanWords.isNotEmpty()) { "Pack contains no valid word cards." }

      val finalId = (overridePackId ?: payload.packId).ifBlank { payload.deck.id }
      val normalizedDeck = payload.deck.copy(
        id = finalId,
        isBuiltIn = false,
        source = DeckSource.DOWNLOADED,
        packVersion = overrideVersion ?: payload.version,
        words = cleanWords.map { it.copy(deckId = finalId) },
      )
      deckRepository.installDownloadedPack(normalizedDeck)
      normalizedDeck
    }
  }

  private fun loadBundledCatalog(): PackCatalog {
    return runCatching {
      val raw = assetReader?.invoke("packs/catalog.json") ?: return PackCatalog()
      json.decodeFromString<PackCatalog>(raw)
    }.getOrDefault(PackCatalog())
  }

  private fun loadCatalogUrl(): String = runCatching {
    if (!catalogConfigFile.exists()) "" else catalogConfigFile.readText().trim()
  }.getOrDefault("")

  private fun fetchUrlText(urlStr: String): String {
    val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
      connectTimeout = 8000
      readTimeout = 10000
      requestMethod = "GET"
      setRequestProperty("Accept", "application/json")
    }
    try {
      val code = conn.responseCode
      if (code !in 200..299) {
        throw IllegalStateException("HTTP $code while fetching $urlStr")
      }
      return conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
    } finally {
      conn.disconnect()
    }
  }
}
