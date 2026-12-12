package org.singsurf.jns3.hardware;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.singsurf.jns3.GlobalWallClock;
import org.singsurf.jns3.Jns3Logger;
import org.singsurf.jns3.application_layer.ChatApplication;
import org.singsurf.jns3.network_layer.EthernetPacketSender;
import org.singsurf.jns3.network_layer.IPAddress;
import org.singsurf.jns3.network_layer.IPFrameHandler;
import org.singsurf.jns3.network_layer.IPPacket;
import org.singsurf.jns3.network_layer.IPProtocol;
import org.singsurf.jns3.physical_layer.BufferedConnection;
import org.singsurf.jns3.physical_layer.SimpleConnection;
import org.singsurf.jns3.transport_layer.tcp.TCPProtocol;

class TestTheInternet {

	TheInternet theInternet;
	HomeRouter router1;
	PC pc1;
	PC pc2;
	PC pc3;
	PC pc4;
	HomeRouter router2;
	PC pc5;
	
	@BeforeEach
	void setUp() throws Exception {
		DeviceFactory deviceFactory = DeviceFactory.getInstance();
		theInternet = deviceFactory.createTheInternet("INT");
		router1 = deviceFactory.createHomeRouter("HR1");
		pc1 = deviceFactory.createPC("PC1",IPProtocol.ANY_ADDRESS);
		pc2 = deviceFactory.createPC("PC2",IPProtocol.ANY_ADDRESS);	
		pc3 = deviceFactory.createPC("PC3",IPProtocol.ANY_ADDRESS);
		pc4 = deviceFactory.createPC("PC4",IPProtocol.ANY_ADDRESS);

		router2 = deviceFactory.createHomeRouter("HR2");
		pc5 = deviceFactory.createPC("PC5",IPProtocol.ANY_ADDRESS);
		
		var connection1 = new SimpleConnection(router1.getEndPoint(0), pc1.getEndPoint());
		var connection2 = new SimpleConnection(router1.getEndPoint(1), pc2.getEndPoint());
		var connection3 = new SimpleConnection(router1.getEndPoint(2), pc3.getEndPoint());
		var connection4 = new SimpleConnection(router1.getEndPoint(3), pc4.getEndPoint());
		var connection5 = new BufferedConnection(router1.getEndPoint(4), theInternet.getEndPoint(0));

		var connection6 = new BufferedConnection(router2.getEndPoint(4), theInternet.getEndPoint(1));
		var connection7 = new SimpleConnection(router2.getEndPoint(2), pc5.getEndPoint());

		assertNotNull(connection1);
		assertNotNull(connection2);
		assertNotNull(connection3);
		assertNotNull(connection4);
		assertNotNull(connection5);
		assertNotNull(connection6);
		assertNotNull(connection7);

		theInternet.registerDevice(0, router1);
		router1.registerDevice(4, theInternet);
		
		theInternet.registerDevice(1, router2);
		router2.registerDevice(4, theInternet);

		pc1.getDHCPProtocol().startDiscovery();
		GlobalWallClock.advanceBy(6);
		pc2.getDHCPProtocol().startDiscovery();
		pc5.getDHCPProtocol().startDiscovery();
		GlobalWallClock.advanceBy(6);
		pc3.getDHCPProtocol().startDiscovery();
		GlobalWallClock.advanceBy(6);
		pc4.getDHCPProtocol().startDiscovery();
		GlobalWallClock.advanceBy(6);
		
		Jns3Logger.println();
		assertTrue(Jns3Logger.isErrorFree());

		ChatApplication.showPrompts = false;
	}
	
