package org.singsurf.jns3.generic_protocol.visitors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.singsurf.jns3.Jns3Utils;
import org.singsurf.jns3.application_layer.ChatApplication;
import org.singsurf.jns3.application_layer.dhcp.DHCPMessage;
import org.singsurf.jns3.application_layer.dhcp.DHCPProtocol;
import org.singsurf.jns3.application_layer.dns.DNSMessage;
import org.singsurf.jns3.application_layer.dns.DNSProtocol;
import org.singsurf.jns3.application_layer.dns.DNSVisibilityHelper;
import org.singsurf.jns3.application_layer.http.HTTPClient;
import org.singsurf.jns3.application_layer.http.HTTPServer;
import org.singsurf.jns3.application_layer.http.HTTPVisibilityHelper;
import org.singsurf.jns3.data_link_layer.EthernetFrame;
import org.singsurf.jns3.data_link_layer.MACAddress;
import org.singsurf.jns3.data_link_layer.arp.ARPMessage;
import org.singsurf.jns3.data_link_layer.arp.ARPProtocol;
import org.singsurf.jns3.hardware.DeviceFactory;
import org.singsurf.jns3.hardware.PC;
import org.singsurf.jns3.network_layer.IPAddress;
import org.singsurf.jns3.network_layer.IPPacket;
import org.singsurf.jns3.network_layer.IPProtocol;
import org.singsurf.jns3.network_layer.IPVisibilityHelper;
import org.singsurf.jns3.network_layer.PacketFragmentor;
import org.singsurf.jns3.network_layer.icmp.ICMPMessage;
import org.singsurf.jns3.network_layer.icmp.ICMPProtocol;
import org.singsurf.jns3.transport_layer.tcp.TCPProtocol;
import org.singsurf.jns3.transport_layer.tcp.TCPSegment;
import org.singsurf.jns3.transport_layer.udp.UDPDatagram;
import org.singsurf.jns3.transport_layer.udp.UDPProtocol;

class TestToStringVisitor {

	ToStringVisitor visitor;
	PC pc1;
	PC pc2;
	HTTPVisibilityHelper helper = new HTTPVisibilityHelper();
	DNSVisibilityHelper dnshelper = new DNSVisibilityHelper(); 
	IPVisibilityHelper iphelper = new IPVisibilityHelper();
	
	@BeforeEach
	void setUp() throws Exception {
		pc1 = DeviceFactory.getInstance().createPC("PC1");
		pc2 = DeviceFactory.getInstance().createPC("PC2");
		visitor = new ToStringVisitor(pc1);
	}

	@Test
	void test_visit_EthernetFrame() {
		// arrange
        MACAddress destination = new MACAddress("00:11:22:33:44:55");
        MACAddress source = new MACAddress("66:77:88:99:AA:BB");

        byte[] payload = new byte[] {
            0x48, 0x65, 0x6C, 0x6C, 0x6F, 0x2C, 0x20, 0x45, 0x74, 0x68, 0x65, 0x72, 0x6E, 0x65, 0x74, 0x21
        };
        EthernetFrame frame = new EthernetFrame(destination, source, (short) payload.length, payload);

        // act
        String result = visitor.toString(frame);
        
        // assert
        System.out.println(result);
        String expected = frame.toHeaderString() + "\n  " + frame.getPayloadAsString() + "\n";
        assertEquals(expected, result);
	}

	@Test
	void test_visit_EthernetFrame_with_ARP() {
		// arrange

        ARPMessage arpMessage = new ARPMessage(true,
        	pc1.getMACAddress(), pc1.getIPAddress(), 
        	pc2.getMACAddress(), pc2.getIPAddress()); 
        EthernetFrame frame = new EthernetFrame(
        		pc2.getMACAddress(), pc1.getMACAddress(),
        		ARPProtocol.ARP_ETHER_TYPE, arpMessage.getBytes());
        
        // act
        String result = visitor.toString(frame);
        System.out.println(result);
        
        // assert
        String expected = frame.toHeaderString()
        		+ "\n  " + arpMessage.toString() + "\n";
        assertEquals(expected, result);
	}

