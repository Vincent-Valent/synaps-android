package app.synaps.studio.service

import android.app.Notification
import android.app.PendingIntent
import android.content.Intent
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import app.synaps.studio.MainActivity
import app.synaps.studio.R
import app.synaps.studio.SynapsApp
import app.synaps.studio.data.FastFlagEngine
import app.synaps.studio.data.FastFlagEntry
import app.synaps.studio.data.SynapsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.io.BufferedReader
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStreamReader
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.nio.ByteBuffer
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

data class VpnProxySnapshot(
    val running: Boolean = false,
    val blockTelemetry: Boolean = true,
    val blockedQueries: Long = 0,
    val forwardedQueries: Long = 0,
    val proxyRequests: Long = 0,
    val localProxyPort: Int = 8888,
    val logs: List<String> = emptyList(),
)

class SynapsVpnService : VpnService() {

    private var tunFd: ParcelFileDescriptor? = null
    private var serverSocket: ServerSocket? = null
    private val active = AtomicBoolean(false)

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopProxyEngine()
            stopSelf()
            return START_NOT_STICKY
        }
        startForegroundCompat()
        if (active.compareAndSet(false, true)) {
            val repo = SynapsRepository(applicationContext)
            blockTelemetryFlag.set(repo.blockTelemetry)
            cachedClientSettingsJson = FastFlagEngine.toClientAppSettingsJson(repo.loadFlags(), true)
            isRunningState.set(true)
            startVpnLoop()
            startHttpProxyLoop()
        } else {
            val repo = SynapsRepository(applicationContext)
            blockTelemetryFlag.set(repo.blockTelemetry)
            cachedClientSettingsJson = FastFlagEngine.toClientAppSettingsJson(repo.loadFlags(), true)
            publishSnapshot()
        }
        return START_STICKY
    }

    override fun onDestroy() {
        stopProxyEngine()
        super.onDestroy()
    }

    private fun startForegroundCompat() {
        val openIntent = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, SynapsApp.CHANNEL_VPN)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }
        val notification = builder
            .setSmallIcon(R.drawable.ic_synaps_launcher)
            .setContentTitle("SYNAPS Network Proxy Active")
            .setContentText("DNS telemetry filter & :8888 ClientSettings proxy")
            .setContentIntent(openIntent)
            .setOngoing(true)
            .build()
        startForeground(101, notification)
    }

    private fun startVpnLoop() {
        Thread({
            try {
                val b = Builder()
                    .setSession("SYNAPS Proxy")
                    .setMtu(1500)
                    .addAddress("10.215.173.2", 32)
                    .addDnsServer("10.215.173.1")
                    .addRoute("10.215.173.1", 32)

                runCatching { b.addDisallowedApplication(packageName) }

                val pfd = b.establish()
                if (pfd == null) {
                    pushLog("[ERROR] Failed to establish VpnService TUN interface.")
                    active.set(false)
                    publishSnapshot()
                    stopSelf()
                    return@Thread
                }
                tunFd = pfd
                pushLog("[PROXY] DNS TUN active (10.215.173.1) + HTTP proxy :$PROXY_PORT")
                publishSnapshot()

                val input = FileInputStream(pfd.fileDescriptor)
                val output = FileOutputStream(pfd.fileDescriptor)
                val buf = ByteArray(4096)

                while (active.get()) {
                    val len = input.read(buf)
                    if (len <= 0) break
                    handleTunPacket(buf, len, output)
                }
            } catch (t: Throwable) {
                if (active.get()) {
                    pushLog("[WARN] TUN stopped: ${t.message}")
                }
            } finally {
                active.set(false)
                publishSnapshot()
            }
        }, "SynapsVpnTun").start()
    }

    private fun handleTunPacket(pkt: ByteArray, len: Int, output: FileOutputStream) {
        if (len < 28) return
        val ver = (pkt[0].toInt() ushr 4) and 0xF
        if (ver != 4) return
        val ihl = (pkt[0].toInt() and 0xF) * 4
        val proto = pkt[9].toInt() and 0xFF
        if (proto != 17 || len < ihl + 8) return

        val srcPort = ((pkt[ihl].toInt() and 0xFF) shl 8) or (pkt[ihl + 1].toInt() and 0xFF)
        val dstPort = ((pkt[ihl + 2].toInt() and 0xFF) shl 8) or (pkt[ihl + 3].toInt() and 0xFF)
        if (dstPort != 53) return

        val dnsOffset = ihl + 8
        val dnsLen = len - dnsOffset
        if (dnsLen < 12) return

        val qname = parseDnsQname(pkt, dnsOffset + 12, len).lowercase()
        val isTelemetry = TELEMETRY_DOMAINS.any { qname == it || qname.endsWith(".$it") }

        val dnsResp: ByteArray? = if (blockTelemetryFlag.get() && isTelemetry) {
            blockedCounter.incrementAndGet()
            pushLog("[BLOCKED] $qname")
            buildNxdomainDnsResponse(pkt, dnsOffset, dnsLen)
        } else {
            forwardedCounter.incrementAndGet()
            if (qname.contains("clientsettings")) {
                pushLog("[DNS] $qname")
            }
            forwardUdpDns(pkt, dnsOffset, dnsLen)
        }

        if (dnsResp != null) {
            val reply = wrapIpv4UdpReply(
                origSrcIp = pkt.copyOfRange(12, 16),
                origDstIp = pkt.copyOfRange(16, 20),
                origSrcPort = srcPort,
                origDstPort = dstPort,
                payload = dnsResp
            )
            synchronized(output) {
                output.write(reply)
            }
        }
        publishSnapshot()
    }

    private fun forwardUdpDns(pkt: ByteArray, off: Int, len: Int): ByteArray? {
        return try {
            DatagramSocket().use { sock ->
                protect(sock)
                sock.soTimeout = 2500
                val upstream = InetAddress.getByName("1.1.1.1")
                sock.send(DatagramPacket(pkt, off, len, upstream, 53))
                val recvBuf = ByteArray(1500)
                val recvPkt = DatagramPacket(recvBuf, recvBuf.size)
                sock.receive(recvPkt)
                recvBuf.copyOf(recvPkt.length)
            }
        } catch (_: Throwable) {
            null
        }
    }

    private fun buildNxdomainDnsResponse(pkt: ByteArray, off: Int, len: Int): ByteArray {
        val resp = pkt.copyOfRange(off, off + len)
        if (resp.size >= 12) {
            resp[2] = (resp[2].toInt() or 0x80).toByte() // QR = 1 (Response)
            resp[3] = ((resp[3].toInt() and 0xF0) or 0x03).toByte() // RCODE = 3 (NXDOMAIN)
            resp[6] = 0; resp[7] = 0
            resp[8] = 0; resp[9] = 0
            resp[10] = 0; resp[11] = 0
        }
        return resp
    }

    private fun parseDnsQname(pkt: ByteArray, start: Int, limit: Int): String {
        val sb = StringBuilder()
        var pos = start
        while (pos < limit) {
            val l = pkt[pos].toInt() and 0xFF
            if (l == 0) break
            if ((l and 0xC0) == 0xC0) break
            pos++
            if (pos + l > limit) break
            if (sb.isNotEmpty()) sb.append('.')
            for (i in 0 until l) sb.append((pkt[pos + i].toInt() and 0xFF).toChar())
            pos += l
        }
        return sb.toString()
    }

    private fun wrapIpv4UdpReply(
        origSrcIp: ByteArray,
        origDstIp: ByteArray,
        origSrcPort: Int,
        origDstPort: Int,
        payload: ByteArray,
    ): ByteArray {
        val udpLen = 8 + payload.size
        val totalLen = 20 + udpLen
        val out = ByteArray(totalLen)
        out[0] = 0x45.toByte()
        out[1] = 0x00
        out[2] = ((totalLen ushr 8) and 0xFF).toByte()
        out[3] = (totalLen and 0xFF).toByte()
        out[4] = 0; out[5] = 1
        out[6] = 0x40; out[7] = 0
        out[8] = 64 // TTL
        out[9] = 17 // UDP
        // Swap src <-> dst
        System.arraycopy(origDstIp, 0, out, 12, 4)
        System.arraycopy(origSrcIp, 0, out, 16, 4)

        val ipSum = ipChecksum(out, 20)
        out[10] = ((ipSum ushr 8) and 0xFF).toByte()
        out[11] = (ipSum and 0xFF).toByte()

        // UDP header (swap ports)
        out[20] = ((origDstPort ushr 8) and 0xFF).toByte()
        out[21] = (origDstPort and 0xFF).toByte()
        out[22] = ((origSrcPort ushr 8) and 0xFF).toByte()
        out[23] = (origSrcPort and 0xFF).toByte()
        out[24] = ((udpLen ushr 8) and 0xFF).toByte()
        out[25] = (udpLen and 0xFF).toByte()
        out[26] = 0; out[27] = 0 // UDP checksum optional on IPv4
        System.arraycopy(payload, 0, out, 28, payload.size)
        return out
    }

    private fun ipChecksum(hdr: ByteArray, len: Int): Int {
        var sum = 0L
        var i = 0
        while (i < len) {
            if (i == 10) { i += 2; continue }
            val hi = hdr[i].toInt() and 0xFF
            val lo = if (i + 1 < len) hdr[i + 1].toInt() and 0xFF else 0
            sum += (hi shl 8) or lo
            while ((sum ushr 16) != 0L) {
                sum = (sum and 0xFFFF) + (sum ushr 16)
            }
            i += 2
        }
        return (sum.inv() and 0xFFFF).toInt()
    }

    private fun startHttpProxyLoop() {
        Thread({
            try {
                val ss = ServerSocket()
                ss.reuseAddress = true
                ss.bind(InetSocketAddress("127.0.0.1", PROXY_PORT))
                serverSocket = ss
                while (active.get()) {
                    val client = ss.accept()
                    Thread({ handleHttpClient(client) }, "SynapsHttpClient").start()
                }
            } catch (_: Throwable) {
                // Socket closed on stop
            }
        }, "SynapsHttpProxy").start()
    }

    private fun handleHttpClient(client: Socket) {
        client.use { sock ->
            runCatching {
                sock.soTimeout = 10000
                val reader = BufferedReader(InputStreamReader(sock.getInputStream()))
                val reqLine = reader.readLine() ?: return
                val parts = reqLine.split(" ")
                if (parts.size < 2) return
                val method = parts[0]
                val target = parts[1]

                if (method.equals("GET", true) && target.contains("clientsettings")) {
                    proxyCounter.incrementAndGet()
                    pushLog("[INTERCEPT] ClientSettings HTTP payload served")
                    publishSnapshot()
                    val body = cachedClientSettingsJson.toByteArray(Charsets.UTF_8)
                    val hdr = "HTTP/1.1 200 OK\r\nContent-Type: application/json\r\nContent-Length: ${body.size}\r\nConnection: close\r\n\r\n"
                    sock.getOutputStream().write(hdr.toByteArray(Charsets.UTF_8))
                    sock.getOutputStream().write(body)
                    sock.getOutputStream().flush()
                    return
                }

                if (method.equals("CONNECT", true)) {
                    val hostPort = target.split(":")
                    val host = hostPort[0]
                    val port = hostPort.getOrNull(1)?.toIntOrNull() ?: 443
                    proxyCounter.incrementAndGet()
                    if (blockTelemetryFlag.get() && TELEMETRY_DOMAINS.any { host.endsWith(it) }) {
                        blockedCounter.incrementAndGet()
                        pushLog("[BLOCKED CONNECT] $host")
                        publishSnapshot()
                        sock.getOutputStream().write("HTTP/1.1 403 Blocked by SYNAPS\r\n\r\n".toByteArray())
                        return
                    }
                    val remote = Socket()
                    protect(remote)
                    remote.connect(InetSocketAddress(host, port), 5000)
                    sock.getOutputStream().write("HTTP/1.1 200 Connection Established\r\n\r\n".toByteArray())
                    sock.getOutputStream().flush()
                    val t1 = Thread { runCatching { sock.getInputStream().copyTo(remote.getOutputStream()) } }
                    val t2 = Thread { runCatching { remote.getInputStream().copyTo(sock.getOutputStream()) } }
                    t1.start(); t2.start()
                    t1.join(); t2.join()
                    remote.close()
                }
            }
        }
    }

    private fun stopProxyEngine() {
        active.set(false)
        isRunningState.set(false)
        runCatching { tunFd?.close() }
        tunFd = null
        runCatching { serverSocket?.close() }
        serverSocket = null
        publishSnapshot()
    }

    companion object {
        const val ACTION_START = "app.synaps.studio.VPN_START"
        const val ACTION_STOP = "app.synaps.studio.VPN_STOP"
        const val PROXY_PORT = 8888

        private val TELEMETRY_DOMAINS = setOf(
            "ecsv2.roblox.com",
            "ephemeralcounters.api.roblox.com",
            "metrics.roblox.com",
            "tracing.roblox.com",
            "lms.roblox.com",
            "client-telemetry.roblox.com",
            "backtrace.io",
            "events.backtrace.io",
            "submit.backtrace.io",
            "abtesting.roblox.com",
            "telemetry.roblox.com"
        )

        private val blockTelemetryFlag = AtomicBoolean(true)
        private val isRunningState = AtomicBoolean(false)
        private val blockedCounter = AtomicLong(0)
        private val forwardedCounter = AtomicLong(0)
        private val proxyCounter = AtomicLong(0)
        @Volatile
        private var cachedClientSettingsJson: String = "{}"
        private val logRing = CopyOnWriteArrayList<String>()

        private val _state = MutableStateFlow(VpnProxySnapshot())
        val state: StateFlow<VpnProxySnapshot> = _state

        fun updateLivePayload(flags: List<FastFlagEntry>, blockTelemetry: Boolean) {
            cachedClientSettingsJson = FastFlagEngine.toClientAppSettingsJson(flags, true)
            blockTelemetryFlag.set(blockTelemetry)
            _state.value = _state.value.copy(blockTelemetry = blockTelemetry)
        }

        fun clearLogs() {
            logRing.clear()
            _state.value = _state.value.copy(logs = emptyList())
        }

        private fun pushLog(line: String) {
            logRing.add(0, line)
            while (logRing.size > 40) {
                logRing.removeAt(logRing.size - 1)
            }
        }

        private fun publishSnapshot() {
            _state.value = VpnProxySnapshot(
                running = isRunningState.get(),
                blockTelemetry = blockTelemetryFlag.get(),
                blockedQueries = blockedCounter.get(),
                forwardedQueries = forwardedCounter.get(),
                proxyRequests = proxyCounter.get(),
                localProxyPort = PROXY_PORT,
                logs = logRing.toList(),
            )
        }
    }
}
