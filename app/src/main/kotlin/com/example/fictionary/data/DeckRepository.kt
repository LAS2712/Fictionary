package com.example.fictionary.data

import android.content.Context
import com.example.fictionary.domain.AppLanguage
import com.example.fictionary.domain.DeckSource
import com.example.fictionary.domain.WordCard
import com.example.fictionary.domain.WordDeck
import java.io.File
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.serialization.json.Json

class DeckRepository(private val storageDir: File) {

  constructor(context: Context) : this(context.filesDir)

  private val json = Json {
    ignoreUnknownKeys = true
    prettyPrint = true
    encodeDefaults = true
  }

  private val customDecksFile = File(storageDir, "fictionary_custom_decks.json")
  private val activeDecksFile = File(storageDir, "fictionary_active_decks.json")
  private val playedWordsFile = File(storageDir, "fictionary_played_words.json")
  private val languageFile = File(storageDir, "fictionary_language.json")
  private val downloadedPacksDir = File(storageDir, "downloaded_packs")

  private val _appLanguage = MutableStateFlow(loadLanguage())
  val appLanguage: StateFlow<AppLanguage> = _appLanguage.asStateFlow()

  private val _customDecks = MutableStateFlow<List<WordDeck>>(loadCustomDecks())
  val customDecks: StateFlow<List<WordDeck>> = _customDecks.asStateFlow()

  private val _downloadedDecks = MutableStateFlow<List<WordDeck>>(loadDownloadedDecks())
  val downloadedDecks: StateFlow<List<WordDeck>> = _downloadedDecks.asStateFlow()

  private val _activeDeckIds = MutableStateFlow<Set<String>>(loadActiveDeckIds(_appLanguage.value))
  val activeDeckIds: StateFlow<Set<String>> = _activeDeckIds.asStateFlow()

  private var playedWordHistory: MutableList<String> = loadPlayedWordHistory().toMutableList()

  val builtInDecks: List<WordDeck> = BuiltInDecks.all

  val allDecksFlow = combine(_customDecks, _downloadedDecks) { custom, downloaded ->
    builtInDecks + downloaded + custom
  }

  fun allDecksSnapshot(): List<WordDeck> = builtInDecks + _downloadedDecks.value + _customDecks.value

  fun getDeckById(deckId: String): WordDeck? = allDecksSnapshot().firstOrNull { it.id == deckId }

  fun getInstalledPackVersion(packId: String): Int? =
    _downloadedDecks.value.firstOrNull { it.id == packId }?.packVersion

  fun setAppLanguage(language: AppLanguage) {
    if (_appLanguage.value == language) return
    _appLanguage.value = language
    saveLanguage(language)

    // Switch active decks to the decks matching the newly chosen language
    val matchingIds = allDecksSnapshot()
      .filter { it.languageCode == language.code && it.words.isNotEmpty() }
      .map { it.id }
      .toSet()
    val nextActive = matchingIds.ifEmpty { BuiltInDecks.defaultSelectedIdsFor(language) }
    _activeDeckIds.value = nextActive
    saveActiveDeckIds(nextActive)
  }

  fun getWordsForDecks(deckIds: Collection<String>): List<WordCard> {
    val selected = deckIds.toSet()
    val decks = allDecksSnapshot().filter { it.id in selected }
    val cards = decks.flatMap { it.words }
    return cards.ifEmpty {
      allDecksSnapshot()
        .filter { it.languageCode == _appLanguage.value.code }
        .flatMap { it.words }
        .ifEmpty { builtInDecks.flatMap { it.words } }
    }
  }

  fun toggleDeckActive(deckId: String) {
    _activeDeckIds.update { current ->
      val next = if (deckId in current) {
        if (current.size <= 1) current else current - deckId
      } else {
        current + deckId
      }
      saveActiveDeckIds(next)
      next
    }
  }

  fun setActiveDeckIds(ids: Set<String>) {
    val validIds = allDecksSnapshot().map { it.id }.toSet()
    val filtered = ids.intersect(validIds).ifEmpty { BuiltInDecks.defaultSelectedIdsFor(_appLanguage.value) }
    _activeDeckIds.value = filtered
    saveActiveDeckIds(filtered)
  }