	@Test
	void test_ARP() {
		// arrange

        ARPMessage arpMessage = new ARPMessage(true,
        	pc1.getMACAddress(), pc1.getIPAddress(), 
        	pc2.getMACAddress(), pc2.getIPAddress()); 
        
        // act
        String result = visitor.toString(arpMessage);
        System.out.println(result);
        
        // assert
        String expected = arpMessage.toString() + "\n";
        assertEquals(expected, result);
	}

	@Test
	void test_visit_EthernetFrame_with_IP() {
		// arrange
		String content = "Hello IP";
        byte[] data = content.getBytes();
        IPPacket packet = new IPPacket(34, 64,
            pc1.getIPAddress(), pc2.getIPAddress(), data); 

        EthernetFrame frame = new EthernetFrame(
        		pc2.getMACAddress(), pc1.getMACAddress(),
        		IPProtocol.ETHERTYPE, packet.getBytes());
        
        // act
        String result = visitor.toString(frame);
        System.out.println(result);
        
        // assert
        String expected = frame.toHeaderString()
        		+ "\n  " + packet.toHeaderString()
        		+ "\n    " + content + "\n";
        assertEquals(expected, result);
	}

	@Test
	void test_visit_IP_packet() {
		// arrange
		String content = "Hello IP";
        byte[] data = content.getBytes();
        IPPacket packet = new IPPacket(34, 64,
            pc1.getIPAddress(), pc2.getIPAddress(), data); 
        
        // act
        String result = visitor.toString(packet);
        System.out.println(result);
        
        // assert
        String expected = packet.toHeaderString()
        		+ "\n  " + content + "\n";
        assertEquals(expected, result);
	}
	
	@Test
	void icmp_ping() {
		var pingRequest = new ICMPMessage(ICMPMessage.PING_REQUEST_TYPE, 
				(byte) 0, (short) 0x1234, (short) 0x5678);
		String result = visitor.toString(pingRequest);
		System.out.println(result);
		String expected = pingRequest.toHeaderString() + "\n";
		assertEquals(expected, result);
	}

	@Test
	void ttl_exceeded_for_icmp_ping_in_packet() {
		var pingRequest = new ICMPMessage(ICMPMessage.PING_REQUEST_TYPE, 
				(byte) 0, (short) 0x1234, (short) 0x5678);
        IPPacket packet = new IPPacket(ICMPProtocol.IMCP_PROTOCOL, 64,
                pc1.getIPAddress(), pc2.getIPAddress(), pingRequest.getBytes()); 
		
		var errorMsg = pc1.getICMPProtocol().createTTLExpired(packet);
		var errorPacket = new IPPacket(
			ICMPProtocol.IMCP_PROTOCOL, 64,
			pc2.getIPAddress(), packet.getSourceAddress(), 
			errorMsg.getBytes());

		
		String result = visitor.toString(errorPacket);
		System.out.println(result);
		StringBuilder expected = new StringBuilder();
		expected.append(errorPacket.toHeaderString()).append('\n');
		expected.append("  ").append(errorMsg.toHeaderString()).append('\n');
		expected.append("    ").append(packet.toHeaderString()).append('\n');
		expected.append("      ").append(pingRequest.toHeaderString()).append('\n');
		System.out.println(expected);
		assertEquals(expected.toString(), result);
	}

	@Test
	void icmp_to_short() {
		byte[] data = new byte[] { (byte) 0x01, (byte) 0x02, (byte) 0x03, (byte) 0x04 };
		var packet = new IPPacket(ICMPProtocol.IMCP_PROTOCOL, 64, 
				pc1.getIPAddress(), pc1.getIPAddress(), data);
		var errorMsg = pc1.getICMPProtocol().createTooShortError(packet);
      		
		String result = visitor.toString(errorMsg);
		System.out.println(result);
		StringBuilder expected = new StringBuilder();
		expected.append(errorMsg.toHeaderString()).append('\n');
		expected.append("  ").append(packet.toHeaderString()).append('\n');
		expected.append("    ").append("ICMP[type=1 (Unknown Type), code=2 (Unknown Code), checksum=0x0304, rest=0x00000000, len=0]").append('\n');
		assertEquals(expected.toString(), result);
	}

