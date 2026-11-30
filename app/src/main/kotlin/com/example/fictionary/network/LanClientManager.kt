package com.example.fictionary.network

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.InetSocketAddress
import java.net.Socket
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

sealed interface ClientConnectionState {
  data object Disconnected : ClientConnectionState
  data object Connecting : ClientConnectionState
  data class Connected(val localPlayerId: String) : ClientConnectionState
  data class Error(val message: String) : ClientConnectionState
}

class LanClientManager(
  private val context: Context? = null,
) {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  private var nsdManager: NsdManager? = null
  private var discoveryListener: NsdManager.DiscoveryListener? = null

  private var socket: Socket? = null
  private var writer: BufferedWriter? = null
  private var readerJob: Job? = null
  private val writeLock = Any()

  private val _discoveredRooms = MutableStateFlow<List<DiscoveredRoom>>(emptyList())
  val discoveredRooms: StateFlow<List<DiscoveredRoom>> = _discoveredRooms.asStateFlow()

  private val _isDiscovering = MutableStateFlow(false)
  val isDiscovering: StateFlow<Boolean> = _isDiscovering.asStateFlow()

  private val _connectionState = MutableStateFlow<ClientConnectionState>(ClientConnectionState.Disconnected)
  val connectionState: StateFlow<ClientConnectionState> = _connectionState.asStateFlow()

  private val _roomSnapshot = MutableStateFlow<RoomSnapshot?>(null)
  val roomSnapshot: StateFlow<RoomSnapshot?> = _roomSnapshot.asStateFlow()

  fun startDiscovery() {
    val ctx = context ?: return
    stopDiscovery()
    runCatching {
      val mgr = ctx.getSystemService(Context.NSD_SERVICE) as? NsdManager ?: return
      nsdManager = mgr
      _discoveredRooms.value = emptyList()

      val listener = object : NsdManager.DiscoveryListener {
        override fun onDiscoveryStarted(regType: String) {
          _isDiscovering.value = true
        }

        override fun onServiceFound(serviceInfo: NsdServiceInfo) {
          if (!serviceInfo.serviceType.contains("_fictionary")) return
          resolveService(mgr, serviceInfo)
        }

        override fun onServiceLost(serviceInfo: NsdServiceInfo) {
          _discoveredRooms.update { list ->
            list.filterNot { it.serviceName == serviceInfo.serviceName }
          }
        }

        override fun onDiscoveryStopped(serviceType: String) {
          _isDiscovering.value = false
        }

        override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
          _isDiscovering.value = false
        }

        override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {
          _isDiscovering.value = false
        }
      }

      discoveryListener = listener
      mgr.discoverServices(FICTIONARY_NSD_SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, listener)
    }
  }

  fun stopDiscovery() {
    val listener = discoveryListener ?: return
    discoveryListener = null
    runCatching { nsdManager?.stopServiceDiscovery(listener) }
    _isDiscovering.value = false
  }

  fun connect(
    host: String,
    port: Int,
    playerName: String,
    avatarEmoji: String,
    avatarColorIndex: Int,
  ) {
    disconnect()
    _connectionState.value = ClientConnectionState.Connecting

    readerJob = scope.launch {
      try {
        val sock = Socket()
        sock.connect(InetSocketAddress(host, port), 6000)
        socket = sock
        val out = BufferedWriter(OutputStreamWriter(sock.getOutputStream(), Charsets.UTF_8))
        val input = BufferedReader(InputStreamReader(sock.getInputStream(), Charsets.UTF_8))
        writer = out

        sendMessageInternal(
          out,
          ClientMessage.JoinRequest(
            playerName = playerName.trim().ifEmpty { "Player" },
            avatarEmoji = avatarEmoji,
            avatarColorIndex = avatarColorIndex,
          ),
        )

        while (isActive && !sock.isClosed) {
          val line = input.readLine() ?: break
          if (line.isBlank()) continue
          val msg = runCatching {
            NetworkJson.decodeFromString<ServerMessage>(line)
          }.getOrNull() ?: continue

          when (msg) {
            is ServerMessage.JoinAccepted -> {
              _connectionState.value = ClientConnectionState.Connected(msg.assignedPlayerId)
              _roomSnapshot.value = msg.snapshot
            }

            is ServerMessage.JoinRejected -> {
              _connectionState.value = ClientConnectionState.Error(msg.reason)
              _roomSnapshot.value = null
              break
            }

            is ServerMessage.StateUpdate -> {
              _roomSnapshot.value = msg.snapshot
            }

            is ServerMessage.RoomClosed -> {
              _connectionState.value = ClientConnectionState.Error(msg.reason)
              _roomSnapshot.value = null
              break
            }
          }
        }

        if (_connectionState.value is ClientConnectionState.Connected) {
          _connectionState.value = ClientConnectionState.Error("Disconnected from host.")
        }
      } catch (e: Exception) {
        if (isActive) {
          _connectionState.value = ClientConnectionState.Error(
            e.message ?: "Could not connect to $host:$port",
          )
        }
      } finally {
        runCatching { socket?.close() }
        socket = null
        writer = null
      }
    }
  }

  fun sendMarkReady() {
    val playerId = (_connectionState.value as? ClientConnectionState.Connected)?.localPlayerId ?: return
    sendAsync(ClientMessage.MarkReady(playerId))
  }

  fun sendGuess(chosenExplainerId: String) {
    val playerId = (_connectionState.value as? ClientConnectionState.Connected)?.localPlayerId ?: return
    sendAsync(ClientMessage.SubmitGuess(playerId, chosenExplainerId))
  }

  fun disconnect() {
    val playerId = (_connectionState.value as? ClientConnectionState.Connected)?.localPlayerId
    val out = writer
    if (playerId != null && out != null) {
      scope.launch {
        runCatching { sendMessageInternal(out, ClientMessage.LeaveRoom(playerId)) }
      }
    }
    readerJob?.cancel()
    readerJob = null
    runCatching { socket?.close() }
    socket = null
    writer = null
    _roomSnapshot.value = null
    _connectionState.value = ClientConnectionState.Disconnected
  }

  fun destroy() {
    stopDiscovery()
    disconnect()
    scope.cancel()
  }

  private fun sendAsync(message: ClientMessage) {
    val out = writer ?: return
    scope.launch {
      runCatching { sendMessageInternal(out, message) }
    }
  }

  private fun sendMessageInternal(out: BufferedWriter, message: ClientMessage) {
    synchronized(writeLock) {
      val encoded = NetworkJson.encodeToString<ClientMessage>(message)
      out.write(encoded)
      out.newLine()
      out.flush()
    }
  }

  @Suppress("DEPRECATION")
  private fun resolveService(mgr: NsdManager, serviceInfo: NsdServiceInfo) {
    runCatching {
      mgr.resolveService(
        serviceInfo,
        object : NsdManager.ResolveListener {
          override fun onResolveFailed(info: NsdServiceInfo, errorCode: Int) = Unit

          override fun onServiceResolved(info: NsdServiceInfo) {
            val hostAddr = info.host?.hostAddress ?: return
            val port = info.port
            if (port <= 0) return
            val parts = info.serviceName.split("-", limit = 3)
            val code = parts.getOrNull(1) ?: "ROOM"
            val hostName = parts.getOrNull(2) ?: info.serviceName
            val discovered = DiscoveredRoom(
              serviceName = info.serviceName,
              roomCode = code,
              hostName = hostName,
              hostAddress = hostAddr,
              port = port,
            )
            _discoveredRooms.update { list ->
              val filtered = list.filterNot { it.hostAddress == hostAddr && it.port == port }
              filtered + discovered
            }
          }
        },
      )
    }
  }
}
