package com.example.fictionary.packs

import com.example.fictionary.data.BuiltInDecks
import com.example.fictionary.data.DeckRepository
import com.example.fictionary.domain.AppLanguage
import com.example.fictionary.domain.DeckSource
import java.io.File
import java.nio.file.Files
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PackStoreTest {

  private fun projectAssetsPacksDir(): File {
    val direct = File("src/main/assets/packs")
    if (direct.exists()) return direct
    return File("app/src/main/assets/packs")
  }

  @Test
  fun everyLanguageHasAtLeast50BaseWordsAnd500CombinedUniqueWords() = runBlocking {
    val tempDir = Files.createTempDirectory("fictionary_1500_audit").toFile()
    val assetsDir = projectAssetsPacksDir()
    try {
      val deckRepo = DeckRepository(tempDir)
      val billing = LocalPreviewBillingProvider(tempDir)
      val store = PackStoreRepository(
        storageDir = tempDir,
        deckRepository = deckRepo,
        billingProvider = billing,
        assetReader = { relPath ->
          val fileName = relPath.removePrefix("packs/")
          File(assetsDir, fileName).readText(Charsets.UTF_8)
        },
      )

      // 1) Verify Base packages: >= 50 words per language
      val baseByLang = BuiltInDecks.all.groupBy { it.languageCode }
      AppLanguage.entries.forEach { lang ->
        val baseWords = baseByLang[lang.code].orEmpty().flatMap { it.words }
        assertTrue(
          "Language ${lang.code} must have at least 50 base words (found ${baseWords.size})",
          baseWords.size >= 50,
        )
      }

      // 2) Load full catalog and install every pack (unlocking premium preview entries)
      store.refreshCatalog()
      val entries = store.catalog.value.packs
      assertEquals("Expected 27 extension packs (9 per language)", 27, entries.size)

      for (entry in entries) {
        if (entry.priceModel is PackPriceModel.Premium) {
          assertTrue(billing.purchase(entry.priceModel.productId).isSuccess)
        }
        val res = store.downloadAndInstallPack(entry)
        assertTrue("Pack ${entry.id} failed to install: ${res.exceptionOrNull()}", res.isSuccess)
      }

      // 3) Verify >= 500 unique words combined per language & 6 distinct fakes per card
      val allDecks = deckRepo.allDecksSnapshot()
      val globalIds = mutableSetOf<String>()

      AppLanguage.entries.forEach { lang ->
        val langWords = allDecks
          .filter { it.languageCode == lang.code }
          .flatMap { it.words }

        assertTrue(
          "Language ${lang.code} must have >= 500 total words (found ${langWords.size})",
          langWords.size >= 500,
        )

        val uniqueNormalizedWords = langWords.map { it.word.trim().lowercase() }.toSet()
        assertEquals(
          "All words in language ${lang.code} must be unique",
          langWords.size,
          uniqueNormalizedWords.size,
        )

        langWords.forEach { card ->
          assertTrue("Duplicate card ID: ${card.id}", globalIds.add(card.id))
          assertTrue("Blank word: ${card.id}", card.word.isNotBlank())
          assertTrue("Blank trueDefinition: ${card.id}", card.trueDefinition.isNotBlank())
          assertTrue("Card ${card.id} needs >= 6 fakeDefinitions", card.fakeDefinitions.size >= 6)
          assertEquals(
            "Fake definitions for ${card.id} must be distinct",
            card.fakeDefinitions.size,
            card.fakeDefinitions.toSet().size,
          )
        }
      }

      assertTrue("Total words across all 3 languages >= 1500", globalIds.size >= 1500)
    } finally {
      tempDir.deleteRecursively()
    }
  }

  @Test
  fun languageSwitchUpdatesActiveDecksAndPersists() {
    val tempDir = Files.createTempDirectory("fictionary_lang_test").toFile()
    try {
      val repo = DeckRepository(tempDir)
      assertEquals(AppLanguage.ENGLISH, repo.appLanguage.value)

      repo.setAppLanguage(AppLanguage.HEBREW)
      assertEquals(AppLanguage.HEBREW, repo.appLanguage.value)
      assertTrue(repo.activeDeckIds.value.all { id -> repo.getDeckById(id)?.languageCode == "he" })

      repo.setAppLanguage(AppLanguage.GERMAN)
      assertEquals(AppLanguage.GERMAN, repo.appLanguage.value)
      assertTrue(repo.activeDeckIds.value.all { id -> repo.getDeckById(id)?.languageCode == "de" })

      val reloaded = DeckRepository(tempDir)
      assertEquals(AppLanguage.GERMAN, reloaded.appLanguage.value)
    } finally {
      tempDir.deleteRecursively()
    }
  }

  @Test
  fun catalogDownloadsUnlocksExportsAndUninstallsPacks() = runBlocking {
    val tempDir = Files.createTempDirectory("fictionary_packstore_test").toFile()
    val assetsDir = projectAssetsPacksDir()
    try {
      val deckRepo = DeckRepository(tempDir)
      val billing = LocalPreviewBillingProvider(tempDir)
      val store = PackStoreRepository(
        storageDir = tempDir,
        deckRepository = deckRepo,
        billingProvider = billing,
        assetReader = { relPath ->
          val fileName = relPath.removePrefix("packs/")
          File(assetsDir, fileName).readText(Charsets.UTF_8)
        },
      )

      store.refreshCatalog()
      val entries = store.catalog.value.packs

      // 1) Free packs (all 27 bundled v1.0 packs) install cleanly
      assertTrue(entries.all { it.priceModel is PackPriceModel.Free })
      val freeEntry = entries.first { it.id == "pack_en_mythology" }
      assertTrue(store.downloadAndInstallPack(freeEntry).isSuccess)
      val installed = deckRepo.getDeckById("pack_en_mythology")
      assertNotNull(installed)
      assertEquals(DeckSource.DOWNLOADED, installed!!.source)
      assertEquals(50, installed.words.size)

      // 2) Premium pack gating blocks before unlock, installs after unlock
      val baseEntry = entries.first { it.id == "pack_en_nautical" }
      val premiumEntry = baseEntry.copy(
        priceModel = PackPriceModel.Premium(
          productId = "fictionary_pack_en_nautical",
          displayPrice = "$1.99",
        ),
      )
      assertTrue(store.downloadAndInstallPack(premiumEntry).isFailure)

      val productId = (premiumEntry.priceModel as PackPriceModel.Premium).productId
      assertFalse(billing.isOwned(productId))
      assertTrue(billing.purchase(productId).isSuccess)
      assertTrue(billing.isOwned(productId))
      assertTrue(store.downloadAndInstallPack(premiumEntry).isSuccess)
      assertEquals(50, deckRepo.getDeckById("pack_en_nautical")?.words?.size)

      // 3) Export custom deck as .fictpack.json and re-import
      val customDeck = deckRepo.createCustomDeck("Family Jokes", "Private pack", "\uD83D\uDE02", 2, "he")
      deckRepo.upsertWordInCustomDeck(
        deckId = customDeck.id,
        wordId = null,
        word = "\u05D1\u05D3\u05D9\u05E7\u05D4",
        partOfSpeech = "\u05E9\u05DD \u05E2\u05E6\u05DD",
        pronunciation = "",
        trueDefinition = "\u05D4\u05D2\u05D3\u05E8\u05D4 \u05D0\u05DE\u05D9\u05EA\u05D9\u05EA",
        fakeDefinitions = listOf("\u05D1\u05DC\u05D5\u05E3 1", "\u05D1\u05DC\u05D5\u05E3 2"),
      )
      val exportedJson = store.serializeDeckAsPackJson(deckRepo.getDeckById(customDeck.id)!!)
      assertTrue(exportedJson.contains("Family Jokes"))

      val freshDir = Files.createTempDirectory("fictionary_import_test").toFile()
      try {
        val freshDeckRepo = DeckRepository(freshDir)
        val freshStore = PackStoreRepository(freshDir, freshDeckRepo, LocalPreviewBillingProvider(freshDir))
        val importRes = freshStore.importPackFromJsonString(exportedJson)
        assertTrue(importRes.isSuccess)
        assertEquals("he", importRes.getOrThrow().languageCode)
        assertEquals(1, freshDeckRepo.getDeckById(customDeck.id)?.words?.size)
      } finally {
        freshDir.deleteRecursively()
      }

      // 4) Uninstall cleans up
      store.uninstallPack("pack_en_mythology")
      assertNull(deckRepo.getDeckById("pack_en_mythology"))
    } finally {
      tempDir.deleteRecursively()
    }
  }
}
