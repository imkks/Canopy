package com.krish.canopy.blocker

import android.content.Intent
import android.content.SharedPreferences
import android.net.Network
import android.net.VpnService
import android.os.ParcelFileDescriptor
import android.util.Log
import java.io.FileInputStream
import java.io.FileOutputStream
import java.time.LocalTime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Local DNS blocker (v2). A DNS-only [VpnService]: the tunnel routes only
 * the fake DNS server addresses (10.7.7.2 / fd00:7:7::2), so the only
 * traffic entering Canopy is DNS queries. Blocked domains get NXDOMAIN;
 * everything else is forwarded through the system resolver on the
 * underlying network (see [DnsForwarder] for the no-INTERNET caveat).
 *
 * What this does NOT do (the UI says all of this):
 *  - It cannot see page content, search terms, or in-app content; keywords
 *    only match domain names.
 *  - Apps using their own encrypted DNS (DoH), a hard-coded resolver, or
 *    direct IP addresses bypass it. Android Private DNS (DoT) also
 *    bypasses local VPN DNS.
 *  - Only one VPN can run at a time; starting Canopy's stops any other.
 *  - It does not block apps (kind="app" entries are not enforced).
 *
 * No INTERNET permission is used or needed for the tunnel itself. No
 * accessibility service. The system shows the VPN key icon while running;
 * no foreground service is declared for the blocker.
 *
 * Manifest (coordinator): service .blocker.CanopyVpnService,
 * permission BIND_VPN_SERVICE, exported=true, intent-filter action
 * android.net.VpnService.
 */