	@Test
	void testSetup() {
		var prefix = theInternet.getPrefix();
		var s = prefix.toString();
		assertEquals("0.0.0.0/0", s);

		var pub = theInternet.getPublicIP();
		assertEquals("195.66.226.16", pub.toString());
		
		assertEquals("0.0.0.0", theInternet.getSubnetMask().toString());
		
		prefix = router1.getPrefix();
		s = prefix.toString();
		assertTrue(s.startsWith("81."));
		assertTrue(s.endsWith(".0/24"));

		pub = router1.getPublicIP();
		var pubStr = pub.toString();
		assertTrue(pubStr.startsWith("81."));
		assertTrue(pubStr.endsWith(".0"));
		assertEquals("255.255.255.0", router1.getSubnetMask().toString());

		prefix = router1.getPrefix();
		s = prefix.toString();
		assertTrue(s.startsWith("81."));
		assertTrue(s.endsWith(".0/24"));

		var pub2 = router2.getPublicIP();
		pubStr = pub2.toString();
		assertTrue(pubStr.startsWith("81."));
		assertTrue(pubStr.endsWith(".0"));
		assertEquals("255.255.255.0", router1.getSubnetMask().toString());

		assertNotEquals(pub, pub2);
		System.out.println(theInternet);
		System.out.println(router1);
		System.out.println(pc1);
		System.out.println(pc2);
		System.out.println(pc3);
		System.out.println(pc4);
		System.out.println(router2);
		System.out.println(pc5);
		
		Jns3Logger.println();
//		Jns3Logger.clearLog();
	}

	@Test
	void send_packet_to_the_internet() {
		System.out.println(theInternet);
		System.out.println(router1);
		System.out.println(pc1);

		Jns3Logger.clearLog();
		byte[] payload = "Hello from PC1".getBytes();
		
        IPPacket packet = new IPPacket(TCPProtocol.TCP_PROTOCOL, 64,
            pc1.getIPAddress(), theInternet.getIPAddress(), payload);
		
		var fs1 = pc1.getIPProtocol().getPacketSender();
		fs1.send(packet);
		GlobalWallClock.advanceBy(10);
		Jns3Logger.println();
		assertEquals(1, Jns3Logger.size());
		assertEquals("INT", Jns3Logger.getItem(0).deviceName());
		assertEquals(Jns3Logger.LogLevel.RECEIVED, 
				Jns3Logger.getItem(0).level());
	}

	@Test
	public void can_ping_the_internet() throws IOException {		
		Jns3Logger.clearLog();
		System.out.println(theInternet);
		System.out.println(router1);
		System.out.println(pc1);
		System.out.println(pc2);
		System.out.println(pc3);
		System.out.println(pc4);

		Jns3Logger.clearLog();
		Jns3Logger.startCapture();
		pc1.getICMPProtocol().sendPingRequest(theInternet.getIPAddress(), 64);
		GlobalWallClock.advanceBy(10);
		var output = Jns3Logger.endCapture();
		System.out.println(Jns3Logger.asString());
		System.out.println("Captured output:\n"+output);
		var lines = output.split("\n");
		assertEquals(2, lines.length);
		assertEquals("PING " + theInternet.getIPAddress() + " 28 bytes of data.", lines[0].trim());
		assertEquals("28 bytes from "+theInternet.getIPAddress()+": icmp_seq=1 ttl=63 time=2 ticks", lines[1].trim());

		assertEquals(2, Jns3Logger.size());
		var item0 = Jns3Logger.getItem(0);
		var item1 = Jns3Logger.getItem(1);
		assertEquals("INT", item0.deviceName());
		assertEquals(Jns3Logger.LogLevel.RECEIVED, item0.level());
		assertTrue(item0.message().startsWith("Received ping request from 81."));
		assertEquals("PC1", item1.deviceName());
		assertEquals(Jns3Logger.LogLevel.RECEIVED, item1.level());
		assertTrue(item1.message().startsWith("Received ping reply from "+theInternet.getIPAddress()));
		assertTrue(Jns3Logger.isErrorFree());
	}

