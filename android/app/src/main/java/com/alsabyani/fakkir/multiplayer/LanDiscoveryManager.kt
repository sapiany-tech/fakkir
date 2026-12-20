package com.alsabyani.fakkir.multiplayer

import android.content.Context
import android.net.ConnectivityManager
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.Socket
import java.util.concurrent.atomic.AtomicBoolean

data class DiscoveredHost(
    val hostName: String,
    val ipAddress: String,
    val port: Int,
    val via: String,
    val avatarId: String = "avatar_3d_explorer"
)

/**
 * Multi-layer zero-typing Hotspot / LAN discovery engineered for Android 8–15:
 *
 * 1. Instant Gateway TCP Probe (`LinkProperties` default route + `WifiManager.dhcpInfo.gateway`):
 *    On a phone Hotspot, the guest's gateway IS the host — discovers the room in ~50ms even if UDP/multicast is blocked!
 * 2. Real-subnet UDP Broadcast & Periodic Host Beacon (port 45455):
 *    Computes actual interface broadcast addresses instead of guessing only hardcoded subnets.
 * 3. Safe NSD / mDNS with `MulticastLock` and serialized `resolveService` (fixes `FAILURE_ALREADY_ACTIVE` crashes).
 * 4. Bounded parallel `/24` LAN TCP Probe fallback for strict Wi-Fi routers with AP multicast filtering.
 */
class LanDiscoveryManager(private val context: Context) {

    private var nsdManager: NsdManager? = null
    private var registrationListener: NsdManager.RegistrationListener? = null
    private var discoveryListener: NsdManager.DiscoveryListener? = null
    private var multicastLock: WifiManager.MulticastLock? = null
    private val nsdResolving = AtomicBoolean(false)
    private val udpResponderRunning = AtomicBoolean(false)
    private var udpResponderSocket: DatagramSocket? = null

    fun localIpv4Addresses(): List<String> {
        val results = linkedSetOf<String>()
        try {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return emptyList()
            while (interfaces.hasMoreElements()) {
                val iface = interfaces.nextElement()
                if (!iface.isUp || iface.isLoopback) continue
                val addrs = iface.inetAddresses
                while (addrs.hasMoreElements()) {
                    val addr = addrs.nextElement()
                    if (addr is Inet4Address && !addr.isLoopbackAddress && !addr.isLinkLocalAddress) {
                        addr.hostAddress?.let { results.add(it) }
                    }
                }
            }
        } catch (_: Exception) {
        }
        return results.toList()
    }

    private fun subnetBroadcastAddresses(): List<String> {
        val targets = linkedSetOf("255.255.255.255")
        try {
            val interfaces = NetworkInterface.getNetworkInterfaces()
            while (interfaces != null && interfaces.hasMoreElements()) {
                val iface = interfaces.nextElement()
                if (!iface.isUp || iface.isLoopback) continue
                for (ifAddr in iface.interfaceAddresses) {
                    val bcast = ifAddr.broadcast
                    if (bcast is Inet4Address && !bcast.isLoopbackAddress) {
                        bcast.hostAddress?.let { targets.add(it) }
                    }
                }
            }
        } catch (_: Exception) {
        }
        targets.addAll(listOf("192.168.43.255", "192.168.49.255", "192.168.137.255", "172.20.10.15"))
        return targets.toList()
    }

    @Suppress("DEPRECATION")
    private fun candidateHotspotHostIps(): List<String> {
        val candidates = linkedSetOf<String>()
        val myIps = localIpv4Addresses().toSet()

        // 1. Modern Android ConnectivityManager default route gateway (exact Hotspot Host IP!)
        try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            val linkProps = cm?.getLinkProperties(cm.activeNetwork)
            linkProps?.routes?.forEach { route ->
                val gw = route.gateway
                if (route.isDefaultRoute && gw is Inet4Address && !gw.isLoopbackAddress && !gw.isAnyLocalAddress) {
                    gw.hostAddress?.let { candidates.add(it) }
                }
            }
        } catch (_: Exception) {
        }

