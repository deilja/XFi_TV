package online.deilja.xfitv

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PacketInspectorTest {
    @Test fun parsesIpv4UdpPorts() {
        val p = ipv4(28, 17); put16(p,20,53000); put16(p,22,443); put16(p,24,8)
        val i = PacketInspector.inspect(p)
        assertEquals(PacketParseStatus.OK,i.status); assertEquals(53000,i.sourcePort); assertEquals(443,i.destinationPort)
        assertEquals(8,i.udpLength); assertEquals("192.0.2.1",i.sourceAddress)
    }
    @Test fun parsesIpv6TcpAfterHopByHopAndReportsFields() {
        val p = ipv6(28,0); p[40]=6; p[41]=0
        put16(p,48,12345); put16(p,50,443); put32(p,52,0x10203040L); put32(p,56,0x50607080L)
        p[60]=0x50; p[61]=0x12
        val i=PacketInspector.inspect(p)
        assertEquals(PacketParseStatus.OK,i.status); assertEquals(48,i.ipHeaderLength)
        assertEquals(0x10203040L,i.tcpSequenceNumber); assertEquals(0x50607080L,i.tcpAcknowledgmentNumber)
        assertEquals(0x12,i.tcpFlags)
    }
    @Test fun detectsIpv6NonInitialFragmentWithoutPorts() {
        val p=ipv6(16,44); p[40]=17; put16(p,42,8)
        val i=PacketInspector.inspect(p)
        assertEquals(PacketParseStatus.NON_INITIAL_FRAGMENT,i.status); assertNull(i.sourcePort)
    }
    @Test fun rejectsMalformedIpv6ExtensionLength() {
        val p=ipv6(8,0); p[40]=6; p[41]=10
        assertEquals(PacketParseStatus.INVALID_IPV6_EXTENSION_HEADER,PacketInspector.inspect(p).status)
    }
    @Test fun rejectsTcpDataOffsetBelowMinimum() {
        val p=ipv4(40,6); p[32]=0x40
        assertEquals(PacketParseStatus.INVALID_TRANSPORT_HEADER,PacketInspector.inspect(p).status)
    }
    @Test fun detectsTruncatedIpv4() { assertEquals(PacketParseStatus.TRUNCATED_IP_HEADER,PacketInspector.inspect(byteArrayOf(0x45,0)).status) }
    @Test fun detectsNonInitialIpv4Fragment() {
        val p=ipv4(28,17); put16(p,6,1)
        val i=PacketInspector.inspect(p); assertEquals(PacketParseStatus.NON_INITIAL_FRAGMENT,i.status); assertNull(i.sourcePort)
    }
    private fun ipv4(n:Int, proto:Int):ByteArray {
        val p=ByteArray(n); p[0]=0x45; put16(p,2,n); p[9]=proto.toByte()
        p[12]=192.toByte(); p[13]=0; p[14]=2; p[15]=1; p[16]=198.toByte(); p[17]=51; p[18]=100; p[19]=2
        return p
    }
    private fun ipv6(n:Int, next:Int):ByteArray {
        val p=ByteArray(40+n); p[0]=0x60; put16(p,4,n); p[6]=next.toByte(); p[23]=1; p[39]=2; return p
    }
    private fun put16(p:ByteArray,o:Int,v:Int) { p[o]=(v ushr 8).toByte(); p[o+1]=v.toByte() }
    private fun put32(p:ByteArray,o:Int,v:Long) { p[o]=(v ushr 24).toByte(); p[o+1]=(v ushr 16).toByte(); p[o+2]=(v ushr 8).toByte(); p[o+3]=v.toByte() }
}