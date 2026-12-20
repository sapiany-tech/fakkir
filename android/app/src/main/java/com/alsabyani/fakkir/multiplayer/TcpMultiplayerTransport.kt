package com.alsabyani.fakkir.multiplayer

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
    HOSTING_WAITING("الغرفة جاهزة — بانتظار الصديق"),
    CONNECTING("جارٍ الاتصال بالمضيف..."),
    CONNECTED("متصل بنجاح"),
    RECONNECTING("انقطع الاتصال — جارٍ إعادة المحاولة (20 ثانية)"),
    ERROR("تعذر الاتصال")
}

class TcpMultiplayerTransport(
    private val onMessageReceived: (LanMessage) -> Unit
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var serverSocket: ServerSocket? = null
    private var activeSocket: Socket? = null
    private var writer: BufferedWriter? = null
    private var readerJob: Job? = null
    private var lastHostIp: String? = null
    private var lastPort: Int = LanCodec.DEFAULT_TCP_PORT
    private var isHostRole: Boolean = false
    private var localPlayerName: String = "لاعب"
    private var currentMatchId: String = ""

    private val _status = MutableStateFlow(ConnectionStatus.IDLE)
    val status: StateFlow<ConnectionStatus> = _status.asStateFlow()

    private val _statusDetail = MutableStateFlow("")
    val statusDetail: StateFlow<String> = _statusDetail.asStateFlow()

    fun startHost(hostName: String, port: Int = LanCodec.DEFAULT_TCP_PORT) {
        close()
        isHostRole = true
        localPlayerName = hostName
        _status.value = ConnectionStatus.HOSTING_WAITING
        _statusDetail.value = "بانتظار انضمام اللاعب الثاني على المنفذ $port"

        readerJob = scope.launch {
            try {
                val server = ServerSocket().apply {
                    reuseAddress = true
                    bind(InetSocketAddress(port))
                }
                serverSocket = server
                while (!server.isClosed) {
                    val client = server.accept()
                    attachSocket(client)
                    _status.value = ConnectionStatus.CONNECTED
                    _statusDetail.value = "تم اتصال الخصم (${client.inetAddress?.hostAddress ?: "LAN"})"
                    listenLoop(client)
                    if (!server.isClosed) {
                        _status.value = ConnectionStatus.RECONNECTING
                        _statusDetail.value = "فقدنا الاتصال مؤقتاً — بانتظار عودة الخصم..."
                    }
                }
            } catch (e: Exception) {
                if (_status.value != ConnectionStatus.IDLE) {
                    _status.value = ConnectionStatus.ERROR
                    _statusDetail.value = "خطأ في الخادم المحلي: ${e.message ?: "غير معروف"}"
                }
            }
        }
    }

    fun connectToHost(hostIp: String, guestName: String, matchId: String = "", port: Int = LanCodec.DEFAULT_TCP_PORT) {
        close()
        isHostRole = false
        lastHostIp = hostIp.trim()
        lastPort = port
        localPlayerName = guestName
        currentMatchId = matchId
        _status.value = ConnectionStatus.CONNECTING
        _statusDetail.value = "الاتصال بالعنوان $hostIp:$port"

        readerJob = scope.launch {
            val connected = attemptClientConnect(hostIp.trim(), port)
            if (!connected) {
                _status.value = ConnectionStatus.ERROR
                _statusDetail.value = "تعذر الوصول إلى المضيف. تأكد من الاتصال بنقطة Hotspot وإدخال IP صحيح."
            }
        }
    }

    private suspend fun attemptClientConnect(hostIp: String, port: Int): Boolean {
        return try {
            val socket = Socket()
            socket.connect(InetSocketAddress(hostIp, port), 5000)
            attachSocket(socket)
            _status.value = ConnectionStatus.CONNECTED
            _statusDetail.value = "متصل بالمضيف $hostIp"
            send(
                LanMessage(
                    kind = if (currentMatchId.isNotEmpty()) "RECONNECT" else "HELLO",
                    matchId = currentMatchId,
                    senderName = localPlayerName
                )
            )
            listenLoop(socket)
            attemptReconnectGraceWindow()
            true
        } catch (_: Exception) {
            false
        }
    }

    private suspend fun attemptReconnectGraceWindow() {
        val ip = lastHostIp ?: return
        if (isHostRole || _status.value == ConnectionStatus.IDLE) return
        _status.value = ConnectionStatus.RECONNECTING
        val deadline = System.currentTimeMillis() + 20_000L
        while (System.currentTimeMillis() < deadline && _status.value == ConnectionStatus.RECONNECTING) {
            delay(2000L)
            try {
                val socket = Socket()
                socket.connect(InetSocketAddress(ip, lastPort), 3000)
                attachSocket(socket)
                _status.value = ConnectionStatus.CONNECTED
                _statusDetail.value = "تمت إعادة الاتصال بالمباراة!"
                send(LanMessage(kind = "RECONNECT", matchId = currentMatchId, senderName = localPlayerName))
                listenLoop(socket)
                return
            } catch (_: Exception) {
                // Retry within 20s grace window
            }
        }
        if (_status.value == ConnectionStatus.RECONNECTING) {
            _status.value = ConnectionStatus.ERROR
            _statusDetail.value = "انتهت مهلة إعادة الاتصال (20 ثانية). احتُفظ بنتائج الجولات المكتملة."
        }
    }

    fun updateMatchId(matchId: String) {
        currentMatchId = matchId
    }

    private fun attachSocket(socket: Socket) {
        try { activeSocket?.close() } catch (_: Exception) {}
        socket.tcpNoDelay = true
        activeSocket = socket
        writer = BufferedWriter(OutputStreamWriter(socket.getOutputStream(), Charsets.UTF_8))
    }

    private suspend fun listenLoop(socket: Socket) {
        try {
            val reader = BufferedReader(InputStreamReader(socket.getInputStream(), Charsets.UTF_8))
            while (!socket.isClosed) {
                val line = reader.readLine() ?: break
                val msg = LanCodec.decode(line) ?: continue
                if (msg.kind == "PING") {
                    send(LanMessage(kind = "PONG", matchId = msg.matchId))
                } else {
                    withContext(Dispatchers.Main) {
                        onMessageReceived(msg)
                    }
                }
            }
        } catch (_: Exception) {
        }
    }

    fun send(message: LanMessage) {
        scope.launch {
            try {
                val out = writer ?: return@launch
                synchronized(out) {
                    out.write(LanCodec.encode(message))
                    out.newLine()
                    out.flush()
                }
            } catch (_: Exception) {
            }
        }
    }

    fun close() {
        _status.value = ConnectionStatus.IDLE
        _statusDetail.value = ""
        readerJob?.cancel()
        readerJob = null
        try { activeSocket?.close() } catch (_: Exception) {}
        try { serverSocket?.close() } catch (_: Exception) {}
        activeSocket = null
        serverSocket = null
        writer = null
    }
}