        // 2. WifiManager DHCP gateway fallback
        try {
            val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            val gwInt = wm?.dhcpInfo?.gateway ?: 0
            if (gwInt != 0) {
                val gwIp = String.format(
                    "%d.%d.%d.%d",
                    gwInt and 0xFF,
                    gwInt shr 8 and 0xFF,
                    gwInt shr 16 and 0xFF,
                    gwInt shr 24 and 0xFF
                )
                if (gwIp != "0.0.0.0") candidates.add(gwIp)
            }
        } catch (_: Exception) {
        }

        // 3. Common Hotspot host defaults across Android/Windows/iOS
        candidates.addAll(listOf("192.168.43.1", "192.168.49.1", "192.168.137.1", "172.20.10.1"))

        // 4. Add .1 of each active local /24 subnet (e.g., Samsung/Xiaomi dynamic hotspot prefixes)
        for (ip in myIps) {
            val parts = ip.split(".")
            if (parts.size == 4) {
                candidates.add("${parts[0]}.${parts[1]}.${parts[2]}.1")
            }
        }

        return candidates.filter { it !in myIps }
    }

    private fun acquireMulticastLock() {
        try {
            if (multicastLock == null) {
                val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
                multicastLock = wm?.createMulticastLock("fakkir_lan_discovery")?.apply {
                    setReferenceCounted(false)
                }
            }
            if (multicastLock?.isHeld == false) {
                multicastLock?.acquire()
            }
        } catch (_: Exception) {
        }
    }

    private fun releaseMulticastLock() {
        try {
            if (multicastLock?.isHeld == true) {
                multicastLock?.release()
            }
        } catch (_: Exception) {
        }
    }

    fun registerHost(roomTitle: String, tcpPort: Int = LanCodec.DEFAULT_TCP_PORT) {
        unregisterHost()
        acquireMulticastLock()
        try {
            val manager = context.getSystemService(Context.NSD_SERVICE) as? NsdManager ?: return
            nsdManager = manager
            val info = NsdServiceInfo().apply {
                serviceName = "Fakkir_${roomTitle.take(12).replace(" ", "_")}"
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

    /**
     * Runs on the Host while the lobby is open:
     * - Responds immediately to `FAKKIR_DISCOVER` UDP requests.
     * - Proactively broadcasts its presence every 1.4s so guests auto-discover without tapping anything.
     */
    suspend fun startUdpBeaconResponder(
        roomTitle: String,
        avatarId: String = "avatar_3d_explorer",
        tcpPort: Int = LanCodec.DEFAULT_TCP_PORT
    ) = withContext(Dispatchers.IO) {
        stopUdp()
        acquireMulticastLock()
        udpResponderRunning.set(true)
        try {
            val socket = DatagramSocket(null).apply {
                reuseAddress = true
                broadcast = true
                soTimeout = 1000
                bind(InetSocketAddress(LanCodec.DEFAULT_UDP_PORT))
            }
            udpResponderSocket = socket
            val beaconBytes = LanCodec.formatUdpBeacon(roomTitle, tcpPort, avatarId).toByteArray(Charsets.UTF_8)
            val buf = ByteArray(512)
            var lastBeaconAt = 0L

            while (isActive && udpResponderRunning.get() && !socket.isClosed) {
                val now = System.currentTimeMillis()
                if (now - lastBeaconAt >= 1400L) {
                    lastBeaconAt = now
                    for (target in subnetBroadcastAddresses()) {
                        try {
                            socket.send(
                                DatagramPacket(
                                    beaconBytes,
                                    beaconBytes.size,
                                    InetAddress.getByName(target),
                                    LanCodec.DEFAULT_UDP_PORT
                                )
                            )
                        } catch (_: Exception) {
                        }
                    }
                }
                try {
                    val packet = DatagramPacket(buf, buf.size)
                    socket.receive(packet)
                    val msg = String(packet.data, 0, packet.length, Charsets.UTF_8)
                    if (msg.startsWith(LanCodec.UDP_DISCOVER)) {
                        socket.send(
                            DatagramPacket(beaconBytes, beaconBytes.size, packet.address, packet.port)
                        )
                    }
                } catch (_: Exception) {
                    // Timeout tick for next proactive beacon
                }
            }
        } catch (_: Exception) {
        } finally {
            stopUdp()
        }
    }

    @Suppress("DEPRECATION")
    fun startNsdDiscovery(onFound: (DiscoveredHost) -> Unit) {
        stopDiscovery()
        acquireMulticastLock()
        try {
            val manager = context.getSystemService(Context.NSD_SERVICE) as? NsdManager ?: return
            nsdManager = manager
            val listener = object : NsdManager.DiscoveryListener {
                override fun onDiscoveryStarted(regType: String) {}
                override fun onServiceFound(service: NsdServiceInfo) {
                    if (!service.serviceType.contains("_fakkir")) return
                    if (!nsdResolving.compareAndSet(false, true)) return
                    try {
                        manager.resolveService(service, object : NsdManager.ResolveListener {
                            override fun onResolveFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {
                                nsdResolving.set(false)
                            }
                            override fun onServiceResolved(serviceInfo: NsdServiceInfo) {
                                nsdResolving.set(false)
                                val hostIp = serviceInfo.host?.hostAddress ?: return
                                val displayName = serviceInfo.serviceName
                                    .removePrefix("Fakkir_")
                                    .replace("_", " ")
                                    .ifBlank { "غرفة فَكِّر" }
                                onFound(DiscoveredHost(displayName, hostIp, serviceInfo.port, "NSD"))
                            }
                        })
                    } catch (_: Exception) {
                        nsdResolving.set(false)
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

    /**
     * Fast, zero-typing discovery pipeline:
     * 1. Probe Hotspot gateway & common host IPs via TCP (instant on Android Hotspot!).
     * 2. Send UDP `FAKKIR_DISCOVER` to real subnet broadcast addresses & listen for beacons.
     * 3. If still empty, run bounded parallel `/24` TCP probe fallback (handles strict Wi-Fi routers).
     */
    suspend fun discoverHostsComprehensive(
        tcpPort: Int = LanCodec.DEFAULT_TCP_PORT,
        onProgressFound: (DiscoveredHost) -> Unit = {}
    ): List<DiscoveredHost> = withContext(Dispatchers.IO) {
        acquireMulticastLock()
        val found = linkedMapOf<String, DiscoveredHost>()
        val myIps = localIpv4Addresses().toSet()

        fun register(host: DiscoveredHost) {
            if (host.ipAddress in myIps) return
            if (!found.containsKey(host.ipAddress)) {
                found[host.ipAddress] = host
                onProgressFound(host)
            }
        }

        // Step 1: Instant parallel TCP probe against Hotspot Gateway + defaults
        coroutineScope {
            candidateHotspotHostIps().map { ip ->
                async {
                    probeSingleTcpHost(ip, tcpPort, timeoutMs = 450, via = "Hotspot")?.let { register(it) }
                }
            }.awaitAll()
        }

        // Step 2: UDP discover broadcast across real subnet broadcast addresses
        val udpHits = probeUdpHosts(timeoutMs = 1100)
        udpHits.forEach { register(it) }

        // Step 3: If nothing found yet, run bounded parallel /24 TCP scan on the active local subnet
        if (found.isEmpty()) {
            val subnetPrefix = myIps.firstOrNull()?.substringBeforeLast('.')
            if (!subnetPrefix.isNullOrBlank()) {
                val semaphore = Semaphore(24)
                coroutineScope {
                    (1..254).map { octet ->
                        val ip = "$subnetPrefix.$octet"
                        async {
                            if (ip !in myIps) {
                                semaphore.withPermit {
                                    probeSingleTcpHost(ip, tcpPort, timeoutMs = 260, via = "Wi-Fi")?.let { register(it) }
                                }
                            }
                        }
                    }.awaitAll()
                }
            }
        }

        found.values.toList()
    }

    private fun probeSingleTcpHost(ip: String, port: Int, timeoutMs: Int, via: String): DiscoveredHost? {
        val socket = Socket()
        return try {
            socket.connect(InetSocketAddress(ip, port), timeoutMs)
            socket.soTimeout = 700
            val out = BufferedWriter(OutputStreamWriter(socket.getOutputStream(), Charsets.UTF_8))
            val reader = BufferedReader(InputStreamReader(socket.getInputStream(), Charsets.UTF_8))
            out.write(LanCodec.PROBE_REQUEST)
            out.newLine()
            out.flush()
            val reply = reader.readLine() ?: return null
            val parsed = LanCodec.parseProbeReply(reply) ?: return null
            DiscoveredHost(
                hostName = parsed.second,
                ipAddress = ip,
                port = parsed.first,
                via = via,
                avatarId = parsed.third
            )
        } catch (_: Exception) {
            null
        } finally {
            runCatching { socket.close() }
        }
    }

    suspend fun probeUdpHosts(timeoutMs: Int = 1200): List<DiscoveredHost> = withContext(Dispatchers.IO) {
        val found = linkedMapOf<String, DiscoveredHost>()
        val myIps = localIpv4Addresses().toSet()
        var socket: DatagramSocket? = null
        try {
            socket = DatagramSocket().apply {
                broadcast = true
                reuseAddress = true
                soTimeout = 350
            }
            val payload = LanCodec.UDP_DISCOVER.toByteArray(Charsets.UTF_8)
            for (target in subnetBroadcastAddresses()) {
                try {
                    socket.send(
                        DatagramPacket(payload, payload.size, InetAddress.getByName(target), LanCodec.DEFAULT_UDP_PORT)
                    )
                } catch (_: Exception) {
                }
            }
            val buf = ByteArray(512)
            val deadline = System.currentTimeMillis() + timeoutMs
            while (System.currentTimeMillis() < deadline) {
                try {
                    val packet = DatagramPacket(buf, buf.size)
                    socket.receive(packet)
                    val text = String(packet.data, 0, packet.length, Charsets.UTF_8)
                    val parsed = LanCodec.parseUdpBeacon(text) ?: continue
                    val ip = packet.address.hostAddress ?: continue
                    if (ip !in myIps && !found.containsKey(ip)) {
                        found[ip] = DiscoveredHost(
                            hostName = parsed.second,
                            ipAddress = ip,
                            port = parsed.first,
                            via = "UDP",
                            avatarId = parsed.third
                        )
                    }
                } catch (_: Exception) {
                    // Timeout slice — continue until deadline
                    delay(10)
                }
            }
        } catch (_: Exception) {
        } finally {
            runCatching { socket?.close() }
        }
        found.values.toList()
    }

    fun unregisterHost() {
        try {
            registrationListener?.let { nsdManager?.unregisterService(it) }
        } catch (_: Exception) {
        }
        registrationListener = null
    }

    fun stopDiscovery() {
        nsdResolving.set(false)
        try {
            discoveryListener?.let { nsdManager?.stopServiceDiscovery(it) }
        } catch (_: Exception) {
        }
        discoveryListener = null
    }

    fun stopUdp() {
        udpResponderRunning.set(false)
        try {
            udpResponderSocket?.close()
        } catch (_: Exception) {
        }
        udpResponderSocket = null
    }

    fun releaseAll() {
        unregisterHost()
        stopDiscovery()
        stopUdp()
        releaseMulticastLock()
    }
}
