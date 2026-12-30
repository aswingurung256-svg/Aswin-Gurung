package com.example.network

import com.example.data.MapId
import com.example.data.VehicleId
import com.example.data.VehicleModConfig
import com.example.data.VehicleSpecsCalculator
import com.example.engine.RemoteVehicleState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.InetAddress
import java.net.NetworkInterface
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

data class DiscoveredLobby(
    val roomCode: String,
    val hostName: String,
    val hostIp: String,
    val hostPlatform: String,
    val mapId: MapId,
    val playerCount: Int,
    val lastSeenMs: Long
)

data class MultiplayerSessionState(
    val active: Boolean = false,
    val isHost: Boolean = false,
    val roomCode: String = "",
    val hostIp: String = "",
    val localIp: String = "0.0.0.0",
    val port: Int = LanMultiplayerEngine.PORT,
    val statusText: String = "Offline (LAN ready)",
    val discoveredLobbies: List<DiscoveredLobby> = emptyList(),
    val peers: List<RemoteVehicleState> = emptyList(),
    val error: String? = null
)

/**
 * Real cross-platform LAN/Wi-Fi UDP multiplayer engine using an open JSON packet format.
 * Both Android (this app) and iOS (Swift NWConnection / UDP socket on port 7788) share the
 * exact same JSON wire format so devices on the same Wi-Fi/hotspot can cruise and race together.
 */
class LanMultiplayerEngine {
    companion object {
        const val PORT = 7788
        private const val BROADCAST_ADDR = "255.255.255.255"
        private const val PEER_TIMEOUT_MS = 4500L

        const val PROTOCOL_SPEC_SUMMARY = """
UDP Port: 7788 (JSON UTF-8 Datagrams)
Works identically on Android & iOS over Wi-Fi / Hotspot.

1. Lobby Discovery Broadcast:
{"t":"LOBBY","room":"HIM42","host":"Driver","plat":"ios","map":"NEPALI_VILLAGE","cnt":1}

2. Live Vehicle State Update (15 Hz):
{"t":"STATE","id":"uuid","name":"Alex","plat":"ios","room":"HIM42",
 "veh":"BOLERO_CAMPER","paint":"white","plate":"BA 2 CHA 4488",
 "x":12.4,"y":340.2,"z":4.1,"hdg":0.52,"spd":42.5,"str":-0.12,"brk":false,"hrn":false}

3. Leave Notification:
{"t":"LEAVE","id":"uuid","room":"HIM42"}
        """
    }

    val localPlayerId: String = UUID.randomUUID().toString().take(8)
    private val _state = MutableStateFlow(MultiplayerSessionState(localIp = findLocalIpv4()))
    val state: StateFlow<MultiplayerSessionState> = _state.asStateFlow()

    private val peersMap = ConcurrentHashMap<String, RemoteVehicleState>()
    private val lobbiesMap = ConcurrentHashMap<String, DiscoveredLobby>()

    private var socket: DatagramSocket? = null
    private var listenJob: Job? = null
    private var broadcastJob: Job? = null
    private var targetHostAddress: InetAddress? = null
    private val scope = CoroutineScope(Dispatchers.IO)

    fun refreshLocalIp() {
        _state.value = _state.value.copy(localIp = findLocalIpv4())
    }

    fun startDiscovery() {
        stopInternal(keepDiscovery = false)
        val localIp = findLocalIpv4()
        val s = openSocket() ?: run {
            _state.value = _state.value.copy(error = "Could not bind UDP socket on port $PORT", localIp = localIp)
            return
        }
        socket = s
        _state.value = _state.value.copy(
            active = false,
            isHost = false,
            localIp = localIp,
            statusText = "Scanning Wi-Fi / Hotspot for Android & iOS lobbies...",
            error = null
        )
        startListenerLoop(s)
        broadcastJob = scope.launch {
            while (isActive) {
                pruneStale()
                // Probe subnet
                val ping = JSONObject().put("t", "DISCOVER").toString()
                sendBroadcast(s, ping)
                delay(2000L)
            }
        }
    }

