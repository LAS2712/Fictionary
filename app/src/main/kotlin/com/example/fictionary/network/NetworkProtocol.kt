package com.example.fictionary.network

import com.example.fictionary.domain.GameConfig
import com.example.fictionary.domain.GameState
import com.example.fictionary.domain.Player
import java.net.Inet4Address
import java.net.NetworkInterface
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

const val FICTIONARY_NSD_SERVICE_TYPE = "_fictionary._tcp."
const val FICTIONARY_DEFAULT_PORT = 45721

val NetworkJson = Json {
  ignoreUnknownKeys = true
  encodeDefaults = true
  classDiscriminator = "type"
}

@Serializable
data class RoomSnapshot(
  val roomCode: String,
  val hostAddress: String,
  val hostPort: Int,
  val lobbyPlayers: List<Player>,
  val config: GameConfig,
  val selectedDeckSummary: String,
  val gameState: GameState? = null,
)

@Serializable
sealed interface ClientMessage {
  @Serializable
  @SerialName("join_request")
  data class JoinRequest(
    val playerName: String,
    val avatarEmoji: String,
    val avatarColorIndex: Int,
  ) : ClientMessage

  @Serializable
  @SerialName("mark_ready")
  data class MarkReady(
    val playerId: String,
  ) : ClientMessage

  @Serializable
  @SerialName("submit_guess")
  data class SubmitGuess(
    val guesserId: String,
    val chosenExplainerId: String,
  ) : ClientMessage

  @Serializable
  @SerialName("leave_room")
  data class LeaveRoom(
    val playerId: String,
  ) : ClientMessage
}

@Serializable
sealed interface ServerMessage {
  @Serializable
  @SerialName("join_accepted")
  data class JoinAccepted(
    val assignedPlayerId: String,
    val snapshot: RoomSnapshot,
  ) : ServerMessage

  @Serializable
  @SerialName("join_rejected")
  data class JoinRejected(
    val reason: String,
  ) : ServerMessage

  @Serializable
  @SerialName("state_update")
  data class StateUpdate(
    val snapshot: RoomSnapshot,
  ) : ServerMessage

  @Serializable
  @SerialName("room_closed")
  data class RoomClosed(
    val reason: String,
  ) : ServerMessage
}

data class DiscoveredRoom(
  val serviceName: String,
  val roomCode: String,
  val hostName: String,
  val hostAddress: String,
  val port: Int,
)

object LocalIpUtils {
  fun findLocalIpv4Address(): String {
    return runCatching {
      val interfaces = NetworkInterface.getNetworkInterfaces()?.toList().orEmpty()
      val candidates = mutableListOf<Pair<Int, String>>()
      for (iface in interfaces) {
        if (!iface.isUp || iface.isLoopback || iface.isVirtual) continue
        val name = iface.name.lowercase()
        val priority = when {
          name.startsWith("wlan") -> 0
          name.startsWith("ap") || name.startsWith("swlan") -> 1
          name.startsWith("eth") -> 2
          else -> 3
        }
        val addrs = iface.inetAddresses.toList()
        for (addr in addrs) {
          if (addr is Inet4Address && !addr.isLoopbackAddress && addr.isSiteLocalAddress) {
            addr.hostAddress?.let { ip -> candidates.add(priority to ip) }
          }
        }
      }
      candidates.minByOrNull { it.first }?.second ?: "127.0.0.1"
    }.getOrDefault("127.0.0.1")
  }

  fun generateRoomCode(): String {
    val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    return (1..4).map { chars.random() }.joinToString("")
  }

  fun parseDirectAddress(raw: String): Pair<String, Int>? {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return null
    val parts = trimmed.split(":")
    return when (parts.size) {
      1 -> parts[0] to FICTIONARY_DEFAULT_PORT
      2 -> {
        val port = parts[1].toIntOrNull() ?: return null
        if (port !in 1..65535) return null
        parts[0] to port
      }
      else -> null
    }
  }
}
