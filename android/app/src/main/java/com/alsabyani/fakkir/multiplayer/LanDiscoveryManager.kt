package com.alsabyani.fakkir.multiplayer

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.InetAddress
import java.net.NetworkInterface
import java.util.concurrent.atomic.AtomicBoolean

data class DiscoveredHost(
    val hostName: String,
    val ipAddress: String,
    val port: Int,
    val via: String
)

class LanDiscoveryManager(private val context: Context) {

    private var nsdManager: NsdManager? = null
    private var registrationListener: NsdManager.RegistrationListener? = null
    private var discoveryListener: NsdManager.DiscoveryListener? = null
    private val udpRunning = AtomicBoolean(false)
    private var udpSocket: DatagramSocket? = null

    fun localIpv4Addresses(): List<String> {
        val results = mutableListOf<String>()
        try {
            val interfaces = NetworkInterface.getNetworkInterfaces()
            while (interfaces.hasMoreElements()) {
                val iface = interfaces.nextElement()
                if (!iface.isUp || iface.isLoopback) continue
                val addrs = iface.inetAddresses
                while (addrs.hasMoreElements()) {
                    val addr = addrs.nextElement()
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        results.add(addr.hostAddress ?: continue)
                    }
                }
            }
        } catch (_: Exception) {
        }
        return results
    }

    fun registerHost(roomTitle: String, tcpPort: Int = LanCodec.DEFAULT_TCP_PORT) {
        unregisterHost()
        try {
            val manager = context.getSystemService(Context.NSD_SERVICE) as? NsdManager ?: return
            nsdManager = manager
            val info = NsdServiceInfo().apply {
                serviceName = "Fakkir_${roomTitle.take(14)}"
                serviceType = LanCodec.NSD_SERVICE_TYPE
                port = tcpPort
            }
            val listener = object : NsdManager.RegistrationListener {
                override fun onServiceRegistered(serviceInfo: NsdServiceInfo) {}
                override fun onRegistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {}
                override fun onServiceUnregistered(serviceInfo: NsdServiceInfo) {}
                override fun onUnregistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {}
            }
            registrationListener = listener
            manager.registerService(info, NsdManager.PROTOCOL_DNS_SD, listener)
        } catch (_: Exception) {
        }
    }

    suspend fun startUdpBeaconResponder(roomTitle: String, tcpPort: Int = LanCodec.DEFAULT_TCP_PORT) = withContext(Dispatchers.IO) {
        stopUdp()
        udpRunning.set(true)
        try {
            val socket = DatagramSocket(LanCodec.DEFAULT_UDP_PORT).apply {
                broadcast = true
                reuseAddress = true
                soTimeout = 1200
            }
            udpSocket = socket
            val buf = ByteArray(256)
            while (udpRunning.get()) {
                try {
                    val packet = DatagramPacket(buf, buf.size)
                    socket.receive(packet)
                    val msg = String(packet.data, 0, packet.length, Charsets.UTF_8)
                    if (msg.startsWith("FAKKIR_DISCOVER")) {
                        val reply = "FAKKIR_HOST|$tcpPort|$roomTitle".toByteArray(Charsets.UTF_8)
                        socket.send(DatagramPacket(reply, reply.size, packet.address, packet.port))
                    }
                } catch (_: Exception) {
                    // Timeout or interrupted loop tick
                }
            }
        } catch (_: Exception) {
        }
    }

    fun startNsdDiscovery(onFound: (DiscoveredHost) -> Unit) {
        stopDiscovery()
        try {
            val manager = context.getSystemService(Context.NSD_SERVICE) as? NsdManager ?: return
            nsdManager = manager
            val listener = object : NsdManager.DiscoveryListener {
                override fun onDiscoveryStarted(regType: String) {}
                override fun onServiceFound(service: NsdServiceInfo) {
                    if (service.serviceType.contains("_fakkir")) {
                        manager.resolveService(service, object : NsdManager.ResolveListener {
                            override fun onResolveFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {}
                            override fun onServiceResolved(serviceInfo: NsdServiceInfo) {
                                val hostIp = serviceInfo.host?.hostAddress ?: return
                                onFound(DiscoveredHost(serviceInfo.serviceName, hostIp, serviceInfo.port, "NSD"))
                            }
                        })
                    }
                }
                override fun onServiceLost(service: NsdServiceInfo) {}
                override fun onDiscoveryStopped(serviceType: String) {}
                override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {}
                override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {}
            }
            discoveryListener = listener
            manager.discoverServices(LanCodec.NSD_SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, listener)
        } catch (_: Exception) {
        }
    }

    suspend fun probeUdpHosts(timeoutMs: Int = 1800): List<DiscoveredHost> = withContext(Dispatchers.IO) {
        val found = mutableListOf<DiscoveredHost>()
        var socket: DatagramSocket? = null
        try {
            socket = DatagramSocket().apply {
                broadcast = true
                soTimeout = timeoutMs
            }
            val payload = "FAKKIR_DISCOVER".toByteArray(Charsets.UTF_8)
            val targets = listOf("255.255.255.255", "192.168.43.255", "192.168.49.255", "192.168.137.255", "192.168.1.255")
            for (t in targets) {
                try {
                    socket.send(DatagramPacket(payload, payload.size, InetAddress.getByName(t), LanCodec.DEFAULT_UDP_PORT))
                } catch (_: Exception) {}
            }
            val buf = ByteArray(256)
            val deadline = System.currentTimeMillis() + timeoutMs
            while (System.currentTimeMillis() < deadline) {
                try {
                    val packet = DatagramPacket(buf, buf.size)
                    socket.receive(packet)
                    val text = String(packet.data, 0, packet.length, Charsets.UTF_8)
                    if (text.startsWith("FAKKIR_HOST|")) {
                        val parts = text.split("|")
                        val port = parts.getOrNull(1)?.toIntOrNull() ?: LanCodec.DEFAULT_TCP_PORT
                        val name = parts.getOrNull(2) ?: "غرفة فَكِّر"
                        val ip = packet.address.hostAddress ?: continue
                        if (found.none { it.ipAddress == ip }) {
                            found.add(DiscoveredHost(name, ip, port, "UDP"))
                        }
                    }
                } catch (_: Exception) {
                    break
                }
            }
        } catch (_: Exception) {
        } finally {
            socket?.close()
        }
        found
    }

    fun unregisterHost() {
        try {
            registrationListener?.let { nsdManager?.unregisterService(it) }
        } catch (_: Exception) {}
        registrationListener = null
    }

    fun stopDiscovery() {
        try {
            discoveryListener?.let { nsdManager?.stopServiceDiscovery(it) }
        } catch (_: Exception) {}
        discoveryListener = null
    }

    fun stopUdp() {
        udpRunning.set(false)
        try {
            udpSocket?.close()
        } catch (_: Exception) {}
        udpSocket = null
    }

    fun releaseAll() {
        unregisterHost()
        stopDiscovery()
        stopUdp()
    }
}