    fun hostLobby(driverName: String, mapId: MapId): String {
        stopInternal(keepDiscovery = false)
        val roomCode = "HIM${(10..99).random()}"
        val localIp = findLocalIpv4()
        val s = openSocket() ?: run {
            _state.value = _state.value.copy(error = "Could not start host socket on port $PORT", localIp = localIp)
            return ""
        }
        socket = s
        targetHostAddress = null
        peersMap.clear()

        _state.value = MultiplayerSessionState(
            active = true,
            isHost = true,
            roomCode = roomCode,
            hostIp = localIp,
            localIp = localIp,
            statusText = "Hosting $roomCode · Share IP $localIp:$PORT with Android/iOS",
            error = null
        )

        startListenerLoop(s)
        broadcastJob = scope.launch {
            while (isActive) {
                pruneStale()
                val info = JSONObject()
                    .put("t", "LOBBY")
                    .put("room", roomCode)
                    .put("host", driverName.take(18))
                    .put("plat", "android")
                    .put("map", mapId.name)
                    .put("cnt", 1 + peersMap.size)
                    .toString()
                sendBroadcast(s, info)
                delay(1200L)
            }
        }
        return roomCode
    }

    fun joinLobby(hostIp: String, roomCode: String): Boolean {
        val cleanIp = hostIp.trim()
        val addr = runCatching { InetAddress.getByName(cleanIp) }.getOrNull() ?: run {
            _state.value = _state.value.copy(error = "Invalid host IP address")
            return false
        }
        stopInternal(keepDiscovery = false)
        val localIp = findLocalIpv4()
        val s = openSocket() ?: run {
            _state.value = _state.value.copy(error = "Could not open UDP socket", localIp = localIp)
            return false
        }
        socket = s
        targetHostAddress = addr
        peersMap.clear()

        _state.value = MultiplayerSessionState(
            active = true,
            isHost = false,
            roomCode = roomCode.ifBlank { "LAN" },
            hostIp = cleanIp,
            localIp = localIp,
            statusText = "Connected to $cleanIp:$PORT (Android/iOS LAN)",
            error = null
        )

        startListenerLoop(s)
        broadcastJob = scope.launch {
            while (isActive) {
                pruneStale()
                delay(1000L)
            }
        }
        return true
    }

    fun sendLocalState(
        name: String,
        vehicleId: VehicleId,
        mods: VehicleModConfig,
        x: Float,
        y: Float,
        z: Float,
        heading: Float,
        speedKmh: Float,
        steerAngle: Float,
        brakeLight: Boolean,
        hornActive: Boolean
    ) {
        val current = _state.value
        val s = socket ?: return
        if (!current.active) return

        val json = JSONObject()
            .put("t", "STATE")
            .put("id", localPlayerId)
            .put("name", name.take(16))
            .put("plat", "android")
            .put("room", current.roomCode)
            .put("veh", vehicleId.name)
            .put("paint", mods.paintId)
            .put("plate", mods.plateNumber.take(14))
            .put("x", x.toDouble())
            .put("y", y.toDouble())
            .put("z", z.toDouble())
            .put("hdg", heading.toDouble())
            .put("spd", speedKmh.toDouble())
            .put("str", steerAngle.toDouble())
            .put("brk", brakeLight)
            .put("hrn", hornActive)
            .toString()

        scope.launch {
            val dest = targetHostAddress
            if (dest != null) {
                sendPacket(s, json, dest)
            }
            sendBroadcast(s, json)
        }
    }

    fun leaveSession() {
        val s = socket
        val room = _state.value.roomCode
        if (s != null && room.isNotBlank()) {
            val leave = JSONObject()
                .put("t", "LEAVE")
                .put("id", localPlayerId)
                .put("room", room)
                .toString()
            scope.launch {
                targetHostAddress?.let { sendPacket(s, leave, it) }
                sendBroadcast(s, leave)
                stopInternal(keepDiscovery = false)
            }
        } else {
            stopInternal(keepDiscovery = false)
        }
        peersMap.clear()
        _state.value = MultiplayerSessionState(
            localIp = findLocalIpv4(),
            statusText = "Offline (LAN ready)"
        )
    }

    private fun stopInternal(keepDiscovery: Boolean) {
        listenJob?.cancel()
        listenJob = null
        broadcastJob?.cancel()
        broadcastJob = null
        runCatching { socket?.close() }
        socket = null
        if (!keepDiscovery) lobbiesMap.clear()
    }

    private fun openSocket(): DatagramSocket? = runCatching {
        DatagramSocket(null).apply {
            reuseAddress = true
            broadcast = true
            bind(java.net.InetSocketAddress(PORT))
            soTimeout = 0
        }
    }.getOrElse {
        runCatching {
            DatagramSocket().apply { broadcast = true }
        }.getOrNull()
    }

    private fun startListenerLoop(s: DatagramSocket) {
        listenJob = scope.launch {
            val buf = ByteArray(2048)
            while (isActive && !s.isClosed) {
                try {
                    val packet = DatagramPacket(buf, buf.size)
                    s.receive(packet)
                    val msg = String(packet.data, packet.offset, packet.length, Charsets.UTF_8)
                    val senderIp = packet.address?.hostAddress ?: continue
                    handlePacket(msg, senderIp)
                } catch (_: Exception) {
                    if (s.isClosed) break
                }
            }
        }
    }