	@Test
	void ttl_exceeded_for_dhcp() {
		var dhcpDiscover = DHCPMessage.createDiscoverMessage(
				pc1.getMACAddress(), pc1.getIPAddress());
		var datagram = new UDPDatagram(DHCPProtocol.DHCP_CLIENT_PORT, 
				DHCPProtocol.DHCP_SERVER_PORT, 
				dhcpDiscover.getBytes());
        IPPacket packet = new IPPacket(UDPProtocol.UDP_PROTOCOL, 64,
                pc1.getIPAddress(), pc2.getIPAddress(), datagram.getBytes()); 
		
		var errorMsg = pc1.getICMPProtocol().createTTLExpired(packet);
		var errorPacket = new IPPacket(
			ICMPProtocol.IMCP_PROTOCOL, 64,
			pc2.getIPAddress(), packet.getSourceAddress(), 
			errorMsg.getBytes());

		
		String result = visitor.toString(errorPacket);
		System.out.println(result);
		var lines = result.split("\n");
		assertEquals(errorPacket.toHeaderString(), lines[0]);
		assertEquals("  "+errorMsg.toHeaderString(), lines[1]);
		assertEquals("    "+packet.toHeaderString(), lines[2]);
		assertEquals("      "+datagram.toHeaderString(), lines[3]);
		assertTrue(lines[4].startsWith("        0000: 01 01 06 00"));
		assertEquals(4+4, lines.length);

	}

	@Test
	void ttl_exceeded_for_http() {
		var http2 = new HTTPServer(pc2,helper.getPageLoader()); 
		var response = helper.getFullResponse(http2,"/table.html");

		short srcPort = 80;
		short destPort = 1234;
		int initialSeqNum=87654321;
		int initialRemoteSeqNum=12345678;
		// MTU minus IP header, TCP header and ICMP header
		int segLen = PacketFragmentor.MIN_MTU - 20 - 20 -8; 
		byte truncatedResponse[] = new byte[segLen];
		System.arraycopy(response.getBytes(), 0, truncatedResponse, 0, segLen);
		var pseudoHeader = new TCPSegment.PseudoHeader(
				pc2.getIPAddress(), pc1.getIPAddress(), TCPProtocol.TCP_PROTOCOL, (short) 20);
		var segment = new TCPSegment(
				srcPort, destPort,
				initialSeqNum, initialRemoteSeqNum, 
				(byte) (TCPSegment.FLAG_PSH | TCPSegment.FLAG_ACK),
				(short) 2048,
				response.getBytes(),
				pseudoHeader);
		var segment2 = new TCPSegment(
				srcPort, destPort,
				initialSeqNum, initialRemoteSeqNum, 
				(byte) (TCPSegment.FLAG_PSH | TCPSegment.FLAG_ACK),
				(short) 2048,
				truncatedResponse,
				pseudoHeader);
        IPPacket packet = new IPPacket(TCPProtocol.TCP_PROTOCOL, 0,
                pc1.getIPAddress(), pc2.getIPAddress(), segment.getBytes()); 
		
		var errorMsg = pc1.getICMPProtocol().createTTLExpired(packet);
		var errorPacket = new IPPacket(
			ICMPProtocol.IMCP_PROTOCOL, 64,
			pc2.getIPAddress(), packet.getSourceAddress(), 
			errorMsg.getBytes());

		
		String result = visitor.toString(errorPacket);
		System.out.println(result);
		var lines = result.split("\n");
		assertEquals(errorPacket.toHeaderString(), lines[0]);
		assertEquals("  "+errorMsg.toHeaderString(), lines[1]);
		assertEquals("    "+packet.toHeaderString(), lines[2]);
		assertEquals("      "+segment2.toHeaderString(), lines[3]);
		assertEquals("        0000: 48 54 54 50 2F 30 2E 31 20 32 30 30 20 4F 4B 0D  HTTP/0.1 200 OK.", lines[4]);
		assertEquals((segLen/16)+4, lines.length);
	}