	@Test
	public void can_ping_across_the_internet() throws IOException {		
		System.out.println(theInternet);
		System.out.println(router1);
		System.out.println(pc1);
		System.out.println(router2);
		System.out.println(pc5);
		System.out.println(router1.getRoutingProtocol());
		System.out.println(router2.getRoutingProtocol());

		var pc1pub = router1.getPublicIP(pc1.getIPAddress());
		var pc5pub = router2.getPublicIP(pc5.getIPAddress());
		
		Jns3Logger.clearLog();
		IPFrameHandler.logMessages = true;
		EthernetPacketSender.LOG_MESSAGES = true;
		Jns3Logger.startCapture();
		
		
		pc1.getICMPProtocol().sendPingRequest(pc5pub, 64);
		GlobalWallClock.advanceBy(10);
		var output = Jns3Logger.endCapture();
		System.out.println("Captured output:\n"+output);
		var lines = output.split("\n");
		assertEquals(2, lines.length);
		assertEquals("PING " + pc5pub + " 28 bytes of data.", lines[0].trim());
		assertEquals("28 bytes from "+pc5pub+": icmp_seq=1 ttl=61 time=4 ticks", lines[1].trim());

		System.out.println(Jns3Logger.asString());
		
		var item0 = Jns3Logger.getItem(0);
		assertEquals("PC1-IP", item0.deviceName());
		assertEquals(Jns3Logger.LogLevel.SENT, item0.level());
		assertTrue(item0.message().startsWith(pc1.getMACAddress().toString()));
		var suffix = "Src: " + pc1.getIPAddress() + " Dst: " + pc5pub;
		assertTrue(item0.message().endsWith(suffix));

		var item2 = Jns3Logger.getItem(2);
		assertEquals("HR1-IP", item2.deviceName());
		assertEquals(Jns3Logger.LogLevel.SENT, item2.level());
		assertTrue(item2.message().startsWith(router1.getMACAddress().toString()));
		suffix = "Src: " + pc1pub + " Dst: " + pc5pub;
		assertTrue(item2.message().endsWith(suffix));

		var item4 = Jns3Logger.getItem(4);
		assertEquals("INT-IP", item4.deviceName());
		assertEquals(Jns3Logger.LogLevel.SENT, item4.level());
		assertTrue(item4.message().startsWith(theInternet.getMACAddress().toString()));
		
		IPFrameHandler.logMessages = false;
		EthernetPacketSender.LOG_MESSAGES = false;

	}
	
	@Test
	public void private_chat_across_the_internet() throws IOException {
		System.out.println(theInternet);
		System.out.println(router1);
		System.out.println(pc1);
		System.out.println(router2);
		System.out.println(pc5);

		System.out.println(pc2.getArpProtocol());

		ChatApplication.showPrompts = true;
		Jns3Logger.clearLog();
		
		var pc1pub = router1.getPublicIP(pc1.getIPAddress());
		var pc5pub = router2.getPublicIP(pc5.getIPAddress());
		
		var chat1 = new ChatApplication(pc1,pc5pub);
		var chat2 = new ChatApplication(pc5,pc1pub);
		assertNotNull(chat2);
		chat1.say("Hello from PC1");
		Jns3Logger.startCapture();
		GlobalWallClock.advanceBy(3);
		var output = Jns3Logger.endCapture();
		System.out.print(output);
		assertEquals("PC5: " + pc1pub + " says: Hello from PC1", output.trim());
		
		System.out.println(Jns3Logger.asString());
		assertEquals(0, Jns3Logger.size());
		
		
		System.out.println(pc1.getArpProtocol());
		System.out.println(pc2.getArpProtocol());
		System.out.println(router1.getArpProtocol());
		System.out.println(theInternet.getArpProtocol());
		System.out.println(router2.getArpProtocol());
		System.out.println(pc5.getArpProtocol());

		System.out.println(router1.getRoutingProtocol());
		System.out.println(theInternet.getRoutingProtocol());
		System.out.println(router2.getRoutingProtocol());
	}

	@Test
	public void traceroute_across_the_internet() throws IOException {		
		System.out.println(theInternet);
		System.out.println(router1);
		System.out.println(pc1);
		System.out.println(router2);
		System.out.println(pc5);

		var pc5pub = router2.getPublicIP(pc5.getIPAddress());
		
		Jns3Logger.clearLog();
		Jns3Logger.startCapture();
		pc1.traceroute(pc5pub);
		for(int i=0; i<10; i++) {
//			System.out.println("tick "+i);
			GlobalWallClock.advanceBy(1);
		}
		var output = Jns3Logger.endCapture();
		System.out.println(Jns3Logger.asString());
		System.out.println("Captured output:\n"+output);
		var lines = output.split("\n");
		assertEquals(5, lines.length);
		assertEquals("traceroute to " + pc5pub + ", 64 hops max", lines[0].trim());
		assertEquals("1\t"+router1.getIPAddress()+"\t0 ticks", lines[1].trim());
		assertEquals("2\t"+theInternet.getIPAddress()+"\t2 ticks", lines[2].trim());
		assertEquals("3\t"+router2.getPublicIP()+"\t4 ticks", lines[3].trim());
		assertEquals("4\t"+pc5pub+"\t4 ticks", lines[4].trim());


		assertTrue(Jns3Logger.isErrorFree());
	}

