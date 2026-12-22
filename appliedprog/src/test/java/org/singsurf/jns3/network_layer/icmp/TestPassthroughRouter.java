package org.singsurf.jns3.network_layer.icmp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.singsurf.jns3.GlobalWallClock;
import org.singsurf.jns3.Jns3Logger;
import org.singsurf.jns3.Jns3Logger.LogLevel;
import org.singsurf.jns3.hardware.DeviceFactory;
import org.singsurf.jns3.hardware.PC;
import org.singsurf.jns3.hardware.PassthroughRouter;
import org.singsurf.jns3.network_layer.IPPacket;
import org.singsurf.jns3.physical_layer.BufferedConnection;
import org.singsurf.jns3.physical_layer.SimpleConnection;
import org.singsurf.jns3.transport_layer.tcp.TCPProtocol;

class TestPassthroughRouter {
	DeviceFactory deviceFactory = DeviceFactory.getInstance();
	private PassthroughRouter router;
	private PC pc1;
	private PC pc2;
	private PingController pingcont;
	
	@BeforeEach
	void setUp() throws Exception {
		pc1 = deviceFactory.createPC("PC1");
		pc2 = deviceFactory.createPC("PC2");
		
		ICMPPacketReceiver icmpHandler1 = null;
		for(var h : pc1.getIPProtocol().getDelegator().getHandlers()) {
			if(h instanceof ICMPPacketReceiver h2) {
				icmpHandler1 = h2;
				break;
			}
		}
		for(var h : icmpHandler1.getHandlers()) {
			if(h instanceof PingController h2) {
				pingcont = h2;
				break;
			}
		}

		var routerIP = deviceFactory.createLocalIPAddress();
		router = new PassthroughRouter("Router1", routerIP);
		
		deviceFactory.setLogLevel(ICMPProtocol.class, LogLevel.INFO);
	}

	@Test
	public void can_negotiate_arp_through_router() {
		
		var connection1 = new SimpleConnection(pc1.getEndPoint(), router.getEndPoint(0));
		var connection2 = new SimpleConnection(pc2.getEndPoint(), router.getEndPoint(1));
		assertNotNull(connection1);
		assertNotNull(connection2);
		
		// Act
		pc1.getArpProtocol().sendGARPRequest();
		Jns3Logger.println();
		Jns3Logger.clearLog();
		assertEquals(pc1.getMACAddress(), pc2.getArpProtocol().lookup(pc1.getIPAddress()));
		assertEquals(pc2.getMACAddress(), pc1.getArpProtocol().lookup(pc2.getIPAddress()));
		assertTrue(Jns3Logger.isErrorFree());
	}

	@Test
	public void can_ping_across_a_simple_network() throws IOException {		
		var connection1 = new SimpleConnection(pc1.getEndPoint(), router.getEndPoint(0));
		var connection2 = new SimpleConnection(pc2.getEndPoint(), router.getEndPoint(1));
		assertNotNull(connection1);
		assertNotNull(connection2);
		
		pc1.getArpProtocol().sendGARPRequest();
		// Act
		Jns3Logger.clearLog();
		Jns3Logger.startCapture();
		pingcont.sendPingRequest(pc2.getIPAddress(), 64);
		var output = Jns3Logger.endCapture();
		Jns3Logger.println();
		System.out.println("Captured output:\n"+output);
		var lines = output.split("\n");
		assertEquals("PING " + pc2.getIPAddress() + " 28 bytes of data.", lines[0].trim());
		assertEquals("28 bytes from "+pc2.getIPAddress()+": icmp_seq=1 ttl=64 time=0 ticks", lines[1].trim());
		System.out.println(output);
		assertEquals(2, Jns3Logger.size());
		var item0 = Jns3Logger.getItem(0);
		var item1 = Jns3Logger.getItem(1);
		assertEquals("PC2-ICMP", item0.deviceName());
		assertEquals(Jns3Logger.LogLevel.RECEIVED, item0.level());
		assertTrue(item0.message().startsWith("Received ping request from "+pc1.getIPAddress()));
		assertEquals("PC1-ICMP", item1.deviceName());
		assertEquals(Jns3Logger.LogLevel.RECEIVED, item1.level());
		assertTrue(item1.message().startsWith("Received ping reply from "+pc2.getIPAddress()));
		assertTrue(Jns3Logger.isErrorFree());
	}

