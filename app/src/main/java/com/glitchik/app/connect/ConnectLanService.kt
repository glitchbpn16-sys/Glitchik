package com.glitchik.app.connect

import android.content.Context
import android.net.wifi.WifiManager
import android.os.Handler
import android.os.Looper
import android.util.Base64
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.URLEncoder
import java.security.SecureRandom
import javax.crypto.spec.SecretKeySpec

data class ConnectPeer(val name: String, val address: String, val port: Int)

/**
 * LAN transport for Glitchik Connect (Spotify-Connect-like device handoff
 * inside one local network).
 *
 * Discovery: UDP broadcast announcements on [DISCOVERY_PORT]; peers answer
 * with a unicast reply so both sides see each other. Discovery packets are
 * plaintext (device name + address only, like mDNS) — they grant no control.
 *
 * Control channel: TCP + PIN pairing. The hosting device shows a 6-digit
 * code; the guest enters it. Both sides derive an AES-256 key with PBKDF2
 * (random per-session salt sent in the plaintext HELLO line) and every
 * following line is AES-GCM encrypted (see [ConnectCrypto]). A wrong PIN
 * fails the first encrypted PING/PONG exchange and the socket is dropped.
 *
 * One paired session at a time is supported, which keeps the state machine
 * small and predictable for a home network.
 */
