package online.deilja.xfitv

/** Bounded, read-only IPv4/IPv6 packet inspection. Never changes networking. */
enum class IpVersion { IPV4, IPV6 }
enum class TransportProtocol { TCP, UDP, ICMP, ICMPV6, OTHER }
enum class PacketParseStatus {
    OK, EMPTY_PACKET, UNSUPPORTED_IP_VERSION, TRUNCATED_IP_HEADER, INVALID_IP_HEADER,
    TRUNCATED_TRANSPORT_HEADER, INVALID_TRANSPORT_HEADER, NON_INITIAL_FRAGMENT,
    IPV6_EXTENSION_HEADER_UNSUPPORTED, IPV6_EXTENSION_CHAIN_TOO_LONG, INVALID_IPV6_EXTENSION_HEADER
}
data class PacketInfo(
    val status: PacketParseStatus, val ipVersion: IpVersion? = null,
    val protocol: TransportProtocol? = null, val sourceAddress: String? = null,
    val destinationAddress: String? = null, val sourcePort: Int? = null,
    val destinationPort: Int? = null, val ipHeaderLength: Int? = null,
    val transportHeaderLength: Int? = null, val packetLength: Int,
    val tcpSequenceNumber: Long? = null, val tcpAcknowledgmentNumber: Long? = null,
    val tcpFlags: Int? = null, val udpLength: Int? = null
)
object PacketInspector {
    private const val MAX_EXT_HEADERS = 8
    private const val MAX_EXT_BYTES = 256
    fun inspect(packet: ByteArray): PacketInfo {
        if (packet.isEmpty()) return PacketInfo(PacketParseStatus.EMPTY_PACKET, packetLength = 0)
        return when ((packet[0].toInt() ushr 4) and 15) {
            4 -> ipv4(packet)
            6 -> ipv6(packet)
            else -> PacketInfo(PacketParseStatus.UNSUPPORTED_IP_VERSION, packetLength = packet.size)
        }
    }
    private fun ipv4(p: ByteArray): PacketInfo {
        if (p.size < 20) return PacketInfo(PacketParseStatus.TRUNCATED_IP_HEADER, ipVersion = IpVersion.IPV4, packetLength = p.size)
        val ihl = (p[0].toInt() and 15) * 4
        val total = u16(p, 2)
        if (ihl < 20 || ihl > p.size || total < ihl || total > p.size)
            return PacketInfo(PacketParseStatus.INVALID_IP_HEADER, ipVersion = IpVersion.IPV4, packetLength = p.size)
        val proto = mapProtocol(p[9].toInt() and 255, false)
        val src = (12..15).joinToString(".") { (p[it].toInt() and 255).toString() }
        val dst = (16..19).joinToString(".") { (p[it].toInt() and 255).toString() }
        if ((u16(p, 6) and 0x1fff) != 0 && (proto == TransportProtocol.TCP || proto == TransportProtocol.UDP))
            return PacketInfo(PacketParseStatus.NON_INITIAL_FRAGMENT, IpVersion.IPV4, proto, src, dst, ipHeaderLength = ihl, packetLength = total)
        return transport(p, ihl, total, IpVersion.IPV4, proto, src, dst)
    }
    private fun ipv6(p: ByteArray): PacketInfo {
        if (p.size < 40) return PacketInfo(PacketParseStatus.TRUNCATED_IP_HEADER, ipVersion = IpVersion.IPV6, packetLength = p.size)
        val total = 40 + u16(p, 4)
        if (total > p.size) return PacketInfo(PacketParseStatus.INVALID_IP_HEADER, ipVersion = IpVersion.IPV6, packetLength = p.size)
        val src = ipv6Address(p, 8); val dst = ipv6Address(p, 24)
        var next = p[6].toInt() and 255; var off = 40; var count = 0; var bytes = 0
        while (next == 0 || next == 43 || next == 60 || next == 44 || next == 51) {
            if (++count > MAX_EXT_HEADERS || bytes >= MAX_EXT_BYTES)
                return ipv6Error(PacketParseStatus.IPV6_EXTENSION_CHAIN_TOO_LONG, src, dst, off, total)
            if (off + 2 > total) return ipv6Error(PacketParseStatus.INVALID_IPV6_EXTENSION_HEADER, src, dst, off, total)
            val following = p[off].toInt() and 255
            val len = when (next) {
                44 -> 8
                51 -> ((p[off + 1].toInt() and 255) + 2) * 4
                else -> ((p[off + 1].toInt() and 255) + 1) * 8
            }
            if (len < 8 || off + len > total || bytes + len > MAX_EXT_BYTES)
                return ipv6Error(PacketParseStatus.INVALID_IPV6_EXTENSION_HEADER, src, dst, off, total)
            if (next == 44 && ((u16(p, off + 2) ushr 3) and 0x1fff) != 0)
                return PacketInfo(PacketParseStatus.NON_INITIAL_FRAGMENT, IpVersion.IPV6, mapProtocol(following, true), src, dst, ipHeaderLength = off + 8, packetLength = total)
            off += len; bytes += len; next = following
        }
        if (next == 50 || next == 59)
            return PacketInfo(PacketParseStatus.OK, IpVersion.IPV6, TransportProtocol.OTHER, src, dst, ipHeaderLength = off, packetLength = total)
        if (next == 135 || next == 139 || next == 140 || next == 253 || next == 254)
            return ipv6Error(PacketParseStatus.IPV6_EXTENSION_HEADER_UNSUPPORTED, src, dst, off, total)
        return transport(p, off, total, IpVersion.IPV6, mapProtocol(next, true), src, dst)
    }
    private fun ipv6Error(s: PacketParseStatus, src: String, dst: String, off: Int, total: Int) =
        PacketInfo(s, IpVersion.IPV6, sourceAddress = src, destinationAddress = dst, ipHeaderLength = off, packetLength = total)
    private fun transport(p: ByteArray, off: Int, total: Int, version: IpVersion, proto: TransportProtocol, src: String, dst: String): PacketInfo {
        if (proto != TransportProtocol.TCP && proto != TransportProtocol.UDP)
            return PacketInfo(PacketParseStatus.OK, version, proto, src, dst, ipHeaderLength = off, packetLength = total)
        if (total - off < 4) return PacketInfo(PacketParseStatus.TRUNCATED_TRANSPORT_HEADER, version, proto, src, dst, ipHeaderLength = off, packetLength = total)
        val sp = u16(p, off); val dp = u16(p, off + 2)
        if (proto == TransportProtocol.TCP) {
            if (total - off < 20) return transportError(PacketParseStatus.TRUNCATED_TRANSPORT_HEADER, version, proto, src, dst, sp, dp, off, total)
            val h = ((p[off + 12].toInt() ushr 4) and 15) * 4
            if (h < 20 || off + h > total) return transportError(PacketParseStatus.INVALID_TRANSPORT_HEADER, version, proto, src, dst, sp, dp, off, total)
            return PacketInfo(PacketParseStatus.OK, version, proto, src, dst, sp, dp, off, h, total, u32(p, off + 4), u32(p, off + 8), p[off + 13].toInt() and 255)
        }
        if (total - off < 8) return transportError(PacketParseStatus.TRUNCATED_TRANSPORT_HEADER, version, proto, src, dst, sp, dp, off, total)
        val len = u16(p, off + 4)
        if (len < 8 || len > total - off) return transportError(PacketParseStatus.INVALID_TRANSPORT_HEADER, version, proto, src, dst, sp, dp, off, total)
        return PacketInfo(PacketParseStatus.OK, version, proto, src, dst, sp, dp, off, 8, total, udpLength = len)
    }
    private fun transportError(s: PacketParseStatus, v: IpVersion, p: TransportProtocol, a: String, b: String, sp: Int, dp: Int, off: Int, total: Int) =
        PacketInfo(s, v, p, a, b, sp, dp, ipHeaderLength = off, packetLength = total)
    private fun mapProtocol(n: Int, v6: Boolean) = when (n) {
        6 -> TransportProtocol.TCP; 17 -> TransportProtocol.UDP; 1 -> TransportProtocol.ICMP
        58 -> if (v6) TransportProtocol.ICMPV6 else TransportProtocol.OTHER
        else -> TransportProtocol.OTHER
    }
    private fun u16(p: ByteArray, o: Int) = ((p[o].toInt() and 255) shl 8) or (p[o + 1].toInt() and 255)
    private fun u32(p: ByteArray, o: Int): Long =
        ((p[o].toLong() and 255) shl 24) or ((p[o + 1].toLong() and 255) shl 16) or
        ((p[o + 2].toLong() and 255) shl 8) or (p[o + 3].toLong() and 255)
    private fun ipv6Address(p: ByteArray, o: Int) = (0 until 8).joinToString(":") { "%x".format(u16(p, o + it * 2)) }
}