  fun installDownloadedPack(deck: WordDeck) {
    val normalized = deck.copy(isBuiltIn = false, source = DeckSource.DOWNLOADED)
    saveDownloadedPackFile(normalized)
    _downloadedDecks.update { current ->
      val withoutOld = current.filterNot { it.id == normalized.id }
      withoutOld + normalized
    }
    if (normalized.languageCode == _appLanguage.value.code) {
      _activeDeckIds.update { current ->
        val next = current + normalized.id
        saveActiveDeckIds(next)
        next
      }
    }
  }

  fun uninstallDownloadedPack(packId: String) {
    val packFile = File(downloadedPacksDir, "$packId.json")
    runCatching { if (packFile.exists()) packFile.delete() }
    _downloadedDecks.update { current -> current.filterNot { it.id == packId } }
    _activeDeckIds.update { current ->
      val next = (current - packId).ifEmpty { BuiltInDecks.defaultSelectedIdsFor(_appLanguage.value) }
      saveActiveDeckIds(next)
      next
    }
  }

  fun createCustomDeck(
    name: String,
    description: String,
    emoji: String,
    accentColorIndex: Int,
    languageCode: String = _appLanguage.value.code,
  ): WordDeck {
    val trimmedName = name.trim().ifEmpty { "My Custom Deck" }
    val newDeck = WordDeck(
      id = "custom_${UUID.randomUUID().toString().take(8)}",
      name = trimmedName,
      description = description.trim().ifEmpty { "Custom party deck" },
      emoji = emoji.ifBlank { "\u2728" },
      accentColorIndex = accentColorIndex,
      isBuiltIn = false,
      words = emptyList(),
      languageCode = languageCode,
      source = DeckSource.CUSTOM,
    )
    _customDecks.update { current ->
      val updated = current + newDeck
      saveCustomDecks(updated)
      updated
    }
    _activeDeckIds.update { current ->
      val updated = current + newDeck.id
      saveActiveDeckIds(updated)
      updated
    }
    return newDeck
  }

  fun updateCustomDeckMeta(
    deckId: String,
    name: String,
    description: String,
    emoji: String,
    accentColorIndex: Int,
  ) {
    _customDecks.update { current ->
      val updated = current.map { deck ->
        if (deck.id == deckId && deck.source == DeckSource.CUSTOM) {
          deck.copy(
            name = name.trim().ifEmpty { deck.name },
            description = description.trim(),
            emoji = emoji.ifBlank { deck.emoji },
            accentColorIndex = accentColorIndex,
          )
        } else {
          deck
        }
      }
      saveCustomDecks(updated)
      updated
    }
  }

  fun deleteCustomDeck(deckId: String) {
    _customDecks.update { current ->
      val updated = current.filterNot { it.id == deckId }
      saveCustomDecks(updated)
      updated
    }
    _activeDeckIds.update { current ->
      val next = (current - deckId).ifEmpty { BuiltInDecks.defaultSelectedIdsFor(_appLanguage.value) }
      saveActiveDeckIds(next)
      next
    }
  }

  fun upsertWordInCustomDeck(
    deckId: String,
    wordId: String?,
    word: String,
    partOfSpeech: String,
    pronunciation: String,
    trueDefinition: String,
    fakeDefinitions: List<String>,
  ) {
    val cleanWord = word.trim()
    val cleanTrue = trueDefinition.trim()
    val cleanFakes = fakeDefinitions.map { it.trim() }.filter { it.isNotEmpty() }
    if (cleanWord.isEmpty() || cleanTrue.isEmpty() || cleanFakes.isEmpty()) return

    val card = WordCard(
      id = wordId ?: "cw_${UUID.randomUUID().toString().take(8)}",
      word = cleanWord,
      partOfSpeech = partOfSpeech.trim().ifEmpty { "noun" },
      pronunciation = pronunciation.trim(),
      trueDefinition = cleanTrue,
      fakeDefinitions = cleanFakes,
      deckId = deckId,
    )

    _customDecks.update { current ->
      val updated = current.map { deck ->
        if (deck.id == deckId && deck.source == DeckSource.CUSTOM) {
          val exists = deck.words.any { it.id == card.id }
          val nextWords = if (exists) {
            deck.words.map { if (it.id == card.id) card else it }
          } else {
            deck.words + card
          }
          deck.copy(words = nextWords)
        } else {
          deck
        }
      }
      saveCustomDecks(updated)
      updated
    }
  }

  fun deleteWordFromCustomDeck(deckId: String, wordId: String) {
    _customDecks.update { current ->
      val updated = current.map { deck ->
        if (deck.id == deckId && deck.source == DeckSource.CUSTOM) {
          deck.copy(words = deck.words.filterNot { it.id == wordId })
        } else {
          deck
        }
      }
      saveCustomDecks(updated)
      updated
    }
  }