	@Test
	public void traceroute_to_LAN() throws IOException {		
		System.out.println(theInternet);
		System.out.println(router1);
		System.out.println(pc1);
		System.out.println(pc2);
		
		Jns3Logger.clearLog();
		Jns3Logger.startCapture();
		var pc2IP = pc2.getIPAddress();
		pc1.traceroute(pc2IP);
		for(int i=0; i<10; i++) {
//			System.out.println("tick "+i);
			GlobalWallClock.advanceBy(1);
		}
		var output = Jns3Logger.endCapture();
		System.out.println(Jns3Logger.asString());
		System.out.println("Captured output:\n"+output);
		var lines = output.split("\n");
		assertEquals(3, lines.length);
		assertEquals("traceroute to " + pc2IP + ", 64 hops max", lines[0].trim());
		assertEquals("1\t"+router1.getIPAddress()+"\t0 ticks", lines[1].trim());
		assertEquals("2\t"+pc2IP+"\t0 ticks", lines[2].trim());

		assertTrue(Jns3Logger.isErrorFree());
	}

	
	@Test
	public void ping_to_unkown_host() throws IOException {		
		System.out.println(theInternet);
		System.out.println(router1);
		System.out.println(pc1);
		System.out.println(router2);
		System.out.println(router1.getRoutingProtocol());

		var pc1pub = router1.getPublicIP(pc1.getIPAddress());
		var destIP = new IPAddress("138.253.39.2");
		
		Jns3Logger.clearLog();
		IPFrameHandler.logMessages = true;
		EthernetPacketSender.LOG_MESSAGES = true;
		Jns3Logger.startCapture();
		
		
		pc1.getICMPProtocol().sendPingRequest(destIP, 64);
		GlobalWallClock.advanceBy(10);
		var output = Jns3Logger.endCapture();
		System.out.println("Captured output:\n"+output);
		var lines = output.split("\n");
		assertEquals(1, lines.length);
		assertEquals("PING " + destIP + " 28 bytes of data.", lines[0].trim());
//		assertEquals("28 bytes from "+destIP+": icmp_seq=1 ttl=61 time=4 ticks", lines[1].trim());

		System.out.println(Jns3Logger.asString());
		
		var item0 = Jns3Logger.getItem(0);
		assertEquals("PC1-IP", item0.deviceName());
		assertEquals(Jns3Logger.LogLevel.SENT, item0.level());
		assertTrue(item0.message().startsWith(pc1.getMACAddress().toString()));
		var suffix = "Src: " + pc1.getIPAddress() + " Dst: " + destIP;
		assertTrue(item0.message().endsWith(suffix));

		var item2 = Jns3Logger.getItem(2);
		assertEquals("HR1-IP", item2.deviceName());
		assertEquals(Jns3Logger.LogLevel.SENT, item2.level());
		assertTrue(item2.message().startsWith(router1.getMACAddress().toString()));
		suffix = "Src: " + pc1pub + " Dst: " + destIP;
		assertTrue(item2.message().endsWith(suffix));

		var item4 = Jns3Logger.getItem(4);
		assertEquals("INT", item4.deviceName());
		assertEquals(Jns3Logger.LogLevel.WARN, item4.level());
		assertTrue(item4.message().startsWith("Host unreachable"));

		var item9 = Jns3Logger.getItem(9);
		assertEquals("PC1", item9.deviceName());
		assertEquals(Jns3Logger.LogLevel.WARN, item9.level());
		assertTrue(item9.message().startsWith("Received Dest Unreachable: ICMP[3"));

		var warning = pc1.getICMPProtocol().getWarnings();
		assertEquals(1, warning.size());
		System.out.println("Warnings:\n"+warning.get(0));
		IPFrameHandler.logMessages = false;
		EthernetPacketSender.LOG_MESSAGES = false;

	}

