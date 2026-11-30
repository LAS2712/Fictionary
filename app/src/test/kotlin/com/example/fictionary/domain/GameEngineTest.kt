package com.example.fictionary.domain

import com.example.fictionary.data.BuiltInDecks
import com.example.fictionary.data.DeckRepository
import java.nio.file.Files
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GameEngineTest {

  private fun samplePlayers(count: Int = 4): List<Player> =
    (1..count).map { i ->
      Player(
        id = "p$i",
        name = "Player $i",
        avatarColorIndex = i - 1,
        avatarEmoji = "\uD83E\uDD8A",
      )
    }

  @Test
  fun builtInDecksHaveOver100ValidRichWords() {
    val allDecks = BuiltInDecks.all
    val allWords = allDecks.flatMap { it.words }
    assertTrue("Expected at least 100 built-in words, found ${allWords.size}", allWords.size >= 100)

    val uniqueWordIds = allWords.map { it.id }.toSet()
    assertEquals("All built-in word IDs must be unique", allWords.size, uniqueWordIds.size)

    allWords.forEach { card ->
      assertTrue("Word blank for ${card.id}", card.word.isNotBlank())
      assertTrue("True definition blank for ${card.word}", card.trueDefinition.isNotBlank())
      assertTrue(
        "Word ${card.word} should have at least 6 fake definitions for 8-player games",
        card.fakeDefinitions.size >= 6,
      )
      assertEquals(
        "Fake definitions for ${card.word} should be distinct",
        card.fakeDefinitions.size,
        card.fakeDefinitions.toSet().size,
      )
    }
  }

  @Test
  fun scoringWhenGuesserPicksTruth() {
    val players = samplePlayers(4)
    val cards = BuiltInDecks.all.first().words
    var state = GameEngine.startMatch(
      players = players,
      deckCards = cards,
      config = GameConfig(WinCondition.FixedRounds(1)),
      mode = GameMode.SINGLE_PHONE,
      random = Random(7),
    )

    state = GameEngine.advanceFromWordIntro(state)
    repeat(3) {
      state = GameEngine.advanceSinglePhonePeek(state)
    }
    assertEquals(RoundPhase.GUESSING, state.phase)

    val realExplainer = state.assignments.first { it.isRealDefinition }
    val otherBluffers = state.assignments.filterNot { it.isRealDefinition }

    state = GameEngine.submitGuess(state, realExplainer.playerId)
    assertEquals(RoundPhase.REVEAL, state.phase)
    assertTrue(state.outcome!!.guesserCorrect)

    val scores = state.players.associate { it.id to it.score }
    assertEquals(2, scores[state.guesserId])
    assertEquals(-1, scores[realExplainer.playerId])
    otherBluffers.forEach { bluffer ->
      assertEquals(0, scores[bluffer.playerId])
    }
  }

  @Test
  fun scoringWhenGuesserPicksBluff() {
    val players = samplePlayers(4)
    val cards = BuiltInDecks.all.first().words
    var state = GameEngine.startMatch(
      players = players,
      deckCards = cards,
      config = GameConfig(WinCondition.FixedRounds(1)),
      mode = GameMode.MULTI_PHONE,
      random = Random(12),
    )

    state = GameEngine.advanceFromWordIntro(state)
    assertEquals(RoundPhase.ANNOUNCING, state.phase)

    val realExplainer = state.assignments.first { it.isRealDefinition }
    val chosenBluffer = state.assignments.first { !it.isRealDefinition }

    state = GameEngine.submitGuess(state, chosenBluffer.playerId)
    assertEquals(RoundPhase.REVEAL, state.phase)
    assertFalse(state.outcome!!.guesserCorrect)

    val scores = state.players.associate { it.id to it.score }
    assertEquals(-1, scores[state.guesserId])
    assertEquals(2, scores[chosenBluffer.playerId])
    assertEquals(0, scores[realExplainer.playerId])
  }

  @Test
  fun fixedRoundsFinishesAfterExactRotations() {
    val players = samplePlayers(3)
    val cards = BuiltInDecks.all.first().words
    var state = GameEngine.startMatch(
      players = players,
      deckCards = cards,
      config = GameConfig(WinCondition.FixedRounds(rotations = 2)),
      mode = GameMode.MULTI_PHONE,
      random = Random(99),
    )

    // 2 rotations * 3 players = 6 rounds total
    for (round in 1..6) {
      assertEquals(round, state.roundNumber)
      assertEquals("p${((round - 1) % 3) + 1}", state.guesserId)
      state = GameEngine.advanceFromWordIntro(state)
      val pick = state.assignments.first().playerId
      state = GameEngine.submitGuess(state, pick)
      state = GameEngine.nextRoundOrFinish(state, Random(round))
    }

    assertEquals(RoundPhase.GAME_OVER, state.phase)
  }

  @Test
  fun targetScoreEndsMatchWhenUniqueLeaderReachesGoal() {
    val players = samplePlayers(3)
    val cards = BuiltInDecks.all.first().words
    var state = GameEngine.startMatch(
      players = players,
      deckCards = cards,
      config = GameConfig(WinCondition.TargetScore(points = 2)),
      mode = GameMode.MULTI_PHONE,
      random = Random(5),
    )

    state = GameEngine.advanceFromWordIntro(state)
    val realExplainer = state.assignments.first { it.isRealDefinition }
    state = GameEngine.submitGuess(state, realExplainer.playerId)

    // Guesser now has +2, matching targetScore = 2 with a unique lead
    assertTrue(state.isMatchOverAfterReveal)
    state = GameEngine.nextRoundOrFinish(state)
    assertEquals(RoundPhase.GAME_OVER, state.phase)
    assertEquals("p1", state.rankedPlayers.first().id)
  }

  @Test
  fun sanitizeForPlayerProtectsSecretTruthBeforeReveal() {
    val players = samplePlayers(4)
    val cards = BuiltInDecks.all.first().words
    val state = GameEngine.advanceFromWordIntro(
      GameEngine.startMatch(
        players = players,
        deckCards = cards,
        config = GameConfig(),
        mode = GameMode.MULTI_PHONE,
        random = Random(3),
      ),
    )

    // Guesser sees all definitions, but NEVER sees isRealDefinition = true
    val guesserView = GameEngine.sanitizeForPlayer(state, state.guesserId)
    assertTrue(guesserView.assignments.none { it.isRealDefinition })
    assertTrue(guesserView.assignments.all { it.definition.isNotBlank() })
    assertEquals("", guesserView.currentCard.trueDefinition)

    // An explainer sees ONLY their own definition and truth flag
    val realExplainer = state.assignments.first { it.isRealDefinition }
    val explainerView = GameEngine.sanitizeForPlayer(state, realExplainer.playerId)
    val ownCard = explainerView.assignments.first { it.playerId == realExplainer.playerId }
    assertTrue(ownCard.isRealDefinition)
    assertEquals(realExplainer.definition, ownCard.definition)

    explainerView.assignments
      .filterNot { it.playerId == realExplainer.playerId }
      .forEach { other ->
        assertEquals("", other.definition)
        assertFalse(other.isRealDefinition)
      }
  }

  @Test
  fun customDeckRepositoryPersistsDecksAndWords() {
    val tempDir = Files.createTempDirectory("fictionary_test").toFile()
    try {
      val repo1 = DeckRepository(tempDir)
      val deck = repo1.createCustomDeck("Party Inside Jokes", "Fun deck", "\uD83C\uDF89", 1)
      repo1.upsertWordInCustomDeck(
        deckId = deck.id,
        wordId = null,
        word = "Flibber",
        partOfSpeech = "noun",
        pronunciation = "/ˈflɪb.ər/",
        trueDefinition = "A test word definition.",
        fakeDefinitions = listOf("Fake A", "Fake B", "Fake C"),
      )

      // Reload from disk in a fresh repository instance
      val repo2 = DeckRepository(tempDir)
      val reloaded = repo2.getDeckById(deck.id)
      assertNotNull(reloaded)
      assertEquals("Party Inside Jokes", reloaded!!.name)
      assertEquals(1, reloaded.words.size)
      assertEquals("Flibber", reloaded.words.first().word)
      assertEquals(3, reloaded.words.first().fakeDefinitions.size)
    } finally {
      tempDir.deleteRecursively()
    }
  }

  @Test
  fun consecutiveMatchesRandomizeStartingWordAndAvoidRepeats() {
    val tempDir = Files.createTempDirectory("fictionary_history_test").toFile()
    try {
      val repo = DeckRepository(tempDir)
      val players = samplePlayers(4)
      val cards = BuiltInDecks.all.first().words
      val poolIds = cards.map { it.id }.toSet()

      val openingWords = mutableListOf<String>()
      repeat(10) {
        val state = GameEngine.startMatch(
          players = players,
          deckCards = cards,
          config = GameConfig(WinCondition.FixedRounds(1)),
          mode = GameMode.SINGLE_PHONE,
          recentlyUsedWordIds = repo.getPlayedWordIds(),
          lastWordId = repo.getLastPlayedWordId(),
        )
        repo.recordWordPlayed(state.currentCard.id, poolIds)
        openingWords.add(state.currentCard.id)
      }

      assertEquals(
        "All 10 consecutive matches should open with distinct words",
        10,
        openingWords.toSet().size,
      )

      // History should persist across app restarts (fresh repository instance)
      val reloadedRepo = DeckRepository(tempDir)
      assertEquals(10, reloadedRepo.getPlayedWordIds().size)
      assertEquals(openingWords.last(), reloadedRepo.getLastPlayedWordId())
    } finally {
      tempDir.deleteRecursively()
    }
  }
}
