package com.alsabyani.fakkir.multiplayer

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket

enum class ConnectionStatus(val labelAr: String) {
    IDLE("غير متصل"),
    HOSTING_WAITING("الغرفة جاهزة — بانتظار صديقك"),
    CONNECTING("جارٍ الاتصال بالغرفة..."),
    CONNECTED("متصل بنجاح!"),
    RECONNECTING("انقطع الاتصال مؤقتاً — جارٍ إعادة الربط..."),
    ERROR("تعذر الاتصال")
}

/**
 * Crash-proof, FIFO-ordered TCP transport for offline Hotspot/LAN duels.
 *
 * Key guarantees:
 * 1. Probe sockets (`FAKKIR_PROBE`) reply with the host room info and close WITHOUT disturbing active players.
 * 2. Outgoing packets pass through a single FIFO Channel writer coroutine (zero concurrent write corruption).
 * 3. Periodic PING keepalives prevent Android Wi-Fi power saving from killing idle lobby sockets.
 * 4. Every callback onto Dispatchers.Main is guarded against exceptions so malformed traffic never exits the app.
 */
class TcpMultiplayerTransport(
    private val onMessageReceived: (LanMessage) -> Unit
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val socketLock = Any()

    @Volatile private var serverSocket: ServerSocket? = null
    @Volatile private var activeSocket: Socket? = null
    @Volatile private var activeWriter: BufferedWriter? = null
    @Volatile private var sessionToken: Long = 0L

    private var outgoingChannel = Channel<LanMessage>(Channel.UNLIMITED)
    private var acceptJob: Job? = null
    private var writerJob: Job? = null
    private var keepAliveJob: Job? = null
    private var clientJob: Job? = null

    @Volatile private var lastHostIp: String? = null
    @Volatile private var lastPort: Int = LanCodec.DEFAULT_TCP_PORT
    @Volatile private var isHostRole: Boolean = false
    @Volatile private var localPlayerName: String = "لاعب"
    @Volatile private var localAvatarId: String = "avatar_3d_explorer"
    @Volatile private var currentMatchId: String = ""

    private val _status = MutableStateFlow(ConnectionStatus.IDLE)
    val status: StateFlow<ConnectionStatus> = _status.asStateFlow()

    private val _statusDetail = MutableStateFlow("")
    val statusDetail: StateFlow<String> = _statusDetail.asStateFlow()

    fun startHost(
        hostName: String,
        avatarId: String = "avatar_3d_explorer",
        port: Int = LanCodec.DEFAULT_TCP_PORT
    ) {
        close()
        val mySession = sessionToken
        isHostRole = true
        localPlayerName = hostName.trim().ifEmpty { "المضيف" }
        localAvatarId = avatarId.ifEmpty { "avatar_3d_explorer" }
        _status.value = ConnectionStatus.HOSTING_WAITING
        _statusDetail.value = "اطلب من صديقك الاتصال بالشبكة وسيظهر اسمك عنده تلقائياً"

        acceptJob = scope.launch {
            var server: ServerSocket? = null
            try {
                server = ServerSocket().apply {
                    reuseAddress = true
                    bind(InetSocketAddress(port))
                }
                synchronized(socketLock) {
                    if (sessionToken != mySession) {
                        runCatching { server.close() }
                        return@launch
                    }
                    serverSocket = server
                }

                while (isActive && sessionToken == mySession && !server.isClosed) {
                    val incoming = try {
                        server.accept()
                    } catch (_: Exception) {
                        break
                    }
                    // Handle handshake & discovery probes on an isolated coroutine so probes NEVER disrupt players
                    launch {
                        handleIncomingClient(incoming, mySession, port)
                    }
                }
            } catch (e: Exception) {
                if (sessionToken == mySession && _status.value != ConnectionStatus.IDLE) {
                    _status.value = ConnectionStatus.ERROR
                    _statusDetail.value = "تعذر فتح الغرفة المحلية (${e.message ?: "المنفذ مشغول"})"
                }
            } finally {
                runCatching { server?.close() }
            }
        }
    }

    private suspend fun handleIncomingClient(client: Socket, mySession: Long, port: Int) {
        try {
            client.tcpNoDelay = true
            client.soTimeout = 4500
            val reader = BufferedReader(InputStreamReader(client.getInputStream(), Charsets.UTF_8))
            val out = BufferedWriter(OutputStreamWriter(client.getOutputStream(), Charsets.UTF_8))
            val firstLine = reader.readLine()

            if (firstLine == null) {
                runCatching { client.close() }
                return
            }

            // Lightweight auto-discovery probe — reply with room name & avatar and close cleanly!
            if (firstLine.trim() == LanCodec.PROBE_REQUEST) {
                out.write(LanCodec.formatProbeReply(localPlayerName, port, localAvatarId))
                out.newLine()
                out.flush()
                runCatching { client.close() }
                return
            }

            val helloMsg = LanCodec.decode(firstLine)
            if (helloMsg == null || (helloMsg.kind != "HELLO" && helloMsg.kind != "RECONNECT")) {
                runCatching { client.close() }
                return
            }

            if (sessionToken != mySession) {
                runCatching { client.close() }
                return
            }

            // Real player connected! Switch read timeout to generous heartbeat window
            client.soTimeout = 25_000
            attachSocket(client, out, mySession)
            _status.value = ConnectionStatus.CONNECTED
            val friendLabel = helloMsg.senderName.trim().ifEmpty { "صديقك" }
            _statusDetail.value = "انضم $friendLabel بنجاح! يمكنك بدء التحدي الآن."

            deliverMessageSafely(helloMsg)

            // Wait for messages on this socket until closed or replaced
            listenLoop(client, reader, mySession)

            // Only move to RECONNECTING if this exact socket is still the active one
            val stillActive = synchronized(socketLock) { activeSocket === client }
            if (stillActive && sessionToken == mySession && _status.value != ConnectionStatus.IDLE) {
                synchronized(socketLock) {
                    activeSocket = null
                    activeWriter = null
                }
                stopWriterAndKeepAlive()
                _status.value = ConnectionStatus.HOSTING_WAITING
                _statusDetail.value = "غادر الصديق — الغرفة لا تزال مفتوحة للانضمام مجدداً"
            }
        } catch (_: Exception) {
            runCatching { client.close() }
        }
    }

    fun connectToHost(
        hostIp: String,
        guestName: String,
        avatarId: String = "avatar_3d_explorer",
        matchId: String = "",
        port: Int = LanCodec.DEFAULT_TCP_PORT
    ) {
        close()
        val mySession = sessionToken
        val cleanIp = hostIp.trim()
        isHostRole = false
        lastHostIp = cleanIp
        lastPort = port
        localPlayerName = guestName.trim().ifEmpty { "صديق" }
        localAvatarId = avatarId.ifEmpty { "avatar_3d_explorer" }
        currentMatchId = matchId
        _status.value = ConnectionStatus.CONNECTING
        _statusDetail.value = "جارٍ الانضمام إلى غرفة صديقك..."

        clientJob = scope.launch {
            val connected = attemptClientConnect(cleanIp, port, mySession)
            if (!connected && sessionToken == mySession && _status.value != ConnectionStatus.IDLE) {
                _status.value = ConnectionStatus.ERROR
                _statusDetail.value = "تعذر الوصول للغرفة. تأكد أنكما على نفس الشبكة وأن صديقك ضغط «إنشاء غرفة»."
            }
        }
    }

    private suspend fun attemptClientConnect(hostIp: String, port: Int, mySession: Long): Boolean {
        val socket = Socket()
        return try {
            socket.connect(InetSocketAddress(hostIp, port), 5000)
            socket.tcpNoDelay = true
            socket.soTimeout = 25_000
            if (sessionToken != mySession) {
                runCatching { socket.close() }
                return false
            }
            val reader = BufferedReader(InputStreamReader(socket.getInputStream(), Charsets.UTF_8))
            val out = BufferedWriter(OutputStreamWriter(socket.getOutputStream(), Charsets.UTF_8))

            attachSocket(socket, out, mySession)
            _status.value = ConnectionStatus.CONNECTED
            _statusDetail.value = "تم الاتصال! بانتظار بدء المباراة..."

            send(
                LanMessage(
                    kind = if (currentMatchId.isNotEmpty()) "RECONNECT" else "HELLO",
                    matchId = currentMatchId,
                    senderName = localPlayerName,
                    senderAvatarId = localAvatarId
                )
            )

            listenLoop(socket, reader, mySession)

            if (sessionToken == mySession && _status.value != ConnectionStatus.IDLE) {
                attemptReconnectGraceWindow(mySession)
            }
            true
        } catch (_: Exception) {
            runCatching { socket.close() }
            false
        }
    }

    private suspend fun attemptReconnectGraceWindow(mySession: Long) {
        val ip = lastHostIp ?: return
        if (isHostRole || sessionToken != mySession || _status.value == ConnectionStatus.IDLE) return

        stopWriterAndKeepAlive()
        _status.value = ConnectionStatus.RECONNECTING
        _statusDetail.value = "انقطع الاتصال مؤقتاً — نحاول إعادة الربط تلقائياً..."
        val deadline = System.currentTimeMillis() + 20_000L

        while (
            System.currentTimeMillis() < deadline &&
            sessionToken == mySession &&
            _status.value == ConnectionStatus.RECONNECTING
        ) {
            delay(1800L)
            val retrySocket = Socket()
            try {
                retrySocket.connect(InetSocketAddress(ip, lastPort), 2800)
                retrySocket.tcpNoDelay = true
                retrySocket.soTimeout = 25_000
                val reader = BufferedReader(InputStreamReader(retrySocket.getInputStream(), Charsets.UTF_8))
                val out = BufferedWriter(OutputStreamWriter(retrySocket.getOutputStream(), Charsets.UTF_8))
                attachSocket(retrySocket, out, mySession)
                _status.value = ConnectionStatus.CONNECTED
                _statusDetail.value = "تمت إعادة الاتصال بنجاح!"
                send(
                    LanMessage(
                        kind = "RECONNECT",
                        matchId = currentMatchId,
                        senderName = localPlayerName,
                        senderAvatarId = localAvatarId
                    )
                )
                listenLoop(retrySocket, reader, mySession)
                if (sessionToken != mySession || _status.value == ConnectionStatus.IDLE) return
            } catch (_: Exception) {
                runCatching { retrySocket.close() }
            }
        }

        if (sessionToken == mySession && _status.value == ConnectionStatus.RECONNECTING) {
            _status.value = ConnectionStatus.ERROR
            _statusDetail.value = "انتهت مهلة إعادة الاتصال. اضغط بحث للانضمام مجدداً."
        }
    }

    fun updateMatchId(matchId: String) {
        currentMatchId = matchId
    }

    private fun attachSocket(socket: Socket, writer: BufferedWriter, mySession: Long) {
        stopWriterAndKeepAlive()
        synchronized(socketLock) {
            val prev = activeSocket
            if (prev !== socket) runCatching { prev?.close() }
            activeSocket = socket
            activeWriter = writer
            outgoingChannel = Channel(Channel.UNLIMITED)
        }
        val channelRef = outgoingChannel
        writerJob = scope.launch {
            try {
                for (msg in channelRef) {
                    if (sessionToken != mySession) break
                    val encoded = try {
                        LanCodec.encode(msg)
                    } catch (_: Exception) {
                        continue
                    }
                    try {
                        val out = synchronized(socketLock) { activeWriter } ?: break
                        out.write(encoded)
                        out.newLine()
                        out.flush()
                    } catch (_: Exception) {
                        runCatching { socket.close() }
                        break
                    }
                }
            } catch (_: Exception) {
            }
        }
        keepAliveJob = scope.launch {
            while (isActive && sessionToken == mySession) {
                delay(5000L)
                if (_status.value == ConnectionStatus.CONNECTED) {
                    outgoingChannel.trySend(LanMessage(kind = "PING", matchId = currentMatchId))
                }
            }
        }
    }

    private fun stopWriterAndKeepAlive() {
        writerJob?.cancel()
        writerJob = null
        keepAliveJob?.cancel()
        keepAliveJob = null
        runCatching { outgoingChannel.close() }
    }

    private suspend fun listenLoop(socket: Socket, reader: BufferedReader, mySession: Long) {
        try {
            while (sessionToken == mySession && !socket.isClosed) {
                val line = try {
                    reader.readLine()
                } catch (_: java.net.SocketTimeoutException) {
                    // Timeout waiting for traffic — send a ping and stay connected if peer responds
                    send(LanMessage(kind = "PING", matchId = currentMatchId))
                    continue
                } ?: break

                if (line.isBlank()) continue
                val msg = LanCodec.decode(line) ?: continue
                when (msg.kind) {
                    "PING" -> send(LanMessage(kind = "PONG", matchId = msg.matchId))
                    "PONG" -> Unit
                    "BYE" -> {
                        deliverMessageSafely(msg)
                        break
                    }
                    else -> deliverMessageSafely(msg)
                }
            }
        } catch (_: Exception) {
        }
    }

    private suspend fun deliverMessageSafely(msg: LanMessage) {
        try {
            withContext(Dispatchers.Main) {
                onMessageReceived(msg)
            }
        } catch (_: Exception) {
            // Never let a UI callback exception tear down the process
        }
    }

    fun send(message: LanMessage) {
        try {
            outgoingChannel.trySend(message)
        } catch (_: Exception) {
        }
    }

    fun close() {
        synchronized(socketLock) {
            sessionToken++
        }
        _status.value = ConnectionStatus.IDLE
        _statusDetail.value = ""
        stopWriterAndKeepAlive()
        acceptJob?.cancel()
        acceptJob = null
        clientJob?.cancel()
        clientJob = null
        synchronized(socketLock) {
            runCatching { activeSocket?.close() }
            runCatching { serverSocket?.close() }
            activeSocket = null
            serverSocket = null
            activeWriter = null
        }
    }
}