	@Test
	void packet_with_icmp_ping() {
		var pingRequest = new ICMPMessage(ICMPMessage.PING_REQUEST_TYPE, 
				(byte) 0, (short) 0x1234, (short) 0x5678);
        IPPacket packet = new IPPacket(ICMPProtocol.IMCP_PROTOCOL, 64,
                pc1.getIPAddress(), pc2.getIPAddress(), pingRequest.getBytes()); 

		String result = visitor.toString(packet);
		System.out.println(result);
		String expected = 
				packet.toHeaderString()
				+ "\n  " + pingRequest.toHeaderString() + "\n";
		assertEquals(expected, result);
	}

	@Test
	void frame_with_icmp_ping() {
		var pingRequest = new ICMPMessage(ICMPMessage.PING_REQUEST_TYPE, 
				(byte) 0, (short) 0x1234, (short) 0x5678);
        IPPacket packet = new IPPacket(ICMPProtocol.IMCP_PROTOCOL, 64,
                pc1.getIPAddress(), pc2.getIPAddress(), pingRequest.getBytes()); 
        EthernetFrame frame = new EthernetFrame(
        		pc2.getMACAddress(), pc1.getMACAddress(),
        		IPProtocol.ETHERTYPE, packet.getBytes());

        String result = visitor.toString(frame);
		System.out.println(result);
		String expected = 
				frame.toHeaderString() 
				+ "\n  " + packet.toHeaderString()
				+ "\n    " + pingRequest.toHeaderString() + "\n";
		assertEquals(expected, result);
	}
	
	@Test
	void icmp_param_problem() {
		var pingRequest = new ICMPMessage(ICMPMessage.PING_REQUEST_TYPE, 
				(byte) 0, (short) 0x1234, (short) 0x5678);
        IPPacket packet = new IPPacket(0x53, 64,
                pc1.getIPAddress(), pc2.getIPAddress(), pingRequest.getBytes()); 
		
		var errorMsg = pc1.getICMPProtocol().createParamProblem(packet,9);
		var errorPacket = new IPPacket(
			ICMPProtocol.IMCP_PROTOCOL, 64,
			pc2.getIPAddress(), packet.getSourceAddress(), 
			errorMsg.getBytes());

		
		String result = visitor.toString(errorPacket);
		System.out.println(result);
		StringBuilder expected = new StringBuilder();
		expected.append(errorPacket.toHeaderString()).append('\n');
		expected.append("  ").append(errorMsg.toHeaderString()).append('\n');
		expected.append("    ").append(packet.toHeaderString()).append('\n');
		expected.append("      0000: 08 00 97 4B 12 34 56 78                          ...K.4Vx").append('\n');
		assertEquals(expected.toString(), result);
		
		System.out.println(Jns3Utils.odxc(errorMsg.getBytes()));
	}

	@Test
	void udp_datagram() {
		short srcPort = 1234;
		short destPort = 5678;
		String content = "Hello UDP";
        byte[] data = content.getBytes();
		var udpDatagram = new UDPDatagram(srcPort, destPort, data);

		String result = visitor.toString(udpDatagram);
		System.out.println(result);
		String expected = udpDatagram.toHeaderString() + "\n"
				+ "  " + content + "\n";
		assertEquals(expected, result);
	}

	@Test
	void packet_with_udp_datagram() {
		short srcPort = 1234;
		short destPort = 5678;
		String content = "Hello UDP";
        byte[] data = content.getBytes();
		var datagram = new UDPDatagram(srcPort, destPort, data);
		IPAddress srcIP = pc1.getIPAddress();
		IPAddress destIP = pc2.getIPAddress();
		var cloned = datagram.cloneWithNewIPs(srcIP, destIP);
        IPPacket packet = new IPPacket(UDPProtocol.UDP_PROTOCOL, 
        		64, srcIP, destIP, cloned.getBytes());

		String result = visitor.toString(packet);
		System.out.println(result);
		String expected = 
				packet.toHeaderString() + "\n"
				+ "  " + cloned.toHeaderString() + "\n"
				+ "    " + content + "\n";
		assertEquals(expected, result);
	}

