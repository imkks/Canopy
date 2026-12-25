package com.krish.canopy.blocker

/**
 * Pure DNS wire-format helpers for the local blocker. No Android imports:
 * everything here is unit-testable on the JVM.
 *
 * Scope: parse a single-question DNS query, decide block/allow against the
 * user's lists, and build NXDOMAIN / SERVFAIL responses that echo the
 * question section. Forwarding allowed queries is [DnsForwarder]'s job.
 */
data class DnsQuery(
    val id: Int,
    val domain: String,
    val qtype: Int,
    val qclass: Int,
    /** Raw question section bytes (QNAME labels + QTYPE + QCLASS). */
    val questionBytes: ByteArray,
    val recursionDesired: Boolean,
) {
    override fun equals(other: Any?): Boolean =
        other is DnsQuery && id == other.id && domain == other.domain &&
            qtype == other.qtype && qclass == other.qclass &&
            questionBytes.contentEquals(other.questionBytes)

    override fun hashCode(): Int =
        31 * (31 * id + domain.hashCode()) + qtype
}

object DnsPacket {

    const val TYPE_A = 1
    const val TYPE_AAAA = 28

    const val RCODE_NOERROR = 0
    const val RCODE_SERVFAIL = 2
    const val RCODE_NXDOMAIN = 3

    /** Parse a DNS query packet; null if it is not a well-formed query. */
    fun parseQuery(packet: ByteArray): DnsQuery? {
        if (packet.size < 12) return null
        val id = u16(packet, 0)
        val flags = u16(packet, 2)
        if (flags and 0x8000 != 0) return null // QR bit: this is a response
        val qdCount = u16(packet, 4)
        if (qdCount < 1) return null

        var offset = 12
        val labels = mutableListOf<String>()
        while (true) {
            if (offset >= packet.size) return null
            val len = packet[offset].toInt() and 0xFF
            if (len == 0) {
                offset++
                break
            }
            // Compression pointers are not valid in a query question.
            if (len and 0xC0 != 0) return null
            if (offset + 1 + len > packet.size) return null
            labels += String(packet, offset + 1, len, Charsets.US_ASCII)
            offset += 1 + len
        }
        if (offset + 4 > packet.size) return null
        val qtype = u16(packet, offset)
        val qclass = u16(packet, offset + 2)
        val questionBytes = packet.copyOfRange(12, offset + 4)
        return DnsQuery(
            id = id,
            domain = labels.joinToString(".").lowercase(),
            qtype = qtype,
            qclass = qclass,
            questionBytes = questionBytes,
            recursionDesired = flags and 0x0100 != 0,
        )
    }

    /**
     * Build a response with no answer records and the given [rcode]
     * (NXDOMAIN for blocked domains, SERVFAIL when forwarding failed).
     * The question section is echoed verbatim, as resolvers expect.
     */
    fun buildErrorResponse(query: DnsQuery, rcode: Int): ByteArray {
        val out = ByteArray(12 + query.questionBytes.size)
        putU16(out, 0, query.id)
        // QR=1, opcode=0, AA=0, TC=0, RD echoed, RA=1, rcode.
        var flags = 0x8000 or 0x0080 or (rcode and 0x000F)
        if (query.recursionDesired) flags = flags or 0x0100
        putU16(out, 2, flags)
        putU16(out, 4, 1) // QDCOUNT
        putU16(out, 6, 0) // ANCOUNT
        putU16(out, 8, 0) // NSCOUNT
        putU16(out, 10, 0) // ARCOUNT
        query.questionBytes.copyInto(out, 12)
        return out
    }

    /** Rewrite the transaction id of a forwarded response to match [query]. */
    fun withId(response: ByteArray, id: Int): ByteArray {
        if (response.size < 2) return response
        val copy = response.copyOf()
        putU16(copy, 0, id)
        return copy
    }

    private fun u16(bytes: ByteArray, offset: Int): Int =
        ((bytes[offset].toInt() and 0xFF) shl 8) or (bytes[offset + 1].toInt() and 0xFF)

    private fun putU16(bytes: ByteArray, offset: Int, value: Int) {
        bytes[offset] = (value shr 8).toByte()
        bytes[offset + 1] = value.toByte()
    }
}

/** Domain normalisation and block/allow matching. Pure; unit-testable. */
object DomainRules {

    /**
     * Normalise user input ("https://www.Example.com/path?x=1") to a bare
     * domain ("example.com"), or null if it does not look like a domain.
     * A leading "www." is kept: matching covers subdomains either way, and
     * silently rewriting the user's entry would be surprising. Callers that
     * add both forms get identical coverage.
     */
    fun normalizeDomain(input: String): String? {
        var s = input.trim().lowercase()
        if (s.isEmpty()) return null
        s = s.removePrefix("https://").removePrefix("http://")
        s = s.substringBefore('/').substringBefore('?').substringBefore('#')
        s = s.substringBefore(':') // strip port
        s = s.removePrefix("*.").trimEnd('.')
        if (s.isEmpty() || s.contains(' ') || s.contains('_')) return null
        val labels = s.split('.')
        if (labels.size < 2) return null
        if (labels.any { it.isEmpty() || it.length > 63 }) return null
        if (labels.any { label -> label.any { !it.isLetterOrDigit() && it != '-' } }) return null
        if (labels.last().length < 2 || labels.last().any { it.isDigit() }) return null
        return s
    }

    /** True if [domain] equals [rule] or is a subdomain of it. */
    fun domainMatches(domain: String, rule: String): Boolean {
        val d = domain.lowercase().trimEnd('.')
        val r = rule.lowercase().trimEnd('.')
        return d == r || d.endsWith(".$r")
    }

    /**
     * Decision for one queried domain. Allow-list always wins. A blocked
     * domain matches itself and its subdomains; a keyword matches if any
     * label of the domain contains it (so "casino" catches
     * "best-casino.example" but the UI must say keywords match domain names
     * only - they cannot see page content or search terms).
     */
    fun isBlocked(
        domain: String,
        blockedDomains: Set<String>,
        allowedDomains: Set<String>,
        keywords: Set<String>,
    ): Boolean {
        val d = domain.lowercase().trimEnd('.')
        if (allowedDomains.any { domainMatches(d, it) }) return false
        if (blockedDomains.any { domainMatches(d, it) }) return true
        val labels = d.split('.')
        return keywords.any { keyword ->
            val k = keyword.trim().lowercase()
            k.isNotEmpty() && labels.any { it.contains(k) }
        }
    }
}

/** Blocker schedule window logic. Pure; unit-testable. */
object ScheduleRules {

    /**
     * Is blocking active at [minuteOfDay] (0..1439)?
     * Schedule off means always active. A window whose start is after its
     * end wraps past midnight (22:00-07:00). Start == end means all day.
     */
    fun isActive(
        scheduleEnabled: Boolean,
        startMinute: Int,
        endMinute: Int,
        minuteOfDay: Int,
    ): Boolean {
        if (!scheduleEnabled) return true
        val start = startMinute.coerceIn(0, 1439)
        val end = endMinute.coerceIn(0, 1439)
        val now = minuteOfDay.coerceIn(0, 1439)
        return when {
            start == end -> true
            start < end -> now in start until end
            else -> now >= start || now < end
        }
    }

    fun formatMinute(minuteOfDay: Int): String {
        val m = minuteOfDay.coerceIn(0, 1439)
        return "%02d:%02d".format(m / 60, m % 60)
    }
}