	@Test
	public void ping_to_unkown_host_on_remote_router() throws IOException {		
		System.out.println(theInternet);
		System.out.println(router1);
		System.out.println(pc1);
		System.out.println(router2);
		System.out.println(router1.getRoutingProtocol());

		var pc1pub = router1.getPublicIP(pc1.getIPAddress());
		var pc5pub = router2.getPublicIP(pc5.getIPAddress());
		var destIP = new IPAddress(pc5pub.toString()+"23");
		Jns3Logger.clearLog();
		IPFrameHandler.logMessages = true;
		EthernetPacketSender.LOG_MESSAGES = true;
		Jns3Logger.startCapture();
		
		
		pc1.getICMPProtocol().sendPingRequest(destIP, 64);
		GlobalWallClock.advanceBy(10);
		var output = Jns3Logger.endCapture();
		System.out.println("Captured output:\n"+output);
		var lines = output.split("\n");
		assertEquals(1, lines.length);
		assertEquals("PING " + destIP + " 28 bytes of data.", lines[0].trim());
//		assertEquals("28 bytes from "+destIP+": icmp_seq=1 ttl=61 time=4 ticks", lines[1].trim());

		System.out.println(Jns3Logger.asString());
		
		var item0 = Jns3Logger.getItem(0);
		assertEquals("PC1-IP", item0.deviceName());
		assertEquals(Jns3Logger.LogLevel.SENT, item0.level());
		assertTrue(item0.message().startsWith(pc1.getMACAddress().toString()));
		var suffix = "Src: " + pc1.getIPAddress() + " Dst: " + destIP;
		assertTrue(item0.message().endsWith(suffix));

		var item2 = Jns3Logger.getItem(2);
		assertEquals("HR1-IP", item2.deviceName());
		assertEquals(Jns3Logger.LogLevel.SENT, item2.level());
		assertTrue(item2.message().startsWith(router1.getMACAddress().toString()));
		suffix = "Src: " + pc1pub + " Dst: " + destIP;
		assertTrue(item2.message().endsWith(suffix));

		var item9 = Jns3Logger.getItem(13);
		assertEquals("PC1", item9.deviceName());
		assertEquals(Jns3Logger.LogLevel.WARN, item9.level());
		assertTrue(item9.message().startsWith("Received Dest Unreachable: ICMP[3"));

		var warning = pc1.getICMPProtocol().getWarnings();
		assertEquals(1, warning.size());
		System.out.println("Warnings:\n"+warning.get(0));
		IPFrameHandler.logMessages = false;
		EthernetPacketSender.LOG_MESSAGES = false;

	}
	
	@Test
	public void private_chat_across_the_internet_when_remote_not_listerning() throws IOException {
		System.out.println(theInternet);
		System.out.println(router1);
		System.out.println(pc1);
		System.out.println(router2);
		System.out.println(pc5);

		System.out.println(pc2.getArpProtocol());

		ChatApplication.showPrompts = true;
		Jns3Logger.clearLog();
		
		var pc5pub = router2.getPublicIP(pc5.getIPAddress());
		
		var chat1 = new ChatApplication(pc1,pc5pub);
//		var chat2 = new ChatApplication(pc5,pc1pub);
//		assertNotNull(chat2);
		chat1.say("Hello from PC1");
		Jns3Logger.startCapture();
		GlobalWallClock.advanceBy(10);
		var output = Jns3Logger.endCapture();
		System.out.print(output);
//		assertEquals("PC5: " + pc1pub + " says: Hello from PC1", output.trim());
		
		Jns3Logger.println();
		assertEquals(3, Jns3Logger.size());
		var item1 = Jns3Logger.getItem(2);
		assertEquals("PC1", item1.deviceName());
		assertEquals(Jns3Logger.LogLevel.WARN, item1.level());
		assertTrue(item1.message().startsWith("Received Dest Unreachable: ICMP[3"));
	}

	
	@AfterEach
	void tearDown() throws Exception {
		GlobalWallClock.getInstance().clear();
		var errorFree = Jns3Logger.isErrorFree();
		Jns3Logger.clearLog();
		assertTrue(errorFree);
	}

}