	@Test
	public void can_ping_the_router() throws IOException {		
		var connection1 = new SimpleConnection(pc1.getEndPoint(), router.getEndPoint(0));
		var connection2 = new SimpleConnection(pc2.getEndPoint(), router.getEndPoint(1));
		assertNotNull(connection1);
		assertNotNull(connection2);
		
		pc1.getArpProtocol().sendGARPRequest();
		Jns3Logger.println();
		// Act
		Jns3Logger.clearLog();
		Jns3Logger.startCapture();
		pingcont.sendPingRequest(router.getIPAddress(), 64);
		var output = Jns3Logger.endCapture();
		var lines = output.split("\n");
		assertEquals("PING " + router.getIPAddress() + " 28 bytes of data.", lines[0].trim());
//		assertEquals("28 bytes from "+router.getIPAddress()+": icmp_seq=1 ttl=64 time=0 ticks", lines[1].trim());
		System.out.println(output);
		Jns3Logger.println();
		assertEquals(2, Jns3Logger.size());
		var item0 = Jns3Logger.getItem(0);
		var item1 = Jns3Logger.getItem(1);
		assertEquals("Router1-ICMP", item0.deviceName());
		assertEquals(Jns3Logger.LogLevel.RECEIVED, item0.level());
		assertTrue(item0.message().startsWith("Received ping request from "+pc1.getIPAddress()));
		assertEquals("PC1-ICMP", item1.deviceName());
		assertEquals(Jns3Logger.LogLevel.RECEIVED, item1.level());
		assertTrue(item1.message().startsWith("Received ping reply from "+router.getIPAddress()));
		assertTrue(Jns3Logger.isErrorFree());
	}

	@Test
	public void can_ping_across_a_buffered_network() throws IOException {
		var connection1 = new BufferedConnection(pc1.getEndPoint(), router.getEndPoint(0));
		var connection2 = new BufferedConnection(pc2.getEndPoint(), router.getEndPoint(1));
		assertNotNull(connection1);
		assertNotNull(connection2);
		
		pc1.getArpProtocol().sendGARPRequest();
		GlobalWallClock.advanceBy(4);
		// Act
		Jns3Logger.clearLog();		
		Jns3Logger.startCapture();
		pingcont.sendPingRequest(pc2.getIPAddress(), 64);
		var output = Jns3Logger.endCapture();
		assertEquals("PING " + pc2.getIPAddress() + " 28 bytes of data.", output.trim());
		System.out.print(output);
		assertEquals(0, Jns3Logger.size());
		// tick
		GlobalWallClock.advanceBy(1);
		assertEquals(0, Jns3Logger.size());
		// tick
		GlobalWallClock.advanceBy(1);
		assertEquals(1, Jns3Logger.size());
		var item0 = Jns3Logger.getItem(0);
		assertEquals("PC2-ICMP", item0.deviceName());
		assertEquals(Jns3Logger.LogLevel.RECEIVED, item0.level());
		assertTrue(item0.message().startsWith("Received ping request from "+pc1.getIPAddress()));
		// tick
		GlobalWallClock.advanceBy(1);
		assertEquals(1, Jns3Logger.size());
		// tick
		Jns3Logger.startCapture();
		GlobalWallClock.advanceBy(1);
		output = Jns3Logger.endCapture();
		assertEquals("28 bytes from "+pc2.getIPAddress()+": icmp_seq=1 ttl=64 time=4 ticks", output.trim());
		System.out.print(output);
		assertEquals(2, Jns3Logger.size());
		var item1 = Jns3Logger.getItem(1);
		assertEquals("PC1-ICMP", item1.deviceName());
		assertEquals(Jns3Logger.LogLevel.RECEIVED, item1.level());
		assertTrue(item1.message().startsWith("Received ping reply from "+pc2.getIPAddress()));
		assertTrue(item1.message().endsWith("RTT: 4 ticks"));
		assertTrue(Jns3Logger.isErrorFree());
	}

	
	@Test
	public void normal_traffic_passes_through() {
		var connection1 = new BufferedConnection(pc1.getEndPoint(), router.getEndPoint(0));
		var connection2 = new BufferedConnection(pc2.getEndPoint(), router.getEndPoint(1));
		assertNotNull(connection1);
		assertNotNull(connection2);
		pc2.getIPProtocol().addDefaultHandler();
		
		pc1.getArpProtocol().sendGARPRequest();
		GlobalWallClock.advanceBy(4);
		// Act
		Jns3Logger.clearLog();
		IPPacket packet1 = new IPPacket(1234, 64,
		pc1.getIPAddress(), pc2.getIPAddress(), new byte[] {1,2,3,4,5,6,7,8,9,10});
		
		var packet = packet1;
		pc1.getIPProtocol().getPacketSender().send(packet);

		assertEquals(0, Jns3Logger.size());
		// tick
		GlobalWallClock.advanceBy(1);
		assertEquals(0, Jns3Logger.size());
		// tick
		GlobalWallClock.advanceBy(1);
		assertEquals(1, Jns3Logger.size());
		var item0 = Jns3Logger.getItem(0);
		assertEquals("PC2", item0.deviceName());
		assertEquals(Jns3Logger.LogLevel.RECEIVED, item0.level());
		assertTrue(item0.message().startsWith("Received packet"));
	}

