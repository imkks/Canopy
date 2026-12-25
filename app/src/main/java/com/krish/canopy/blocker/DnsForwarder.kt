package com.krish.canopy.blocker

import android.content.Context
import android.net.ConnectivityManager
import android.net.DnsResolver
import android.net.Network
import android.os.Build
import android.os.CancellationSignal
import android.util.Log
import java.util.concurrent.Executor
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Forwarding allowed DNS queries without the INTERNET permission.
 *
 * Canopy deliberately declares no INTERNET permission, so the classic
 * approach (a protect()ed UDP socket to an upstream resolver) is not
 * available: socket creation itself is permission-gated. The one remaining
 * route is the system resolver: [DnsResolver.rawQuery] on the underlying
 * (non-VPN) network, which returns the raw DNS response bytes.
 *
 * Honest status: whether rawQuery succeeds for an app without INTERNET is
 * platform-version dependent and NOT verified on a device for this build.
 * If it fails, allowed queries get SERVFAIL - which would break name
 * resolution device-wide while the blocker is on. That is why the UI runs
 * [preflight] before starting the VPN and warns instead of silently
 * starting a blocker that breaks DNS. The fallback guidance is Android's
 * Private DNS setting with a filtering hostname the user chooses.
 */
object DnsForwarder {

    private const val TAG = "CanopyBlocker"
    private const val TIMEOUT_MS = 5_000L
    private val directExecutor = Executor { command -> command.run() }

    data class PreflightResult(val ok: Boolean, val message: String)

    /**
     * Can this build forward DNS at all? Tries one real lookup through the
     * system resolver on the current active network. Run before starting
     * the VPN; also used by the "Test my protection" check.
     */
    suspend fun preflight(context: Context): PreflightResult {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            return PreflightResult(
                false,
                "DNS forwarding needs Android 10 or newer in this build.",
            )
        }
        val network = activeNetwork(context)
            ?: return PreflightResult(false, "No active network to test with.")
        val answer = rawQuery(network, "example.com", DnsPacket.TYPE_A)
        return if (answer != null) {
            PreflightResult(true, "Forwarding works on this device and network.")
        } else {
            PreflightResult(
                false,
                "Forwarding test failed. Without the INTERNET permission " +
                    "(which Canopy does not request), Android may refuse to " +
                    "resolve allowed domains for the blocker. Starting it " +
                    "anyway can break browsing until you stop it.",
            )
        }
    }

    /**
     * Forward one parsed query on [underlyingNetwork]; returns the raw DNS
     * response with the transaction id rewritten to match, or null on any
     * failure (caller answers SERVFAIL).
     */
    suspend fun forward(
        context: Context,
        underlyingNetwork: Network?,
        query: DnsQuery,
    ): ByteArray? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        val network = underlyingNetwork ?: activeNetwork(context) ?: return null
        val answer = rawQuery(network, query.domain, query.qtype) ?: return null
        return DnsPacket.withId(answer, query.id)
    }

    private suspend fun rawQuery(network: Network, domain: String, qtype: Int): ByteArray? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        val cancellation = CancellationSignal()
        val result = withTimeoutOrNull(TIMEOUT_MS) {
            suspendCancellableCoroutine<ByteArray?> { continuation ->
                val callback = object : DnsResolver.Callback<ByteArray> {
                    override fun onAnswer(answer: ByteArray, rcode: Int) {
                        if (continuation.isActive) continuation.resume(answer)
                    }

                    override fun onError(error: DnsResolver.DnsException) {
                        Log.w(TAG, "DnsResolver error for $domain: ${error.message}")
                        if (continuation.isActive) continuation.resume(null)
                    }
                }
                try {
                    DnsResolver.getInstance().rawQuery(
                        network,
                        domain,
                        DnsResolver.CLASS_IN,
                        qtype,
                        0,
                        directExecutor,
                        cancellation,
                        callback,
                    )
                } catch (e: SecurityException) {
                    // Expected on platforms that gate the resolver behind
                    // the INTERNET permission. Caller handles SERVFAIL.
                    Log.w(TAG, "DnsResolver refused without INTERNET permission", e)
                    if (continuation.isActive) continuation.resume(null)
                } catch (e: Exception) {
                    Log.w(TAG, "DnsResolver rawQuery failed for $domain", e)
                    if (continuation.isActive) continuation.resume(null)
                }
            }
        }
        if (result == null) cancellation.cancel()
        return result
    }

    fun activeNetwork(context: Context): Network? {
        val cm = context.getSystemService(ConnectivityManager::class.java) ?: return null
        return runCatching { cm.activeNetwork }.getOrNull()
    }

    /** DNS servers of the underlying network, for honest status display. */
    fun underlyingDnsServers(context: Context): List<String> {
        val cm = context.getSystemService(ConnectivityManager::class.java) ?: return emptyList()
        val network = runCatching { cm.activeNetwork }.getOrNull() ?: return emptyList()
        val properties = runCatching { cm.getLinkProperties(network) }.getOrNull()
            ?: return emptyList()
        return properties.dnsServers.mapNotNull { it.hostAddress }
    }
}
