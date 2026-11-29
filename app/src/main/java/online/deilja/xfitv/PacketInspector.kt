package online.deilja.xfitv

/**
 * Read-only IPv4/IPv6 packet inspector for synthetic fixtures and future TUN tests.
 * It never modifies packets, opens sockets, or changes device networking.
 */
enum class IpVersion { IPV4, IPV6 }
enum class TransportProtocol { TCP, UDP, ICMP, ICMPV6, OTHER }
enum class PacketParseStatus {
    OK,
    EMPTY_PACKET,
    UNSUPPORTED_IP_VERSION,
    TRUNCATED_IP_HEADER,
    INVALID_IP_HEADER,
    TRUNCATED_TRANSPORT_HEADER,
    INVALID_TRANSPORT_HEADER,
    NON_INITIAL_FRAGMENT,
    IPV6_EXTENSION_HEADER_UNSUPPORTED
}

data class PacketInfo(
    val status: PacketParseStatus,
    val ipVersion: IpVersion? = null,
    val protocol: TransportProtocol? = null,
    val sourceAddress: String? = null,
    val destinationAddress: String? = null,
    val sourcePort: Int? = null,
    val destinationPort: Int? = null,
    val ipHeaderLength: Int? = null,
    val transportHeaderLength: Int? = null,
    val packetLength: Int
)

object PacketInspector {
    fun inspect(packet: ByteArray): PacketInfo {
        if (packet.isEmpty()) return PacketInfo(PacketParseStatus.EMPTY_PACKET, packetLength = 0)
        val version = (packet[0].toInt() ushr 4) and 0x0f
        return when (version) {
            4 -> inspectIpv4(packet)
            6 -> inspectIpv6(packet)
            else -> PacketInfo(PacketParseStatus.UNSUPPORTED_IP_VERSION, packetLength = packet.size)
        }
    }

    private fun inspectIpv4(p: ByteArray): PacketInfo {
        if (p.size < 20) return PacketInfo(PacketParseStatus.TRUNCATED_IP_HEADER, ipVersion = IpVersion.IPV4, packetLength = p.size)
        val ihl = (p[0].toInt() and 0x0f) * 4
        val totalLength = u16(p, 2)
        if (ihl < 20 || ihl > p.size || totalLength < ihl || totalLength > p.size) {
            return PacketInfo(PacketParseStatus.INVALID_IP_HEADER, ipVersion = IpVersion.IPV4, packetLength = p.size)
        }
        val fragment = u16(p, 6)
        val offset = fragment and 0x1fff
        val proto = p[9].toInt() and 0xff
        val src = (12..15).joinToString(".") { (p[it].toInt() and 0xff).toString() }
        val dst = (16..19).joinToString(".") { (p[it].toInt() and 0xff).toString() }
        val protocol = mapProtocol(proto, false)
        if (offset != 0 && (protocol == TransportProtocol.TCP || protocol == TransportProtocol.UDP)) {
            return PacketInfo(PacketParseStatus.NON_INITIAL_FRAGMENT, IpVersion.IPV4, protocol, src, dst, ipHeaderLength = ihl, packetLength = totalLength)
        }
        return inspectTransport(p, ihl, totalLength, IpVersion.IPV4, protocol, src, dst)
    }

    private fun inspectIpv6(p: ByteArray): PacketInfo {
        if (p.size < 40) return PacketInfo(PacketParseStatus.TRUNCATED_IP_HEADER, ipVersion = IpVersion.IPV6, packetLength = p.size)
        val payloadLength = u16(p, 4)
        val totalLength = 40 + payloadLength
        if (totalLength > p.size) return PacketInfo(PacketParseStatus.INVALID_IP_HEADER, ipVersion = IpVersion.IPV6, packetLength = p.size)
        val nextHeader = p[6].toInt() and 0xff
        val src = ipv6Address(p, 8)
        val dst = ipv6Address(p, 24)
        // Extension headers need dedicated parsing; do not misread them as TCP/UDP.
        if (nextHeader in setOf(0, 43, 44, 50, 51, 60, 135, 139, 140)) {
            return PacketInfo(PacketParseStatus.IPV6_EXTENSION_HEADER_UNSUPPORTED, IpVersion.IPV6, sourceAddress = src, destinationAddress = dst, ipHeaderLength = 40, packetLength = totalLength)
        }
        return inspectTransport(p, 40, totalLength, IpVersion.IPV6, mapProtocol(nextHeader, true), src, dst)
    }

    private fun inspectTransport(
        p: ByteArray,
        offset: Int,
        totalLength: Int,
        version: IpVersion,
        protocol: TransportProtocol,
        source: String,
        destination: String
    ): PacketInfo {
        if (protocol != TransportProtocol.TCP && protocol != TransportProtocol.UDP) {
            return PacketInfo(PacketParseStatus.OK, version, protocol, source, destination, ipHeaderLength = offset, packetLength = totalLength)
        }
        if (totalLength - offset < 4) {
            return PacketInfo(PacketParseStatus.TRUNCATED_TRANSPORT_HEADER, version, protocol, source, destination, ipHeaderLength = offset, packetLength = totalLength)
        }
        val srcPort = u16(p, offset)
        val dstPort = u16(p, offset + 2)
        val headerLength = if (protocol == TransportProtocol.TCP) {
            if (totalLength - offset < 20) return PacketInfo(PacketParseStatus.TRUNCATED_TRANSPORT_HEADER, version, protocol, source, destination, srcPort, dstPort, offset, packetLength = totalLength)
            ((p[offset + 12].toInt() ushr 4) and 0x0f) * 4
        } else {
            if (totalLength - offset < 8) return PacketInfo(PacketParseStatus.TRUNCATED_TRANSPORT_HEADER, version, protocol, source, destination, srcPort, dstPort, offset, packetLength = totalLength)
            u16(p, offset + 4).let { udpLength ->
                if (udpLength < 8 || udpLength > totalLength - offset) 0 else 8
            }
        }
        if (headerLength < if (protocol == TransportProtocol.TCP) 20 else 8 ||
            offset + headerLength > totalLength) {
            return PacketInfo(PacketParseStatus.INVALID_TRANSPORT_HEADER, version, protocol, source, destination, srcPort, dstPort, offset, packetLength = totalLength)
        }
        return PacketInfo(PacketParseStatus.OK, version, protocol, source, destination, srcPort, dstPort, offset, headerLength, totalLength)
    }

    private fun mapProtocol(value: Int, ipv6: Boolean): TransportProtocol = when (value) {
        6 -> TransportProtocol.TCP
        17 -> TransportProtocol.UDP
        1 -> TransportProtocol.ICMP
        58 -> if (ipv6) TransportProtocol.ICMPV6 else TransportProtocol.OTHER
        else -> TransportProtocol.OTHER
    }

    private fun u16(p: ByteArray, offset: Int): Int =
        ((p[offset].toInt() and 0xff) shl 8) or (p[offset + 1].toInt() and 0xff)

    private fun ipv6Address(p: ByteArray, offset: Int): String =
        (0 until 8).joinToString(":") { i ->
            "%x".format((u16(p, offset + i * 2)))
        }
}