	@Test
	public void normal_with_ttl_1_is_dropped() {
		var connection1 = new BufferedConnection(pc1.getEndPoint(), router.getEndPoint(0));
		var connection2 = new BufferedConnection(pc2.getEndPoint(), router.getEndPoint(1));
		assertNotNull(connection1);
		assertNotNull(connection2);
		
		pc1.getArpProtocol().sendGARPRequest();
		GlobalWallClock.advanceBy(4);
		// Act
		Jns3Logger.clearLog();
		IPPacket packet1 = new IPPacket((int) TCPProtocol.TCP_PROTOCOL, 64,
		pc1.getIPAddress(), pc2.getIPAddress(), new byte[] {1,2,3,4,5,6,7,8,9,10});
		
		var packet = packet1;
		packet.setTimeToLive(1);
		assertTrue(packet.isValid());
		pc1.getIPProtocol().getPacketSender().send(packet);

		assertEquals(0, Jns3Logger.size());
		// tick
		GlobalWallClock.advanceBy(1);
		Jns3Logger.println();
		assertEquals(1, Jns3Logger.size());
		var item0 = Jns3Logger.getItem(0);
		assertEquals("Router1", item0.deviceName());
		assertEquals(Jns3Logger.LogLevel.INFO, item0.level());
		assertTrue(item0.message().startsWith("Dropped packet"));
		// tick
		GlobalWallClock.advanceBy(1);
		assertEquals(1, Jns3Logger.size());
	}