  @Synchronized
  fun getPlayedWordIds(): Set<String> = playedWordHistory.toSet()

  @Synchronized
  fun getLastPlayedWordId(): String? = playedWordHistory.lastOrNull()

  @Synchronized
  fun recordWordPlayed(wordId: String, availablePoolIds: Set<String> = emptySet()) {
    if (availablePoolIds.isNotEmpty() && availablePoolIds.all { it in playedWordHistory }) {
      playedWordHistory.clear()
    }
    playedWordHistory.remove(wordId)
    playedWordHistory.add(wordId)
    savePlayedWordHistory(playedWordHistory)
  }

  private fun loadLanguage(): AppLanguage = runCatching {
    if (!languageFile.exists()) return AppLanguage.ENGLISH
    AppLanguage.fromCode(languageFile.readText().trim())
  }.getOrDefault(AppLanguage.ENGLISH)

  private fun saveLanguage(language: AppLanguage) {
    runCatching {
      storageDir.mkdirs()
      languageFile.writeText(language.code)
    }
  }

  private fun loadCustomDecks(): List<WordDeck> = runCatching {
    if (!customDecksFile.exists()) return emptyList()
    json.decodeFromString<List<WordDeck>>(customDecksFile.readText())
      .map { it.copy(source = DeckSource.CUSTOM, isBuiltIn = false) }
  }.getOrDefault(emptyList())

  private fun saveCustomDecks(decks: List<WordDeck>) {
    runCatching {
      storageDir.mkdirs()
      val tmp = File(storageDir, "${customDecksFile.name}.tmp")
      tmp.writeText(json.encodeToString(decks))
      if (customDecksFile.exists()) customDecksFile.delete()
      tmp.renameTo(customDecksFile)
    }
  }

  private fun loadDownloadedDecks(): List<WordDeck> = runCatching {
    if (!downloadedPacksDir.exists()) return emptyList()
    downloadedPacksDir.listFiles { file -> file.extension.equals("json", ignoreCase = true) }
      ?.mapNotNull { file ->
        runCatching {
          json.decodeFromString<WordDeck>(file.readText())
            .copy(isBuiltIn = false, source = DeckSource.DOWNLOADED)
        }.getOrNull()
      }
      ?.sortedBy { it.name }
      .orEmpty()
  }.getOrDefault(emptyList())

  private fun saveDownloadedPackFile(deck: WordDeck) {
    runCatching {
      downloadedPacksDir.mkdirs()
      val target = File(downloadedPacksDir, "${deck.id}.json")
      val tmp = File(downloadedPacksDir, "${deck.id}.json.tmp")
      tmp.writeText(json.encodeToString(deck))
      if (target.exists()) target.delete()
      tmp.renameTo(target)
    }
  }

  private fun loadActiveDeckIds(lang: AppLanguage): Set<String> {
    val loaded = runCatching {
      if (!activeDecksFile.exists()) return BuiltInDecks.defaultSelectedIdsFor(lang)
      json.decodeFromString<List<String>>(activeDecksFile.readText()).toSet()
    }.getOrDefault(BuiltInDecks.defaultSelectedIdsFor(lang))
    return loaded.ifEmpty { BuiltInDecks.defaultSelectedIdsFor(lang) }
  }

  private fun saveActiveDeckIds(ids: Set<String>) {
    runCatching {
      storageDir.mkdirs()
      val tmp = File(storageDir, "${activeDecksFile.name}.tmp")
      tmp.writeText(json.encodeToString(ids.toList()))
      if (activeDecksFile.exists()) activeDecksFile.delete()
      tmp.renameTo(activeDecksFile)
    }
  }

  private fun loadPlayedWordHistory(): List<String> = runCatching {
    if (!playedWordsFile.exists()) return emptyList()
    json.decodeFromString<List<String>>(playedWordsFile.readText())
  }.getOrDefault(emptyList())

  private fun savePlayedWordHistory(ids: List<String>) {
    runCatching {
      storageDir.mkdirs()
      val tmp = File(storageDir, "${playedWordsFile.name}.tmp")
      tmp.writeText(json.encodeToString(ids))
      if (playedWordsFile.exists()) playedWordsFile.delete()
      tmp.renameTo(playedWordsFile)
    }
  }
}