class CanopyVpnService : VpnService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var tunnel: ParcelFileDescriptor? = null
    private var readerJob: kotlinx.coroutines.Job? = null
    private var underlyingNetwork: Network? = null

    @Volatile private var config: BlockerConfig = BlockerConfig()

    private val prefsListener =
        SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
            config = BlockerStore.load(this)
            Log.d(TAG, "Blocker config reloaded")
        }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> stopVpn()
            else -> startVpn()
        }
        return START_STICKY
    }

    override fun onRevoke() {
        // User (or another VPN) revoked consent from system settings.
        Log.i(TAG, "VPN revoked by system")
        stopVpn()
        super.onRevoke()
    }

    override fun onDestroy() {
        stopVpn()
        scope.cancel()
        super.onDestroy()
    }

    private fun startVpn() {
        if (tunnel != null) return
        if (prepare(this) != null) {
            BlockerStatusStore.update {
                it.copy(running = false, lastError = "VPN permission not granted yet.")
            }
            stopSelf()
            return
        }
        config = BlockerStore.load(this)
        underlyingNetwork = DnsForwarder.activeNetwork(this)

        fun buildTunnel(includeIpv6: Boolean): ParcelFileDescriptor? {
            val builder = Builder()
                .setSession("Canopy blocker")
                .setMtu(1500)
                .addAddress(TUNNEL_IPV4, 32)
                .addDnsServer(DNS_IPV4)
                .addRoute(DNS_IPV4, 32)
            if (includeIpv6) {
                builder
                    .addAddress(TUNNEL_IPV6, 128)
                    .addDnsServer(DNS_IPV6)
                    .addRoute(DNS_IPV6, 128)
            }
            // Canopy itself never needs the tunnel; excluding it also keeps
            // the forwarding preflight honest.
            runCatching { builder.addDisallowedApplication(packageName) }
                .onFailure { Log.w(TAG, "Could not exclude own package", it) }
            return runCatching { builder.establish() }
                .onFailure { Log.w(TAG, "VPN establish failed (ipv6=$includeIpv6)", it) }
                .getOrNull()
        }

        // Prefer dual-stack so IPv6 DNS cannot bypass; fall back to
        // IPv4-only on devices/networks that refuse the IPv6 tunnel.
        val established = buildTunnel(includeIpv6 = true)
            ?: buildTunnel(includeIpv6 = false)
        if (established == null) {
            BlockerStatusStore.update {
                it.copy(running = false, lastError = "Android refused to start the VPN.")
            }
            stopSelf()
            return
        }
        tunnel = established
        underlyingNetwork?.let { network ->
            runCatching { setUnderlyingNetworks(arrayOf(network)) }
        }
        BlockerStore.registerListener(this, prefsListener)
        BlockerStatusStore.update {
            BlockerStatus(running = true, startedAtMs = System.currentTimeMillis())
        }
        Log.i(TAG, "Blocker VPN started")
        startReader(established)
    }

    private fun stopVpn() {
        readerJob?.cancel()
        readerJob = null
        runCatching { BlockerStore.unregisterListener(this, prefsListener) }
        runCatching { tunnel?.close() }
        tunnel = null
        BlockerStatusStore.update { it.copy(running = false) }
        stopSelf()
    }

    private fun startReader(descriptor: ParcelFileDescriptor) {
        val input = FileInputStream(descriptor.fileDescriptor)
        val output = FileOutputStream(descriptor.fileDescriptor)
        val writeLock = Any()
        readerJob = scope.launch {
            val buffer = ByteArray(32_767)
            while (isActive) {
                val length = try {
                    input.read(buffer)
                } catch (e: Exception) {
                    Log.i(TAG, "Tunnel read ended: ${e.message}")
                    break
                }
                if (length <= 0) continue
                val packet = buffer.copyOf(length)
                // Handle each query concurrently so one slow forward does
                // not stall every other lookup on the device.
                launch { handlePacket(packet, output, writeLock) }
            }
        }
    }

    private suspend fun handlePacket(
        packet: ByteArray,
        output: FileOutputStream,
        writeLock: Any,
    ) {
        val udp = IpPacket.parseUdp(packet) ?: return
        if (udp.destinationPort != 53) return // only DNS is routed here
        val query = DnsPacket.parseQuery(udp.payload) ?: return

        val cfg = config
        val now = LocalTime.now()
        val scheduleActive = cfg.isScheduleActiveNow(now.hour * 60 + now.minute)
        val blocked = scheduleActive && DomainRules.isBlocked(
            domain = query.domain,
            blockedDomains = cfg.blockedDomains,
            allowedDomains = cfg.allowedDomains,
            keywords = cfg.keywords,
        )

        val responsePayload: ByteArray = if (blocked) {
            BlockerStatusStore.update {
                it.copy(
                    blockedQueries = it.blockedQueries + 1,
                    lastBlockedDomain = query.domain,
                )
            }
            DnsPacket.buildErrorResponse(query, DnsPacket.RCODE_NXDOMAIN)
        } else {
            val forwarded = DnsForwarder.forward(this, underlyingNetwork, query)
            if (forwarded != null) {
                BlockerStatusStore.update {
                    it.copy(forwardedQueries = it.forwardedQueries + 1)
                }
                forwarded
            } else {
                // Honest failure: without INTERNET the platform may refuse
                // forwarding. SERVFAIL tells the resolver to retry/fail
                // fast instead of hanging. See DnsForwarder docs.
                BlockerStatusStore.update {
                    it.copy(failedQueries = it.failedQueries + 1)
                }
                DnsPacket.buildErrorResponse(query, DnsPacket.RCODE_SERVFAIL)
            }
        }

        val reply = IpPacket.buildReply(udp, responsePayload)
        synchronized(writeLock) {
            runCatching { output.write(reply) }
                .onFailure { Log.w(TAG, "Tunnel write failed", it) }
        }
    }

    companion object {
        private const val TAG = "CanopyBlocker"
        const val ACTION_START = "com.krish.canopy.blocker.START"
        const val ACTION_STOP = "com.krish.canopy.blocker.STOP"

        // Fake tunnel/DNS addresses; only the DNS addresses are routed.
        private const val TUNNEL_IPV4 = "10.7.7.1"
        private const val DNS_IPV4 = "10.7.7.2"
        private const val TUNNEL_IPV6 = "fd00:7:7::1"
        private const val DNS_IPV6 = "fd00:7:7::2"
    }
}