	@Test
	public void ping_with_ttl_1_is_replies_with_error() throws IOException {
		var connection1 = new BufferedConnection(pc1.getEndPoint(), router.getEndPoint(0));
		var connection2 = new BufferedConnection(pc2.getEndPoint(), router.getEndPoint(1));
		assertNotNull(connection1);
		assertNotNull(connection2);
		
		pc1.getArpProtocol().sendGARPRequest();
		GlobalWallClock.advanceBy(4);
		// Act
		Jns3Logger.clearLog();		
		Jns3Logger.startCapture();
		pingcont.sendPingRequest(pc2.getIPAddress(), 1);
		var output = Jns3Logger.endCapture();
		assertEquals("PING " + pc2.getIPAddress() + " 28 bytes of data.", output.trim());
		System.out.print(output);
		Jns3Logger.startCapture();
		assertEquals(0, Jns3Logger.size());
		// tick
		GlobalWallClock.advanceBy(1);
		assertEquals(1, Jns3Logger.size());
		var item0 = Jns3Logger.getItem(0);
		assertEquals("Router1", item0.deviceName());
		assertEquals(Jns3Logger.LogLevel.INFO, item0.level());
		assertTrue(item0.message().startsWith("Expired ping"));
		// tick
		GlobalWallClock.advanceBy(1);
		output = Jns3Logger.endCapture();
		assertEquals(2, Jns3Logger.size());
		var item1 = Jns3Logger.getItem(1);
		assertEquals("PC1-ICMP", item1.deviceName());
		assertEquals(Jns3Logger.LogLevel.WARN, item1.level());
		assertTrue(item1.message().startsWith("Received error from "+router.getIPAddress()));
		assertEquals("", output.trim());
		
	}

	@Test
	public void traceroute_through_a_buffered_network() throws IOException {
		var connection1 = new BufferedConnection(pc1.getEndPoint(), router.getEndPoint(0));
		var connection2 = new BufferedConnection(pc2.getEndPoint(), router.getEndPoint(1));
		assertNotNull(connection1);
		assertNotNull(connection2);
		
		pc1.getArpProtocol().sendGARPRequest();
		GlobalWallClock.advanceBy(4);
		// Act
		Jns3Logger.clearLog();		
		Jns3Logger.startCapture();
		pc1.traceroute(pc2.getIPAddress());
		String output = Jns3Logger.endCapture();
		assertEquals("traceroute to "+pc2.getIPAddress()+", 64 hops max", output.trim());
		System.out.print(output);
		//		assertEquals(0, Jns3Logger.size());
		// tick
		GlobalWallClock.advanceBy(1);
		assertEquals(1, Jns3Logger.size());
		var item0 = Jns3Logger.getItem(0);
		assertEquals("Router1", item0.deviceName());
		assertEquals(Jns3Logger.LogLevel.INFO, item0.level());
		assertTrue(item0.message().startsWith("Expired ping"));
		// tick
		Jns3Logger.clearLog();
		Jns3Logger.startCapture();
		GlobalWallClock.advanceBy(1);
		output = Jns3Logger.endCapture();
		Jns3Logger.println();
		assertEquals(0, Jns3Logger.size());
		assertEquals("1\t"+ router.getIPAddress()+ "\t2 ticks", output.trim());
		System.out.print(output);
		
		// tick
		Jns3Logger.clearLog();
		GlobalWallClock.advanceBy(1);
		assertEquals(0, Jns3Logger.size());
		// tick
		Jns3Logger.clearLog();
		GlobalWallClock.advanceBy(1);
		assertEquals(1, Jns3Logger.size());
		item0 = Jns3Logger.getItem(0);
		assertEquals("PC2-ICMP", item0.deviceName());
		assertEquals(Jns3Logger.LogLevel.RECEIVED, item0.level());
		assertTrue(item0.message().startsWith("Received ping request from "+pc1.getIPAddress()));
		// tick
		Jns3Logger.clearLog();
		GlobalWallClock.advanceBy(1);
		assertEquals(0, Jns3Logger.size());
		// tick
		Jns3Logger.clearLog();
		Jns3Logger.startCapture();
		GlobalWallClock.advanceBy(1);
		output = Jns3Logger.endCapture();
		assertEquals("2\t"+ pc2.getIPAddress()+ "\t4 ticks", output.trim());
		System.out.print(output);

		assertEquals(1, Jns3Logger.size());
		item0 = Jns3Logger.getItem(0);
		assertEquals("PC1-ICMP", item0.deviceName());
		assertEquals(Jns3Logger.LogLevel.INFO, item0.level());
		assertTrue(item0.message().startsWith("Traceroute completed"));

	}

}
