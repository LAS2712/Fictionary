package com.example.fictionary.data

import android.content.Context
import com.example.fictionary.domain.AppLanguage
import com.example.fictionary.domain.DeckSource
import com.example.fictionary.domain.WordDeck
import java.io.File
import kotlinx.serialization.json.Json

object BuiltInDecks {

  private val baseDeckAssetFiles = listOf(
    "base_decks/base_en_everyday.json",
    "base_decks/base_en_curiosities.json",
    "base_decks/base_he_treasures.json",
    "base_decks/base_he_gems.json",
    "base_decks/base_de_curiosities.json",
    "base_decks/base_de_folklore.json",
  )

  private val json = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
  }

  @Volatile
  private var assetReader: ((String) -> String)? = null

  @Volatile
  private var cachedDecks: List<WordDeck>? = null

  fun init(context: Context) {
    val appContext = context.applicationContext
    assetReader = { relPath ->
      appContext.assets.open(relPath).bufferedReader(Charsets.UTF_8).use { it.readText() }
    }
    cachedDecks = null
  }

  val all: List<WordDeck>
    get() {
      cachedDecks?.let { return it }
      synchronized(this) {
        cachedDecks?.let { return it }
        val loaded = baseDeckAssetFiles.map { path ->
          val raw = readAssetText(path)
          json.decodeFromString<WordDeck>(raw).copy(
            isBuiltIn = true,
            source = DeckSource.BUILT_IN,
          )
        }
        cachedDecks = loaded
        return loaded
      }
    }

  val defaultSelectedIds: Set<String>
    get() = defaultSelectedIdsFor(AppLanguage.ENGLISH)

  fun defaultSelectedIdsFor(language: AppLanguage): Set<String> {
    val matching = all.filter { it.languageCode == language.code }.map { it.id }.toSet()
    return matching.ifEmpty { all.map { it.id }.toSet() }
  }

  private fun readAssetText(relPath: String): String {
    assetReader?.let { reader ->
      return reader(relPath)
    }
    // JVM unit-test fallback reading directly from app/src/main/assets/
    val candidates = listOf(
      File("src/main/assets", relPath),
      File("app/src/main/assets", relPath),
    )
    val file = candidates.firstOrNull { it.exists() }
      ?: error("Base deck asset not found: $relPath (checked ${candidates.map { it.absolutePath }})")
    return file.readText(Charsets.UTF_8)
  }
}