	@Test
	void frame_with_udp_datagram() {
		short srcPort = 1234;
		short destPort = 5678;
		String content = "Hello UDP";
        byte[] data = content.getBytes();
		var udpDatagram = new UDPDatagram(srcPort, destPort, data);
		IPAddress srcIP = pc1.getIPAddress();
		IPAddress destIP = pc2.getIPAddress();
		var cloned = udpDatagram.cloneWithNewIPs(srcIP, destIP);
        IPPacket packet = new IPPacket(UDPProtocol.UDP_PROTOCOL, 
        		64, srcIP, destIP, cloned.getBytes());
        		
        EthernetFrame frame = new EthernetFrame(
        		pc2.getMACAddress(), pc1.getMACAddress(),
        		IPProtocol.ETHERTYPE, packet.getBytes());

        String result = visitor.toString(frame);
		System.out.println(result);
		String expected = 
				frame.toHeaderString() + "\n"
				+ "  " + packet.toHeaderString() + "\n"
				+ "    " + cloned.toHeaderString() + "\n"
				+ "      " + content + "\n";
		assertEquals(expected, result);
	}

	@Test
	void dhcp_discover() {
		var dhcpDiscover = DHCPMessage.createDiscoverMessage(pc1.getMACAddress(), pc1.getIPAddress());
		String result = visitor.toString(dhcpDiscover);
		System.out.println(result);
		StringBuilder expected = new StringBuilder(dhcpDiscover.toHeaderString() + "\n");
		var options = dhcpDiscover.getOptions();
		expected.append("  ").append(options.get(0)).append("\n");
		expected.append("  ").append(options.get(1)).append("\n");
		assertEquals(expected.toString(), result);
	}

	@Test
	void dhcp_discover_in_datagram() {
		var dhcpDiscover = DHCPMessage.createDiscoverMessage(
				pc1.getMACAddress(), pc1.getIPAddress());
		var datagram = new UDPDatagram(DHCPProtocol.DHCP_CLIENT_PORT, 
				DHCPProtocol.DHCP_SERVER_PORT, 
				dhcpDiscover.getBytes());
		
		String result = visitor.toString(datagram);
		System.out.println(result);
		StringBuilder expected = new StringBuilder();
		expected.append(datagram.toHeaderString()).append("\n");
		expected.append("  ").append(dhcpDiscover.toHeaderString() + "\n");
		var options = dhcpDiscover.getOptions();
		expected.append("    ").append(options.get(0)).append("\n");
		expected.append("    ").append(options.get(1)).append("\n");
		assertEquals(expected.toString(), result);
	}

	@Test
	void dhcp_discover_in_packet() {
		var dhcpDiscover = DHCPMessage.createDiscoverMessage(
				pc1.getMACAddress(), pc1.getIPAddress());
		var datagram = new UDPDatagram(DHCPProtocol.DHCP_CLIENT_PORT, 
				DHCPProtocol.DHCP_SERVER_PORT, 
				dhcpDiscover.getBytes());
		IPAddress srcIP = pc1.getIPAddress();
		IPAddress destIP = pc2.getIPAddress();
		var cloned = datagram.cloneWithNewIPs(srcIP, destIP);
		IPPacket packet = new IPPacket(UDPProtocol.UDP_PROTOCOL, 
				64, srcIP, destIP, cloned.getBytes());
		
		String result = visitor.toString(packet);
		System.out.println(result);
		StringBuilder expected = new StringBuilder();
		expected.append(packet.toHeaderString()).append("\n");
		expected.append("  ").append(cloned.toHeaderString()).append("\n");
		expected.append("    ").append(dhcpDiscover.toHeaderString() + "\n");
		var options = dhcpDiscover.getOptions();
		expected.append("      ").append(options.get(0)).append("\n");
		expected.append("      ").append(options.get(1)).append("\n");
		assertEquals(expected.toString(), result);
	}

