package com.example.fictionary.network

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import com.example.fictionary.domain.GameConfig
import com.example.fictionary.domain.GameEngine
import com.example.fictionary.domain.GameMode
import com.example.fictionary.domain.GameState
import com.example.fictionary.domain.Player
import com.example.fictionary.domain.WordCard
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.ServerSocket
import java.net.Socket
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class LanHostServer(
  private val context: Context? = null,
) {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  private var serverSocket: ServerSocket? = null
  private var acceptJob: Job? = null
  private var nsdManager: NsdManager? = null
  private var nsdListener: NsdManager.RegistrationListener? = null

  private val clientHandlers = ConcurrentHashMap<String, ClientConnection>()
  private val stateLock = Any()

  private var roomCode: String = LocalIpUtils.generateRoomCode()
  private var hostAddress: String = "127.0.0.1"
  private var hostPort: Int = 0
  private var hostPlayerId: String = ""
  private var lobbyPlayers: List<Player> = emptyList()
  private var config: GameConfig = GameConfig()
  private var selectedDeckSummary: String = "All Built-in Decks"
  private var fullGameState: GameState? = null

  private val _hostSnapshot = MutableStateFlow<RoomSnapshot?>(null)
  val hostSnapshot: StateFlow<RoomSnapshot?> = _hostSnapshot.asStateFlow()

  private val _isRunning = MutableStateFlow(false)
  val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

  private val _nsdActive = MutableStateFlow(false)
  val nsdActive: StateFlow<Boolean> = _nsdActive.asStateFlow()

  private val _statusMessage = MutableStateFlow<String?>(null)
  val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

  val actualPort: Int
    get() = hostPort

  val localPlayerId: String
    get() = hostPlayerId

  fun start(
    hostName: String,
    hostEmoji: String,
    hostColorIndex: Int,
    initialConfig: GameConfig,
    deckSummary: String,
    preferredPort: Int = FICTIONARY_DEFAULT_PORT,
  ): Result<RoomSnapshot> {
    stop()
    return runCatching {
      val socket = runCatching { ServerSocket(preferredPort) }
        .getOrElse { ServerSocket(0) }
      serverSocket = socket
      hostPort = socket.localPort
      hostAddress = LocalIpUtils.findLocalIpv4Address()
      roomCode = LocalIpUtils.generateRoomCode()
      hostPlayerId = "host_${UUID.randomUUID().toString().take(8)}"

      val hostPlayer = Player(
        id = hostPlayerId,
        name = hostName.trim().ifEmpty { "Host" },
        avatarColorIndex = hostColorIndex,
        avatarEmoji = hostEmoji,
        isHost = true,
        isConnected = true,
      )

      synchronized(stateLock) {
        lobbyPlayers = listOf(hostPlayer)
        config = initialConfig
        selectedDeckSummary = deckSummary
        fullGameState = null
      }

      _isRunning.value = true
      _statusMessage.value = null
      publishHostSnapshot()
      registerNsdService(hostPlayer.name, roomCode, hostPort)

      acceptJob = scope.launch {
        while (isActive && !socket.isClosed) {
          val clientSocket = runCatching { socket.accept() }.getOrNull() ?: break
          launch { handleIncomingSocket(clientSocket) }
        }
      }

      _hostSnapshot.value!!
    }
  }

  fun updateConfig(newConfig: GameConfig, deckSummary: String) {
    synchronized(stateLock) {
      config = newConfig
      selectedDeckSummary = deckSummary
    }
    broadcastToAll()
  }

  fun startGame(
    deckCards: List<WordCard>,
    recentlyUsedWordIds: Set<String> = emptySet(),
    lastWordId: String? = null,
    onWordDealt: ((String) -> Unit)? = null,
  ): String? {
    var dealtId: String? = null
    synchronized(stateLock) {
      if (lobbyPlayers.size < GameEngine.MIN_PLAYERS) {
        return "Need at least ${GameEngine.MIN_PLAYERS} players in the room to start."
      }
      if (deckCards.isEmpty()) {
        return "Select at least one deck with words."
      }
      val started = GameEngine.startMatch(
        players = lobbyPlayers,
        deckCards = deckCards,
        config = config,
        mode = GameMode.MULTI_PHONE,
        recentlyUsedWordIds = recentlyUsedWordIds,
        lastWordId = lastWordId,
      )
      fullGameState = started
      dealtId = started.currentCard.id
    }
    dealtId?.let { onWordDealt?.invoke(it) }
    broadcastToAll()
    return null
  }

  fun advanceFromWordIntro() {
    synchronized(stateLock) {
      val current = fullGameState ?: return
      fullGameState = GameEngine.advanceFromWordIntro(current)
    }
    broadcastToAll()
  }

  fun markPlayerReady(playerId: String) {
    synchronized(stateLock) {
      val current = fullGameState ?: return
      fullGameState = GameEngine.markExplainerReady(current, playerId)
    }
    broadcastToAll()
  }

  fun submitGuess(guesserId: String, chosenExplainerId: String) {
    synchronized(stateLock) {
      val current = fullGameState ?: return
      if (current.guesserId != guesserId) return
      fullGameState = GameEngine.submitGuess(current, chosenExplainerId)
    }
    broadcastToAll()
  }

  fun nextRoundOrFinish(onWordDealt: ((String) -> Unit)? = null) {
    var dealtId: String? = null
    synchronized(stateLock) {
      val current = fullGameState ?: return
      val next = GameEngine.nextRoundOrFinish(current)
      fullGameState = next
      if (next.currentCard.id != current.currentCard.id) {
        dealtId = next.currentCard.id
      }
    }
    dealtId?.let { onWordDealt?.invoke(it) }
    broadcastToAll()
  }

  fun playAgain(
    deckCards: List<WordCard>,
    recentlyUsedWordIds: Set<String> = emptySet(),
    lastWordId: String? = null,
    onWordDealt: ((String) -> Unit)? = null,
  ) {
    var dealtId: String? = null
    synchronized(stateLock) {
      val current = fullGameState ?: return
      val next = GameEngine.playAgain(
        state = current,
        deckCards = deckCards,
        recentlyUsedWordIds = recentlyUsedWordIds,
        lastWordId = lastWordId ?: current.currentCard.id,
      )
      fullGameState = next
      dealtId = next.currentCard.id
    }
    dealtId?.let { onWordDealt?.invoke(it) }
    broadcastToAll()
  }

  fun returnToLobby() {
    synchronized(stateLock) {
      fullGameState = null
      lobbyPlayers = lobbyPlayers.map { it.copy(score = 0) }
    }
    broadcastToAll()
  }

  fun kickPlayer(playerId: String) {
    if (playerId == hostPlayerId) return
    val handler = clientHandlers.remove(playerId)
    handler?.send(ServerMessage.RoomClosed("Removed by host."))
    handler?.close()
    synchronized(stateLock) {
      lobbyPlayers = lobbyPlayers.filterNot { it.id == playerId }
    }
    broadcastToAll()
  }

  fun stop() {
    unregisterNsdService()
    _isRunning.value = false
    val closeMsg = ServerMessage.RoomClosed("Host closed the room.")
    clientHandlers.values.forEach { conn ->
      conn.send(closeMsg)
      conn.close()
    }
    clientHandlers.clear()
    acceptJob?.cancel()
    acceptJob = null
    runCatching { serverSocket?.close() }
    serverSocket = null
    synchronized(stateLock) {
      fullGameState = null
      lobbyPlayers = emptyList()
    }
    _hostSnapshot.value = null
  }

  fun destroy() {
    stop()
    scope.cancel()
  }

  private fun handleIncomingSocket(socket: Socket) {
    val reader = BufferedReader(InputStreamReader(socket.getInputStream(), Charsets.UTF_8))
    val writer = BufferedWriter(OutputStreamWriter(socket.getOutputStream(), Charsets.UTF_8))
    var assignedPlayerId: String? = null

    try {
      while (true) {
        val line = reader.readLine() ?: break
        if (line.isBlank()) continue
        val msg = runCatching {
          NetworkJson.decodeFromString<ClientMessage>(line)
        }.getOrNull() ?: continue

        when (msg) {
          is ClientMessage.JoinRequest -> {
            val joinResult = synchronized(stateLock) {
              when {
                fullGameState != null ->
                  Result.failure<Player>(IllegalStateException("Match already in progress."))
                lobbyPlayers.size >= GameEngine.MAX_PLAYERS ->
                  Result.failure<Player>(IllegalStateException("Room is full (max ${GameEngine.MAX_PLAYERS} players)."))
                else -> {
                  val id = "p_${UUID.randomUUID().toString().take(8)}"
                  val cleanName = msg.playerName.trim().ifEmpty { "Player ${lobbyPlayers.size + 1}" }
                  val player = Player(
                    id = id,
                    name = cleanName,
                    avatarColorIndex = msg.avatarColorIndex,
                    avatarEmoji = msg.avatarEmoji,
                    isHost = false,
                    isConnected = true,
                  )
                  lobbyPlayers = lobbyPlayers + player
                  Result.success(player)
                }
              }
            }

            if (joinResult.isFailure) {
              val reject = ServerMessage.JoinRejected(
                joinResult.exceptionOrNull()?.message ?: "Unable to join room.",
              )
              writeLine(writer, NetworkJson.encodeToString<ServerMessage>(reject))
              socket.close()
              return
            }

            val player = joinResult.getOrThrow()
            assignedPlayerId = player.id
            val connection = ClientConnection(player.id, socket, writer)
            clientHandlers[player.id] = connection
            val snapshot = buildSnapshotFor(player.id)
            connection.send(ServerMessage.JoinAccepted(player.id, snapshot))
            broadcastToAll()
          }

          is ClientMessage.MarkReady -> {
            val pid = assignedPlayerId ?: msg.playerId
            markPlayerReady(pid)
          }

          is ClientMessage.SubmitGuess -> {
            val pid = assignedPlayerId ?: msg.guesserId
            submitGuess(pid, msg.chosenExplainerId)
          }

          is ClientMessage.LeaveRoom -> {
            break
          }
        }
      }
    } catch (_: Exception) {
      // Disconnected cleanly or dropped
    } finally {
      val pid = assignedPlayerId
      if (pid != null) {
        clientHandlers.remove(pid)
        synchronized(stateLock) {
          if (fullGameState == null) {
            lobbyPlayers = lobbyPlayers.filterNot { it.id == pid }
          } else {
            lobbyPlayers = lobbyPlayers.map { if (it.id == pid) it.copy(isConnected = false) else it }
            fullGameState = fullGameState?.let { gs ->
              gs.copy(players = gs.players.map { if (it.id == pid) it.copy(isConnected = false) else it })
            }
          }
        }
        broadcastToAll()
      }
      runCatching { socket.close() }
    }
  }

  private fun broadcastToAll() {
    publishHostSnapshot()
    val targets = clientHandlers.values.toList()
    for (conn in targets) {
      val snapshot = buildSnapshotFor(conn.playerId)
      val ok = conn.send(ServerMessage.StateUpdate(snapshot))
      if (!ok) {
        clientHandlers.remove(conn.playerId)
      }
    }
  }

  private fun publishHostSnapshot() {
    _hostSnapshot.value = buildSnapshotFor(hostPlayerId)
  }

  private fun buildSnapshotFor(viewerPlayerId: String): RoomSnapshot {
    return synchronized(stateLock) {
      RoomSnapshot(
        roomCode = roomCode,
        hostAddress = hostAddress,
        hostPort = hostPort,
        lobbyPlayers = lobbyPlayers,
        config = config,
        selectedDeckSummary = selectedDeckSummary,
        gameState = fullGameState?.let { GameEngine.sanitizeForPlayer(it, viewerPlayerId) },
      )
    }
  }

  private fun registerNsdService(hostName: String, code: String, port: Int) {
    val ctx = context ?: return
    runCatching {
      val mgr = ctx.getSystemService(Context.NSD_SERVICE) as? NsdManager ?: return
      nsdManager = mgr
      val safeHost = hostName.replace(Regex("[^A-Za-z0-9 ]"), "").take(12).ifBlank { "Host" }
      val serviceInfo = NsdServiceInfo().apply {
        serviceName = "Fict-$code-$safeHost"
        serviceType = FICTIONARY_NSD_SERVICE_TYPE
        setPort(port)
      }
      val listener = object : NsdManager.RegistrationListener {
        override fun onServiceRegistered(info: NsdServiceInfo) {
          _nsdActive.value = true
        }

        override fun onRegistrationFailed(info: NsdServiceInfo, errorCode: Int) {
          _nsdActive.value = false
        }

        override fun onServiceUnregistered(info: NsdServiceInfo) {
          _nsdActive.value = false
        }

        override fun onUnregistrationFailed(info: NsdServiceInfo, errorCode: Int) {
          _nsdActive.value = false
        }
      }
      nsdListener = listener
      mgr.registerService(serviceInfo, NsdManager.PROTOCOL_DNS_SD, listener)
    }
  }

  private fun unregisterNsdService() {
    val listener = nsdListener ?: return
    nsdListener = null
    runCatching { nsdManager?.unregisterService(listener) }
    _nsdActive.value = false
  }

  private class ClientConnection(
    val playerId: String,
    private val socket: Socket,
    private val writer: BufferedWriter,
  ) {
    private val writeLock = Any()

    fun send(message: ServerMessage): Boolean {
      return synchronized(writeLock) {
        runCatching {
          val encoded = NetworkJson.encodeToString<ServerMessage>(message)
          writer.write(encoded)
          writer.newLine()
          writer.flush()
          true
        }.getOrDefault(false)
      }
    }

    fun close() {
      runCatching { socket.close() }
    }
  }

  private fun writeLine(writer: BufferedWriter, line: String) {
    runCatching {
      writer.write(line)
      writer.newLine()
      writer.flush()
    }
  }
}
