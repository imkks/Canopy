package com.krish.canopy.blocker

/**
 * Pure IPv4/IPv6 + UDP packet parse/build for the DNS-only VPN tunnel.
 * No Android imports: unit-testable on the JVM.
 *
 * The tunnel routes only the fake DNS server address, so in practice every
 * packet seen here is a UDP DNS query to port 53. Anything else is dropped
 * by the service (it was addressed to the fake DNS server, so there is
 * nowhere meaningful to forward it).
 */
data class UdpPacket(
    val ipVersion: Int,
    val sourceAddress: ByteArray,
    val destinationAddress: ByteArray,
    val sourcePort: Int,
    val destinationPort: Int,
    val payload: ByteArray,
) {
    override fun equals(other: Any?): Boolean =
        other is UdpPacket && ipVersion == other.ipVersion &&
            sourceAddress.contentEquals(other.sourceAddress) &&
            destinationAddress.contentEquals(other.destinationAddress) &&
            sourcePort == other.sourcePort &&
            destinationPort == other.destinationPort &&
            payload.contentEquals(other.payload)

    override fun hashCode(): Int =
        31 * (31 * ipVersion + sourcePort) + destinationPort
}

object IpPacket {

    private const val PROTOCOL_UDP = 17

    /** Parse an IP packet carrying UDP; null for anything else. */
    fun parseUdp(packet: ByteArray, length: Int = packet.size): UdpPacket? {
        if (length < 1) return null
        return when (packet[0].toInt() shr 4) {
            4 -> parseIpv4(packet, length)
            6 -> parseIpv6(packet, length)
            else -> null
        }
    }

    private fun parseIpv4(packet: ByteArray, length: Int): UdpPacket? {
        if (length < 20) return null
        val ihl = (packet[0].toInt() and 0x0F) * 4
        if (ihl < 20 || length < ihl + 8) return null
        if (packet[9].toInt() and 0xFF != PROTOCOL_UDP) return null
        val totalLength = u16(packet, 2).takeIf { it in (ihl + 8)..length } ?: length
        val udpLength = u16(packet, ihl + 4)
        val payloadLength = minOf(udpLength - 8, totalLength - ihl - 8)
        if (payloadLength < 0) return null
        return UdpPacket(
            ipVersion = 4,
            sourceAddress = packet.copyOfRange(12, 16),
            destinationAddress = packet.copyOfRange(16, 20),
            sourcePort = u16(packet, ihl),
            destinationPort = u16(packet, ihl + 2),
            payload = packet.copyOfRange(ihl + 8, ihl + 8 + payloadLength),
        )
    }

    private fun parseIpv6(packet: ByteArray, length: Int): UdpPacket? {
        if (length < 48) return null
        // Extension headers are not expected for DNS to the tunnel address;
        // packets using them are dropped rather than misparsed.
        if (packet[6].toInt() and 0xFF != PROTOCOL_UDP) return null
        val payloadLengthField = u16(packet, 4)
        val udpLength = u16(packet, 44)
        val payloadLength = minOf(udpLength - 8, payloadLengthField - 8, length - 48)
        if (payloadLength < 0) return null
        return UdpPacket(
            ipVersion = 6,
            sourceAddress = packet.copyOfRange(8, 24),
            destinationAddress = packet.copyOfRange(24, 40),
            sourcePort = u16(packet, 40),
            destinationPort = u16(packet, 42),
            payload = packet.copyOfRange(48, 48 + payloadLength),
        )
    }

    /** Build the reply packet for [request] carrying [payload] back. */
    fun buildReply(request: UdpPacket, payload: ByteArray): ByteArray =
        if (request.ipVersion == 6) buildIpv6Reply(request, payload)
        else buildIpv4Reply(request, payload)

