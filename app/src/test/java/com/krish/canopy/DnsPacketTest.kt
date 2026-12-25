package com.krish.canopy

import com.krish.canopy.blocker.DnsPacket
import com.krish.canopy.blocker.DomainRules
import com.krish.canopy.blocker.ScheduleRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** v2 blocker pure-logic tests: DNS wire format, domain rules, schedule. */
class DnsPacketTest {

    private fun queryPacket(domain: String, id: Int = 0x1234): ByteArray {
        val labels = domain.split('.')
        val size = 12 + labels.sumOf { it.length + 1 } + 1 + 4
        val out = ByteArray(size)
        out[0] = (id shr 8).toByte(); out[1] = id.toByte()
        out[2] = 0x01; out[3] = 0x00 // RD
        out[5] = 1 // QDCOUNT
        var offset = 12
        for (label in labels) {
            out[offset++] = label.length.toByte()
            label.toByteArray(Charsets.US_ASCII).copyInto(out, offset)
            offset += label.length
        }
        out[offset++] = 0
        out[offset + 1] = 1 // QTYPE A
        out[offset + 3] = 1 // QCLASS IN
        return out
    }

    @Test fun parseQueryReadsDomainAndId() {
        val q = DnsPacket.parseQuery(queryPacket("WWW.Example.COM"))!!
        assertEquals(0x1234, q.id)
        assertEquals("www.example.com", q.domain)
        assertEquals(DnsPacket.TYPE_A, q.qtype)
        assertTrue(q.recursionDesired)
    }

    @Test fun parseQueryRejectsResponseAndGarbage() {
        val response = queryPacket("example.com").also { it[2] = 0x81.toByte() }
        assertNull(DnsPacket.parseQuery(response))
        assertNull(DnsPacket.parseQuery(ByteArray(4)))
        assertNull(DnsPacket.parseQuery(ByteArray(12)))
    }

    @Test fun nxdomainResponseEchoesQuestion() {
        val q = DnsPacket.parseQuery(queryPacket("blocked.example"))!!
        val resp = DnsPacket.buildErrorResponse(q, DnsPacket.RCODE_NXDOMAIN)
        assertEquals(0x1234, ((resp[0].toInt() and 0xFF) shl 8) or (resp[1].toInt() and 0xFF))
        assertEquals(3, resp[3].toInt() and 0x0F) // rcode NXDOMAIN
        assertTrue(resp.copyOfRange(12, resp.size).contentEquals(q.questionBytes))
    }

    @Test fun withIdRewritesTransactionId() {
        val resp = DnsPacket.withId(byteArrayOf(0, 1, 2, 3), 0xABCD)
        assertEquals(0xAB.toByte(), resp[0])
        assertEquals(0xCD.toByte(), resp[1])
    }

    @Test fun normalizeDomainStripsUrlParts() {
        assertEquals("www.example.com", DomainRules.normalizeDomain("https://www.Example.com/path?x=1"))
        assertEquals("example.com", DomainRules.normalizeDomain("*.example.com."))
        assertNull(DomainRules.normalizeDomain("not a domain"))
        assertNull(DomainRules.normalizeDomain("localhost"))
        assertNull(DomainRules.normalizeDomain(""))
    }

    @Test fun blockedDomainCoversSubdomainsAllowWins() {
        assertTrue(DomainRules.isBlocked("a.b.example.com", setOf("example.com"), emptySet(), emptySet()))
        assertFalse(DomainRules.isBlocked("example.com", setOf("example.com"), setOf("example.com"), emptySet()))
        assertFalse(DomainRules.isBlocked("notexample.com", setOf("example.com"), emptySet(), emptySet()))
    }

    @Test fun keywordMatchesLabelOnly() {
        assertTrue(DomainRules.isBlocked("best-casino.example", emptySet(), emptySet(), setOf("casino")))
        assertFalse(DomainRules.isBlocked("example.com", emptySet(), emptySet(), setOf("casino")))
    }

    @Test fun scheduleWrapsMidnight() {
        // 22:00-07:00
        assertTrue(ScheduleRules.isActive(true, 22 * 60, 7 * 60, 23 * 60))
        assertTrue(ScheduleRules.isActive(true, 22 * 60, 7 * 60, 6 * 60))
        assertFalse(ScheduleRules.isActive(true, 22 * 60, 7 * 60, 12 * 60))
        assertTrue(ScheduleRules.isActive(false, 22 * 60, 7 * 60, 12 * 60))
        assertTrue(ScheduleRules.isActive(true, 600, 600, 0))
    }
}