class ConnectLanService(
    context: Context,
    private val deviceName: String,
    private val onPeersChanged: (List<ConnectPeer>) -> Unit,
    private val onStatus: (String) -> Unit,
    private val onMessage: (ConnectMessage) -> Unit,
    private val onPairedChanged: (Boolean) -> Unit
) {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())

    @Volatile private var running = false
    @Volatile private var hostingPin: String? = null
    @Volatile private var paired = false

    private var multicastLock: WifiManager.MulticastLock? = null
    private var udpSocket: DatagramSocket? = null
    private var discoveryThread: Thread? = null
    private var broadcastThread: Thread? = null

    private var serverSocket: ServerSocket? = null
    private var acceptThread: Thread? = null

    private var sessionSocket: Socket? = null
    private var sessionWriter: BufferedWriter? = null
    private var sessionKey: SecretKeySpec? = null
    private var pendingConnectResult: ((Boolean, String) -> Unit)? = null

    private data class PeerRecord(val peer: ConnectPeer, val lastSeenMs: Long)

    private val peerLock = Any()
    private val peers = LinkedHashMap<String, PeerRecord>()

    val isHosting: Boolean get() = serverSocket?.isClosed == false
    val isPaired: Boolean get() = paired
    val hostPin: String? get() = hostingPin

    fun startDiscovery() {
        if (running) return
        running = true
        acquireMulticastLock()
        discoveryThread = thread("glitchik-connect-discovery") { discoveryLoop() }
        broadcastThread = thread("glitchik-connect-broadcast") { broadcastLoop() }
        postStatus("Ищу устройства Glitchik в локальной сети…")
    }

    fun startHosting(pin: String) {
        hostingPin = pin
        if (isHosting) return
        val server = ServerSocket()
        server.reuseAddress = true
        server.bind(InetSocketAddress(0))
        serverSocket = server
        acceptThread = thread("glitchik-connect-accept") {
            while (running && !server.isClosed) {
                try {
                    val socket = server.accept()
                    thread("glitchik-connect-incoming") { handleIncoming(socket) }
                } catch (_: Exception) {
                    if (running) postStatus("Ошибка приёма подключения Connect.")
                }
            }
        }
        postStatus("Видимость включена. PIN для сопряжения: $pin")
    }

    fun stopHosting() {
        hostingPin = null
        runCatching { serverSocket?.close() }
        serverSocket = null
        postStatus("Режим хоста Connect выключен.")
    }

    fun connectTo(peer: ConnectPeer, pin: String, onResult: (Boolean, String) -> Unit) {
        thread("glitchik-connect-outgoing") {
            var socket: Socket? = null
            try {
                if (peer.port <= 0) {
                    finishConnect(false, "Это устройство не принимает сопряжения (хост выключен).")
                    onResult(false, "Хост выключен на том устройстве.")
                    return@thread
                }
                socket = Socket()
                socket.connect(InetSocketAddress(peer.address, peer.port), 8_000)
                socket.soTimeout = 15_000
                val reader = BufferedReader(InputStreamReader(socket.getInputStream(), Charsets.UTF_8))
                val writer = BufferedWriter(OutputStreamWriter(socket.getOutputStream(), Charsets.UTF_8))
                writeLine(writer, "GK1 HELLO ${encodeName(deviceName)}")
                val hello = reader.readLine() ?: throw IllegalStateException("Устройство не ответило.")
                val salt = parseHelloSalt(hello) ?: throw IllegalStateException("Некорректный HELLO от устройства.")
                val key = ConnectCrypto.deriveKey(pin, salt)
                installSession(socket, writer, key)
                val nonce = newNonce()
                sendEncrypted(ConnectMessage.Ping(nonce))
                pendingConnectResult = onResult
                socket.soTimeout = 0
                postStatus("Сопряжение с ${peer.name}: проверяю PIN…")
                runReaderLoop(reader)
            } catch (error: Exception) {
                runCatching { socket?.close() }
                clearSession()
                val message = error.message ?: "Не удалось подключиться к устройству."
                finishConnect(false, message)
                onResult(false, message)
            }
        }
    }

    fun send(message: ConnectMessage) {
        thread("glitchik-connect-send") {
            runCatching { sendEncrypted(message) }
                .onFailure { postStatus("Не удалось отправить команду: ${it.message ?: "соединение потеряно"}") }
        }
    }

    fun disconnectSession() {
        runCatching { sessionSocket?.close() }
        clearSession()
        setPaired(false)
    }

    fun shutdown() {
        running = false
        disconnectSession()
        stopHostingQuietly()
        runCatching { udpSocket?.close() }
        udpSocket = null
        discoveryThread?.interrupt()
        broadcastThread?.interrupt()
        acceptThread?.interrupt()
        releaseMulticastLock()
        synchronized(peerLock) { peers.clear() }
        mainHandler.post { onPeersChanged(emptyList()) }
    }

    // ------------------------------------------------------------------ host

    private fun handleIncoming(socket: Socket) {
        try {
            val pin = hostingPin
            if (pin == null) {
                socket.close()
                return
            }
            socket.soTimeout = 15_000
            val reader = BufferedReader(InputStreamReader(socket.getInputStream(), Charsets.UTF_8))
            val writer = BufferedWriter(OutputStreamWriter(socket.getOutputStream(), Charsets.UTF_8))
            val salt = ConnectCrypto.randomSalt()
            writeLine(writer, "GK1 HELLO ${encodeName(deviceName)} ${Base64.encodeToString(salt, Base64.NO_WRAP)}")
            val hello = reader.readLine() ?: throw IllegalStateException("Гость не ответил.")
            if (!hello.startsWith("GK1 HELLO")) throw IllegalStateException("Некорректный HELLO.")
            val guestName = decodeName(hello.removePrefix("GK1 HELLO").trim()).ifBlank { "другое устройство" }
            val key = ConnectCrypto.deriveKey(pin, salt)
            installSession(socket, writer, key)
            socket.soTimeout = 0
            postStatus("Сопряжение с устройством $guestName: проверяю PIN…")
            runReaderLoop(reader)
        } catch (error: Exception) {
            runCatching { socket.close() }
            clearSession()
            postStatus("Сопряжение не удалось: ${error.message ?: "ошибка соединения"}")
        }
    }

    // -------------------------------------------------------------- sessions

    private fun installSession(socket: Socket, writer: BufferedWriter, key: SecretKeySpec) {
        synchronized(this) {
            runCatching { sessionSocket?.close() }
            sessionSocket = socket
            sessionWriter = writer
            sessionKey = key
        }
    }

    private fun clearSession() {
        synchronized(this) {
            sessionSocket = null
            sessionWriter = null
            sessionKey = null
        }
    }

    private fun runReaderLoop(reader: BufferedReader) {
        try {
            while (true) {
                val line = reader.readLine() ?: break
                val trimmed = line.trim()
                if (trimmed.isEmpty() || trimmed.startsWith("GK1")) continue
                val key = sessionKey ?: break
                val plain = try {
                    val encrypted = Base64.decode(trimmed, Base64.NO_WRAP)
                    ConnectCrypto.decrypt(key, encrypted).toString(Charsets.UTF_8)
                } catch (_: Exception) {
                    // Wrong PIN or tampered data: AEAD verification failed.
                    mainHandler.post { onStatus("Проверка сопряжения не пройдена (неверный PIN?). Соединение закрыто.") }
                    break
                }
                when (val message = ConnectProtocol.decode(plain)) {
                    is ConnectMessage.Ping -> {
                        sendEncrypted(ConnectMessage.Pong(message.nonce))
                        setPaired(true)
                        postStatus("Сопряжение установлено. Канал зашифрован AES-GCM.")
                    }
                    is ConnectMessage.Pong -> {
                        setPaired(true)
                        postStatus("Сопряжение установлено. Канал зашифрован AES-GCM.")
                        finishConnect(true, "Соединение установлено.")
                    }
                    is ConnectMessage -> mainHandler.post { onMessage(message) }
                    null -> Unit
                }
            }
        } catch (_: Exception) {
            // Socket closed or timed out: session cleanup below handles reporting.
        } finally {
            val wasPaired = paired
            runCatching { sessionSocket?.close() }
            clearSession()
            setPaired(false)
            if (wasPaired) postStatus("Устройство Connect отключилось.")
        }
    }

    private fun sendEncrypted(message: ConnectMessage) {
        val (key, writer) = synchronized(this) { sessionKey to sessionWriter }
        if (key == null || writer == null) throw IllegalStateException("Нет активного сопряжения.")
        val plain = ConnectProtocol.encode(message).toByteArray(Charsets.UTF_8)
        val encrypted = ConnectCrypto.encrypt(key, plain)
        val line = Base64.encodeToString(encrypted, Base64.NO_WRAP)
        synchronized(writer) {
            writer.write(line)
            writer.newLine()
            writer.flush()
        }
    }

    private fun writeLine(writer: BufferedWriter, line: String) {
        synchronized(writer) {
            writer.write(line)
            writer.newLine()
            writer.flush()
        }
    }

    private fun setPaired(value: Boolean) {
        if (paired == value) return
        paired = value
        mainHandler.post { onPairedChanged(value) }
    }

    private fun finishConnect(success: Boolean, message: String) {
        val callback = pendingConnectResult
        pendingConnectResult = null
        if (callback != null) {
            mainHandler.post { callback(success, message) }
        } else if (!success) {
            postStatus(message)
        }
    }

    private fun newNonce(): String {
        val bytes = ByteArray(8)
        SecureRandom().nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun parseHelloSalt(hello: String): ByteArray? {
        if (!hello.startsWith("GK1 HELLO")) return null
        val parts = hello.trim().split(" ")
        val saltPart = parts.getOrNull(3) ?: return null
        return runCatching { Base64.decode(saltPart, Base64.NO_WRAP) }.getOrNull()
    }

    // -------------------------------------------------------------- discovery

    private fun discoveryLoop() {
        val socket = DatagramSocket()
        socket.broadcast = true
        val bound = InetSocketAddress(DISCOVERY_PORT)
        socket.bind(bound)
        udpSocket = socket
        val buffer = ByteArray(1024)
        while (running) {
            try {
                val packet = DatagramPacket(buffer, buffer.size)
                socket.receive(packet)
                val text = String(packet.data, packet.offset, packet.length, Charsets.UTF_8).trim()
                handleDiscoveryPacket(text, packet.address, packet.port, socket)
            } catch (_: Exception) {
                if (!running) break
            }
        }
    }

    private fun handleDiscoveryPacket(text: String, address: InetAddress, sourcePort: Int, socket: DatagramSocket) {
        val parts = text.split(PSK_SEP)
        if (parts.size < 4 || parts[0] != DISCOVERY_PROTOCOL) return
        val kind = parts[1]
        val name = decodeName(parts[2]).ifBlank { return }
        val tcpPort = parts[3].toIntOrNull() ?: 0
        val ownName = decodeName(encodeName(deviceName))
        if (address.hostAddress == localAddressOrNull() && name == ownName) return
        upsertPeer(ConnectPeer(name, address.hostAddress ?: return, tcpPort))
        if (kind == "REQ") {
            val reply = discoveryPacket("RPL")
            val data = reply.toByteArray(Charsets.UTF_8)
            runCatching { socket.send(DatagramPacket(data, data.size, address, sourcePort)) }
        }
    }

    private fun broadcastLoop() {
        while (running) {
            try {
                val socket = udpSocket
                if (socket != null && !socket.isClosed) {
                    val data = discoveryPacket("REQ").toByteArray(Charsets.UTF_8)
                    val targets = listOf("255.255.255.255")
                    for (target in targets) {
                        runCatching {
                            socket.send(DatagramPacket(data, data.size, InetAddress.getByName(target), DISCOVERY_PORT))
                        }
                    }
                }
                prunePeers()
                Thread.sleep(BROADCAST_INTERVAL_MS)
            } catch (_: InterruptedException) {
                break
            } catch (_: Exception) {
                if (!running) break
            }
        }
    }

    private fun discoveryPacket(kind: String): String =
        listOf(DISCOVERY_PROTOCOL, kind, encodeName(deviceName), localTcpPort().toString()).joinToString(PSK_SEP)

    private fun localTcpPort(): Int = serverSocket?.localPort ?: 0

    private fun upsertPeer(peer: ConnectPeer) {
        synchronized(peerLock) {
            peers[peer.address + "|" + peer.name] = PeerRecord(peer, System.currentTimeMillis())
        }
        publishPeers()
    }

    private fun prunePeers() {
        val cutoff = System.currentTimeMillis() - PEER_TTL_MS
        var changed = false
        synchronized(peerLock) {
            val iterator = peers.values.iterator()
            while (iterator.hasNext()) {
                if (iterator.next().lastSeenMs < cutoff) {
                    iterator.remove()
                    changed = true
                }
            }
        }
        if (changed) publishPeers()
    }

    private fun publishPeers() {
        val snapshot = synchronized(peerLock) {
            peers.values.map { it.peer }.sortedBy { it.name.lowercase() }
        }
        mainHandler.post { onPeersChanged(snapshot) }
    }

    private fun localAddressOrNull(): String? = runCatching {
        val socket = DatagramSocket()
        socket.connect(InetAddress.getByName("8.8.8.8"), 80)
        val address = socket.localAddress?.hostAddress
        socket.close()
        address
    }.getOrNull()

    private fun acquireMulticastLock() {
        runCatching {
            val wifi = appContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager ?: return
            val lock = wifi.createWifiLock(WifiManager.WIFI_MODE_FULL, "GlitchikConnectDiscovery")
            lock.setReferenceCounted(false)
            lock.acquire()
            multicastLock = lock
        }
    }

    private fun releaseMulticastLock() {
        runCatching {
            if (multicastLock?.isHeld == true) multicastLock?.release()
        }
        multicastLock = null
    }

    private fun stopHostingQuietly() {
        hostingPin = null
        runCatching { serverSocket?.close() }
        serverSocket = null
    }

    private fun postStatus(message: String) {
        mainHandler.post { onStatus(message) }
    }

    private fun thread(name: String, block: () -> Unit): Thread =
        Thread(block, name).apply { isDaemon = true; start() }

    private fun encodeName(name: String): String = URLEncoder.encode(name, Charsets.UTF_8.name())

    private fun decodeName(value: String): String =
        runCatching { java.net.URLDecoder.decode(value, Charsets.UTF_8.name()) }.getOrDefault(value)

    private companion object {
        const val DISCOVERY_PORT = 45871
        const val DISCOVERY_PROTOCOL = "GK_DISC_V1"
        const val PSK_SEP = "|"
        const val BROADCAST_INTERVAL_MS = 3_000L
        const val PEER_TTL_MS = 20_000L
    }
}