    private fun handlePacket(raw: String, senderIp: String) {
        val obj = runCatching { JSONObject(raw) }.getOrNull() ?: return
        val type = obj.optString("t")
        val now = System.currentTimeMillis()
        when (type) {
            "LOBBY" -> {
                val room = obj.optString("room")
                if (room.isBlank() || room == _state.value.roomCode) return
                val mapName = obj.optString("map")
                val mapId = MapId.entries.firstOrNull { it.name == mapName } ?: MapId.NEPALI_VILLAGE
                lobbiesMap[room] = DiscoveredLobby(
                    roomCode = room,
                    hostName = obj.optString("host", "Driver"),
                    hostIp = senderIp,
                    hostPlatform = obj.optString("plat", "android"),
                    mapId = mapId,
                    playerCount = obj.optInt("cnt", 1).coerceAtLeast(1),
                    lastSeenMs = now
                )
                _state.value = _state.value.copy(
                    discoveredLobbies = lobbiesMap.values.sortedByDescending { it.lastSeenMs }
                )
            }
            "STATE" -> {
                val id = obj.optString("id")
                if (id.isBlank() || id == localPlayerId) return
                val veh = VehicleId.entries.firstOrNull { it.name == obj.optString("veh") }
                    ?: VehicleId.BOLERO_CAMPER
                val mods = VehicleSpecsCalculator.defaultModFor(veh).copy(
                    paintId = obj.optString("paint", veh.defaultPaintId),
                    plateNumber = obj.optString("plate", veh.defaultPlate)
                )
                peersMap[id] = RemoteVehicleState(
                    id = id,
                    name = obj.optString("name", "Driver"),
                    platform = obj.optString("plat", "ios"),
                    vehicleId = veh,
                    mods = mods,
                    x = obj.optDouble("x", 0.0).toFloat(),
                    y = obj.optDouble("y", 0.0).toFloat(),
                    z = obj.optDouble("z", 0.0).toFloat(),
                    heading = obj.optDouble("hdg", 0.0).toFloat(),
                    speedKmh = obj.optDouble("spd", 0.0).toFloat(),
                    steerAngle = obj.optDouble("str", 0.0).toFloat(),
                    brakeLight = obj.optBoolean("brk", false),
                    hornActive = obj.optBoolean("hrn", false),
                    lastUpdateMs = now
                )
                _state.value = _state.value.copy(peers = peersMap.values.toList())
            }
            "LEAVE" -> {
                val id = obj.optString("id")
                if (id.isNotBlank()) {
                    peersMap.remove(id)
                    _state.value = _state.value.copy(peers = peersMap.values.toList())
                }
            }
        }
    }

    private fun pruneStale() {
        val now = System.currentTimeMillis()
        var peerChanged = false
        peersMap.entries.removeIf {
            val stale = now - it.value.lastUpdateMs > PEER_TIMEOUT_MS
            if (stale) peerChanged = true
            stale
        }
        var lobbyChanged = false
        lobbiesMap.entries.removeIf {
            val stale = now - it.value.lastSeenMs > PEER_TIMEOUT_MS + 1500L
            if (stale) lobbyChanged = true
            stale
        }
        if (peerChanged || lobbyChanged) {
            _state.value = _state.value.copy(
                peers = peersMap.values.toList(),
                discoveredLobbies = lobbiesMap.values.toList()
            )
        }
    }

    private fun sendBroadcast(s: DatagramSocket, msg: String) {
        val bytes = msg.toByteArray(Charsets.UTF_8)
        runCatching {
            val addr = InetAddress.getByName(BROADCAST_ADDR)
            s.send(DatagramPacket(bytes, bytes.size, addr, PORT))
        }
    }

    private fun sendPacket(s: DatagramSocket, msg: String, address: InetAddress) {
        val bytes = msg.toByteArray(Charsets.UTF_8)
        runCatching {
            s.send(DatagramPacket(bytes, bytes.size, address, PORT))
        }
    }

    private fun findLocalIpv4(): String = runCatching {
        NetworkInterface.getNetworkInterfaces()?.toList()?.forEach { nif ->
            if (!nif.isLoopback && nif.isUp) {
                nif.inetAddresses.toList().forEach { addr ->
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        return@runCatching addr.hostAddress ?: "192.168.1.x"
                    }
                }
            }
        }
        "Wi-Fi Off"
    }.getOrDefault("Wi-Fi Off")
}
