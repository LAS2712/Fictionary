package com.example.fictionary.network

import com.example.fictionary.data.BuiltInDecks
import com.example.fictionary.domain.GameConfig
import com.example.fictionary.domain.RoundPhase
import com.example.fictionary.domain.WinCondition
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LanMultiplayerTest {

  @Test
  fun hostAndTwoClientsPlaySynchronizedRoundOverLocalTcp() = runBlocking {
    val host = LanHostServer(context = null)
    val client1 = LanClientManager(context = null)
    val client2 = LanClientManager(context = null)

    try {
      val startResult = host.start(
        hostName = "Alice",
        hostEmoji = "\uD83E\uDD8A",
        hostColorIndex = 0,
        initialConfig = GameConfig(WinCondition.FixedRounds(1)),
        deckSummary = "Test Deck",
        preferredPort = 0,
      )
      assertTrue(startResult.isSuccess)
      val port = host.actualPort
      assertTrue(port > 0)

      client1.connect("127.0.0.1", port, "Bob", "\uD83D\uDC19", 1)
      client2.connect("127.0.0.1", port, "Carol", "\uD83E\uDD89", 2)

      // Wait up to 3 seconds for both clients to join
      val joined = waitUntil(3000) {
        (host.hostSnapshot.value?.lobbyPlayers?.size ?: 0) == 3 &&
          client1.connectionState.value is ClientConnectionState.Connected &&
          client2.connectionState.value is ClientConnectionState.Connected
      }
      assertTrue("Both clients should connect to host lobby", joined)

      // Start the match on Host
      val startErr = host.startGame(BuiltInDecks.all.first().words)
      assertNull(startErr)

      val inIntro = waitUntil(3000) {
        client1.roomSnapshot.value?.gameState?.phase == RoundPhase.WORD_INTRO &&
          client2.roomSnapshot.value?.gameState?.phase == RoundPhase.WORD_INTRO
      }
      assertTrue("All clients should receive WORD_INTRO", inIntro)

      // Deal cards
      host.advanceFromWordIntro()
      val inAnnouncing = waitUntil(3000) {
        client1.roomSnapshot.value?.gameState?.phase == RoundPhase.ANNOUNCING &&
          client2.roomSnapshot.value?.gameState?.phase == RoundPhase.ANNOUNCING
      }
      assertTrue("All clients should transition to ANNOUNCING", inAnnouncing)

      // Host is Player 0 (Guesser), so Host must NOT see which definition is real
      val hostGameState = host.hostSnapshot.value!!.gameState!!
      assertEquals(host.localPlayerId, hostGameState.guesserId)
      assertTrue(hostGameState.assignments.none { it.isRealDefinition })

      // Clients mark themselves announced
      client1.sendMarkReady()
      client2.sendMarkReady()
      val allReady = waitUntil(3000) {
        host.hostSnapshot.value?.gameState?.assignments?.all { it.hasViewed } == true
      }
      assertTrue("Both explainers should be marked announced", allReady)

      // Host (Guesser) submits a guess
      val chosenId = hostGameState.assignments.first().playerId
      host.submitGuess(host.localPlayerId, chosenId)

      val revealed = waitUntil(3000) {
        client1.roomSnapshot.value?.gameState?.phase == RoundPhase.REVEAL &&
          client2.roomSnapshot.value?.gameState?.phase == RoundPhase.REVEAL
      }
      assertTrue("All clients should see REVEAL outcome", revealed)
      assertNotNull(client1.roomSnapshot.value?.gameState?.outcome)
      assertNotNull(client2.roomSnapshot.value?.gameState?.outcome)
    } finally {
      client1.destroy()
      client2.destroy()
      host.destroy()
    }
  }

  private suspend fun waitUntil(timeoutMs: Long, condition: () -> Boolean): Boolean {
    val start = System.currentTimeMillis()
    while (System.currentTimeMillis() - start < timeoutMs) {
      if (condition()) return true
      delay(40)
    }
    return condition()
  }
}