	@Test
	void dhcp_discover_in_frame() {
		var dhcpDiscover = DHCPMessage.createDiscoverMessage(
				pc1.getMACAddress(), pc1.getIPAddress());
		var datagram = new UDPDatagram(DHCPProtocol.DHCP_CLIENT_PORT, 
				DHCPProtocol.DHCP_SERVER_PORT, 
				dhcpDiscover.getBytes());
		IPAddress srcIP = pc1.getIPAddress();
		IPAddress destIP = pc2.getIPAddress();
		var cloned = datagram.cloneWithNewIPs(srcIP, destIP);
        IPPacket packet = new IPPacket(UDPProtocol.UDP_PROTOCOL, 
        		64, srcIP, destIP, cloned.getBytes());
        EthernetFrame frame = new EthernetFrame(
        		pc2.getMACAddress(), pc1.getMACAddress(),
        		IPProtocol.ETHERTYPE, packet.getBytes());
		
		String result = visitor.toString(frame);
		System.out.println(result);
		StringBuilder expected = new StringBuilder();
		expected.append(frame.toHeaderString()).append("\n");
		expected.append("  ").append(packet.toHeaderString()).append("\n");
		expected.append("    ").append(cloned.toHeaderString()).append("\n");
		expected.append("      ").append(dhcpDiscover.toHeaderString() + "\n");
		var options = dhcpDiscover.getOptions();
		expected.append("        ").append(options.get(0)).append("\n");
		expected.append("        ").append(options.get(1)).append("\n");
		assertEquals(expected.toString(), result);
	}

	@Test
	void chat_massage_in_udp_datagram() {
		var datagram = new UDPDatagram(ChatApplication.PRIVATE_PORT, 
				ChatApplication.PUBLIC_PORT, "Chat hello".getBytes());

		String result = visitor.toString(datagram);
		System.out.println(result);
		String expected = datagram.toHeaderString() + "\n"
				+ "  Chat hello\n";
		assertEquals(expected, result);
	}

	@Test
	void tcp_syn_in_packet() {
		short srcPort = 1234;
		short destPort = 5678;
		int initialSeqNum=87654321;
		int initialRemoteSeqNum=0;
		
		var pseudoHeader = new TCPSegment.PseudoHeader(
				pc1.getIPAddress(), pc2.getIPAddress(), TCPProtocol.TCP_PROTOCOL, (short) 20);
		var snycDatagram = new TCPSegment(
				srcPort, destPort,
				initialSeqNum, initialRemoteSeqNum, 
				TCPSegment.FLAG_SYN, 
				(short) 2048,
				new byte[0], 
				pseudoHeader);
		var packet = snycDatagram.toPacket();
		
		String result = visitor.toString(packet);
		System.out.println(result);	
		
		String expected = packet.toHeaderString() + "\n"
				+ "  " + snycDatagram.toHeaderString() + "\n";
		assertEquals(expected, result);
	}