    private fun buildIpv4Reply(request: UdpPacket, payload: ByteArray): ByteArray {
        val totalLength = 20 + 8 + payload.size
        val out = ByteArray(totalLength)
        out[0] = 0x45 // version 4, IHL 5
        putU16(out, 2, totalLength)
        putU16(out, 4, 0) // identification
        putU16(out, 6, 0x4000) // don't fragment
        out[8] = 64 // TTL
        out[9] = PROTOCOL_UDP.toByte()
        request.destinationAddress.copyInto(out, 12)
        request.sourceAddress.copyInto(out, 16)
        putU16(out, 10, checksum(out, 0, 20))
        writeUdp(out, 20, request, payload)
        putU16(out, 26, udpChecksum(out, 12, 4, 20, 8 + payload.size))
        return out
    }

    private fun buildIpv6Reply(request: UdpPacket, payload: ByteArray): ByteArray {
        val out = ByteArray(40 + 8 + payload.size)
        out[0] = 0x60 // version 6
        putU16(out, 4, 8 + payload.size)
        out[6] = PROTOCOL_UDP.toByte()
        out[7] = 64 // hop limit
        request.destinationAddress.copyInto(out, 8)
        request.sourceAddress.copyInto(out, 24)
        writeUdp(out, 40, request, payload)
        // UDP checksum is mandatory for IPv6.
        putU16(out, 46, udpChecksum(out, 8, 16, 40, 8 + payload.size))
        return out
    }

    private fun writeUdp(out: ByteArray, offset: Int, request: UdpPacket, payload: ByteArray) {
        putU16(out, offset, request.destinationPort)
        putU16(out, offset + 2, request.sourcePort)
        putU16(out, offset + 4, 8 + payload.size)
        putU16(out, offset + 6, 0) // checksum filled by caller
        payload.copyInto(out, offset + 8)
    }

    /** Ones-complement checksum over a byte range. */
    internal fun checksum(bytes: ByteArray, offset: Int, length: Int): Int {
        var sum = 0L
        var i = offset
        val end = offset + length
        while (i + 1 < end) {
            sum += u16(bytes, i)
            i += 2
        }
        if (i < end) sum += (bytes[i].toInt() and 0xFF) shl 8
        while (sum shr 16 != 0L) sum = (sum and 0xFFFF) + (sum shr 16)
        return (sum.inv() and 0xFFFF).toInt()
    }

    private fun udpChecksum(
        packet: ByteArray,
        addressOffset: Int,
        addressLength: Int,
        udpOffset: Int,
        udpLength: Int,
    ): Int {
        // Pseudo-header: src, dst, then (IPv6: length32, zeros, next header;
        // IPv4: zero, protocol, length16), then the UDP datagram.
        val pseudoHeaderTail = if (addressLength == 16) 8 else 4
        val pseudo = ByteArray(addressLength * 2 + pseudoHeaderTail + udpLength)
        packet.copyInto(pseudo, 0, addressOffset, addressOffset + addressLength * 2)
        val lenAt = addressLength * 2
        if (addressLength == 16) {
            pseudo[lenAt + 2] = (udpLength shr 8).toByte()
            pseudo[lenAt + 3] = udpLength.toByte()
            pseudo[lenAt + 7] = PROTOCOL_UDP.toByte()
        } else {
            pseudo[lenAt + 1] = PROTOCOL_UDP.toByte()
            pseudo[lenAt + 2] = (udpLength shr 8).toByte()
            pseudo[lenAt + 3] = udpLength.toByte()
        }
        packet.copyInto(
            pseudo, lenAt + pseudoHeaderTail, udpOffset, udpOffset + udpLength,
        )
        val result = checksum(pseudo, 0, pseudo.size)
        // A computed zero is transmitted as all-ones.
        return if (result == 0) 0xFFFF else result
    }

    private fun u16(bytes: ByteArray, offset: Int): Int =
        ((bytes[offset].toInt() and 0xFF) shl 8) or (bytes[offset + 1].toInt() and 0xFF)

    private fun putU16(bytes: ByteArray, offset: Int, value: Int) {
        bytes[offset] = (value shr 8).toByte()
        bytes[offset + 1] = value.toByte()
    }
}
