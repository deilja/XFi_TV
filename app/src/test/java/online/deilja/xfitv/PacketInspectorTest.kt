package online.deilja.xfitv

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PacketInspectorTest {
    @Test
    fun parsesIpv4UdpPorts() {
        val p = ByteArray(28)
        p[0] = 0x45
        put16(p, 2, 28)
        p[9] = 17
        p[12] = 192.toByte(); p[13] = 0.toByte(); p[14] = 2; p[15] = 1
        p[16] = 198.toByte(); p[17] = 51; p[18] = 100; p[19] = 2
        put16(p, 20, 53000); put16(p, 22, 443); put16(p, 24, 8)
        val info = PacketInspector.inspect(p)
        assertEquals(PacketParseStatus.OK, info.status)
        assertEquals(IpVersion.IPV4, info.ipVersion)
        assertEquals(TransportProtocol.UDP, info.protocol)
        assertEquals(53000, info.sourcePort)
        assertEquals(443, info.destinationPort)
        assertEquals("192.0.2.1", info.sourceAddress)
    }

    @Test
    fun parsesIpv6TcpPorts() {
        val p = ByteArray(60)
        p[0] = 0x60
        put16(p, 4, 20)
        p[6] = 6
        p[8 + 15] = 1
        p[24 + 15] = 2
        put16(p, 40, 12345); put16(p, 42, 443)
        p[52] = 0x50
        val info = PacketInspector.inspect(p)
        assertEquals(PacketParseStatus.OK, info.status)
        assertEquals(IpVersion.IPV6, info.ipVersion)
        assertEquals(TransportProtocol.TCP, info.protocol)
        assertEquals(12345, info.sourcePort)
        assertEquals(443, info.destinationPort)
    }

    @Test
    fun refusesIpv6ExtensionHeaderInsteadOfMisparsing() {
        val p = ByteArray(48)
        p[0] = 0x60
        put16(p, 4, 8)
        p[6] = 0 // Hop-by-hop options
        assertEquals(PacketParseStatus.IPV6_EXTENSION_HEADER_UNSUPPORTED, PacketInspector.inspect(p).status)
    }

    @Test
    fun detectsTruncatedIpv4() {
        assertEquals(PacketParseStatus.TRUNCATED_IP_HEADER, PacketInspector.inspect(byteArrayOf(0x45, 0x00)).status)
    }

    @Test
    fun detectsNonInitialIpv4Fragment() {
        val p = ByteArray(28)
        p[0] = 0x45
        put16(p, 2, 28)
        put16(p, 6, 1)
        p[9] = 17
        assertEquals(PacketParseStatus.NON_INITIAL_FRAGMENT, PacketInspector.inspect(p).status)
        assertNull(PacketInspector.inspect(p).sourcePort)
    }

    private fun put16(p: ByteArray, offset: Int, value: Int) {
        p[offset] = (value ushr 8).toByte()
        p[offset + 1] = value.toByte()
    }
}