	@Test
	void http_req_syn_in_packet() {
		var http1 = new HTTPClient(pc1); 
		String request = helper.getRequestString(http1,"/index.html");
		
		short srcPort = 1234;
		short destPort = 80;
		int initialSeqNum=87654321;
		int initialRemoteSeqNum=0;
		
		var pseudoHeader = new TCPSegment.PseudoHeader(
				pc1.getIPAddress(), pc2.getIPAddress(), TCPProtocol.TCP_PROTOCOL, (short) 20);
		var snycDatagram = new TCPSegment(
				srcPort, destPort,
				initialSeqNum, initialRemoteSeqNum, 
				TCPSegment.FLAG_SYN,
				(short) 2048,
				request.getBytes(),
				pseudoHeader);
		var packet = snycDatagram.toPacket();
		
		String result = visitor.toString(packet);
		System.out.println("["+result+"]");
		var lines = request.split("\n");
		
		StringBuilder expected = new StringBuilder();
		expected.append(packet.toHeaderString()).append("\n");
		expected.append("  ").append(snycDatagram.toHeaderString()).append("\n");
		for(String line: lines) {
			expected.append("    ").append(line).append("\n");
		}
				
		assertEquals(expected.toString(), result);
	}

	
	@Test
	void http_response_fragmented_packets() {
		var http2 = new HTTPServer(pc2,helper.getPageLoader()); 
		var response = helper.getFullResponse(http2,"/table.html");

		short srcPort = 80;
		short destPort = 1234;
		int initialSeqNum=87654321;
		int initialRemoteSeqNum=12345678;
		int MTU = 576;
		var pseudoHeader = new TCPSegment.PseudoHeader(
				pc2.getIPAddress(), pc1.getIPAddress(), TCPProtocol.TCP_PROTOCOL, (short) 20);
		var segment = new TCPSegment(
				srcPort, destPort,
				initialSeqNum, initialRemoteSeqNum, 
				(byte) (TCPSegment.FLAG_PSH | TCPSegment.FLAG_ACK),
				(short) 2048,
				response.getBytes(),
				pseudoHeader);
		var packet = segment.toPacket();
		
		pc1.getIPProtocol().setFragmentSize(MTU);
		var fragments = iphelper.getFragments(pc1,packet);
		
		String result1 = visitor.toString(fragments.get(0));
		System.out.println(result1);
		var lines = result1.split("\n");
		
		assertEquals(38, lines.length);
		
		assertEquals(fragments.get(0).toHeaderString(), lines[0]);
		assertEquals("  !"+segment.toHeaderString().replaceFirst("6416","532"),lines[1]);
		assertEquals("      HTTP/0.1 200 OK\r", lines[2]);		
		assertEquals("      0xFF17 -232\r", lines[37]);

		String result2 = visitor.toString(fragments.get(1));
		System.out.println(result2);
		lines = result2.split("\n");
		
		assertEquals(46, lines.length);
		assertEquals(fragments.get(1).toHeaderString(), lines[0]);
		assertEquals("  !TCPSegment(fragment)", lines[1]);
		assertEquals("    ", lines[2]);
		assertEquals("    0xFF18 -231\r", lines[3]);
		assertEquals("    0xFF19 -230\r", lines[4]);
		assertEquals("    0xFF41 -190\r", lines[44]);
		assertEquals("    0xFF4", lines[45]);	
	}

	@Test
	void A_query_inside_a_packet() {
		String domainStr = "en.wikipedia.org";
		var msg = dnshelper.createQuery(pc1.getDNSProtocol(),DNSMessage.TYPE_A, domainStr);

		var datagram = new UDPDatagram((short) 1234, 
				DNSProtocol.DNS_PORT, 
				msg.getBytes());
		IPAddress srcIP = pc1.getIPAddress();
		IPAddress destIP = pc2.getIPAddress();
		var cloned = datagram.cloneWithNewIPs(srcIP, destIP);
        IPPacket packet = new IPPacket(UDPProtocol.UDP_PROTOCOL, 
        		64, srcIP, destIP, cloned.getBytes());

		String result = visitor.toString(packet);
		System.out.println(result);
		
		StringBuilder expected = new StringBuilder();
		expected.append(packet.toHeaderString()).append("\n");
		expected.append("  ").append(cloned.toHeaderString()).append("\n");
		expected.append("    ").append(msg.toHeaderString()).append("\n");
		expected.append("      ").append(msg.getQuestion(0).toString()).append("\n");

		assertEquals(expected.toString(), result);
	}

	@Test
	void DNS_A_query() {
		String domainStr = "en.wikipedia.org";
		var msg = dnshelper.createQuery(pc1.getDNSProtocol(),DNSMessage.TYPE_A, domainStr);

		String result = visitor.toString(msg);
		System.out.println(result);
		
		StringBuilder expected = new StringBuilder();
		expected.append(msg.toHeaderString()).append("\n");
		expected.append("  ").append(msg.getQuestion(0).toString()).append("\n");

		assertEquals(expected.toString(), result);
	}

}
