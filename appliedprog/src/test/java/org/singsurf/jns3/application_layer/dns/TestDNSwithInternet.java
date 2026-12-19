package org.singsurf.jns3.application_layer.dns;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.singsurf.jns3.FileLoader;
import org.singsurf.jns3.GlobalWallClock;
import org.singsurf.jns3.Jns3Logger;
import org.singsurf.jns3.application_layer.http.HTTPClient;
import org.singsurf.jns3.application_layer.http.HTTPServer;
import org.singsurf.jns3.application_layer.http.HTTPVisibilityHelper;
import org.singsurf.jns3.hardware.DeviceFactory;
import org.singsurf.jns3.hardware.HomeRouter;
import org.singsurf.jns3.hardware.ISP;
import org.singsurf.jns3.hardware.NameServer;
import org.singsurf.jns3.hardware.PC;
import org.singsurf.jns3.hardware.TheInternet;
import org.singsurf.jns3.network_layer.EthernetPacketSender;
import org.singsurf.jns3.network_layer.IPAddress;
import org.singsurf.jns3.network_layer.IPPrefix;
import org.singsurf.jns3.network_layer.IPProtocol;
import org.singsurf.jns3.physical_layer.BufferedConnection;
import org.singsurf.jns3.physical_layer.SimpleConnection;
import org.singsurf.jns3.transport_layer.PolledSocket;

class TestDNSwithInternet {

	TheInternet theInternet;
	HomeRouter router;
	PC pc1, pc2;
	ISP isp;
	NameServer rootNameServer;
	NameServer orgNameServer;
	NameServer wikiNameServer;
	HTTPClient http1;
	HTTPServer http2;
	HTTPVisibilityHelper helper = new HTTPVisibilityHelper();

	@BeforeEach
	void setUp() throws Exception {
		DeviceFactory deviceFactory = DeviceFactory.getInstance();
		var fileLoader = new FileLoader() {
			@Override
			public InputStream loadFile(String path) {
				if(path.startsWith("/")) {
					path = path.substring(1);
				}
				if(path.startsWith("wiki/")) {
					path = path.substring(5);
				}
				return getClass().getResourceAsStream(path);
			}};
		
		theInternet = deviceFactory.createTheInternet("INT");

		var routerprefix = new IPPrefix("81.23.45.67/24");
		router = deviceFactory.createHomeRouter("HR1",routerprefix);

		pc1 = deviceFactory.createPC("PC1",IPProtocol.ANY_ADDRESS);	
		http1 = new HTTPClient(pc1);

		var wikiIP = new IPAddress("185.15.59.224");
		pc2 = DeviceFactory.getInstance().createPC("PC2", wikiIP);
		http2 = new HTTPServer(pc2,fileLoader);		

		rootNameServer = deviceFactory.createNameServer("RootNS", new IPAddress("198.41.0.4"));
		rootNameServer.getDNSProtocol().setPageLoader(fileLoader);
		rootNameServer.getDNSProtocol().parseZoneFile("/root.zone");

		orgNameServer = deviceFactory.createNameServer("OrgNS", new IPAddress("199.19.57.1"));
		orgNameServer.getDNSProtocol().setPageLoader(fileLoader);
		orgNameServer.getDNSProtocol().parseZoneFile("/org.zone");

		wikiNameServer = deviceFactory.createNameServer("WikiNS", new IPAddress("208.80.154.238"));
		wikiNameServer.getDNSProtocol().setPageLoader(fileLoader);
		wikiNameServer.getDNSProtocol().parseZoneFile("/wikimedia.zone");

		var prefix = new IPPrefix("89.240.192.0/18");
		var ispIP = new IPAddress("89.240.192.231");
		var fixedIP = new IPAddress("89.240.225.42");
		
		assertTrue(prefix.matches(fixedIP));
		isp = deviceFactory.createISP("ISP1",ispIP, prefix);

		var connection1 = new SimpleConnection(pc1.getEndPoint(), router.getEndPoint(1));
		var connection2 = new SimpleConnection(router.getEndPoint(4), isp.getEndPoint(0));
		var connection3 = new BufferedConnection(isp.getEndPoint(1), theInternet.getEndPoint(0));
		var connection4 = new SimpleConnection(rootNameServer.getEndPoint(), theInternet.getEndPoint(1));
		var connection5 = new SimpleConnection(orgNameServer.getEndPoint(), theInternet.getEndPoint(2));
		var connection6 = new SimpleConnection(wikiNameServer.getEndPoint(), theInternet.getEndPoint(3));
		var connection7 = new SimpleConnection(pc2.getEndPoint(), theInternet.getEndPoint(4));
		assertNotNull(connection1);
		assertNotNull(connection2);
		assertNotNull(connection3);
		assertNotNull(connection4);
		assertNotNull(connection5);
		assertNotNull(connection6);
		assertNotNull(connection7);
		
		router.registerDevice(4, isp, new IPPrefix("0.0.0.0/0"));
		router.setUpstreamGateway(isp.getPublicIP());
		isp.registerDevice(0, router);
				
		theInternet.registerDevice(0, isp);
		theInternet.registerPrefix(isp, routerprefix);
		
		isp.registerDevice(1, theInternet);
		isp.getDNSProtocol().setRootNameServer(rootNameServer.getIPAddress());

		theInternet.registerDevice(1, rootNameServer, new IPPrefix("198.41.0.4/32"));
		rootNameServer.registerDevice(theInternet);
		
		theInternet.registerDevice(2, orgNameServer, new IPPrefix("199.19.57.1/32"));
		orgNameServer.registerDevice(theInternet);
		
		theInternet.registerDevice(3, wikiNameServer, new IPPrefix("208.80.154.238/32"));
		wikiNameServer.registerDevice(theInternet);
		
		theInternet.registerDevice(4, pc2, new IPPrefix("185.15.59.224/32"));
		wikiNameServer.registerDevice(theInternet);
		
		
		pc1.getDHCPProtocol().startDiscovery();
		GlobalWallClock.advanceBy(6);

	}
	
	@AfterEach
	void tearDown() throws Exception {
		EthernetPacketSender.LOG_MESSAGES = false;
		GlobalWallClock.getInstance().clear();
		var errorFree = Jns3Logger.isErrorFree();
		Jns3Logger.clearLog();
		assertTrue(errorFree);
	}

	@Test
	public void can_ping_the_internet() throws IOException {
		System.out.println(theInternet);
		System.out.println(isp);
		System.out.println(router);
		System.out.println(pc1);
		System.out.println();

		Jns3Logger.println();
		Jns3Logger.clearLog();
		Jns3Logger.startCapture();
		pc1.getICMPProtocol().sendPingRequest(theInternet.getIPAddress(), 64);
		GlobalWallClock.advanceBy(20);
		var output = Jns3Logger.endCapture();
		Jns3Logger.println();
		System.out.println("Captured output:\n"+output);
		var lines = output.split("\n");
		assertEquals(2, lines.length);
		assertEquals("PING " + theInternet.getIPAddress() + " 28 bytes of data.", lines[0].trim());
		assertEquals("28 bytes from "+theInternet.getIPAddress()+": icmp_seq=1 ttl=62 time=2 ticks", lines[1].trim());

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
	public void can_ping_the_root_ns() throws IOException {
//		EthernetPacketSender.LOG_MESSAGES = true;
		Jns3Logger.println();
		System.out.println(rootNameServer);
		System.out.println(theInternet);
		System.out.println(isp);
		System.out.println(router);
		System.out.println(pc1);

		Jns3Logger.clearLog();
		Jns3Logger.startCapture();
		pc1.getICMPProtocol().sendPingRequest(rootNameServer.getIPAddress(), 64);
		GlobalWallClock.advanceBy(20);
		var output = Jns3Logger.endCapture();
		Jns3Logger.println();
		System.out.println("Captured output:\n"+output);
		var lines = output.split("\n");
		assertEquals(2, lines.length);
		assertEquals("PING " + rootNameServer.getIPAddress() + " 28 bytes of data.", lines[0].trim());
		assertEquals("28 bytes from "+rootNameServer.getIPAddress()+": icmp_seq=1 ttl=61 time=2 ticks", lines[1].trim());

		assertEquals(2, Jns3Logger.size());
		var item0 = Jns3Logger.getItem(0);
		var item1 = Jns3Logger.getItem(1);
		assertEquals("RootNS", item0.deviceName());
		assertEquals(Jns3Logger.LogLevel.RECEIVED, item0.level());
		assertTrue(item0.message().startsWith("Received ping request from 81."));
		assertEquals("PC1", item1.deviceName());
		assertEquals(Jns3Logger.LogLevel.RECEIVED, item1.level());
		assertTrue(item1.message().startsWith("Received ping reply from "+rootNameServer.getIPAddress()));
		assertTrue(Jns3Logger.isErrorFree());
	}
	
	@Test
	void query_nameserver_for_known_host() {
//		EthernetPacketSender.LOG_MESSAGES = true;
		Jns3Logger.println();
		Jns3Logger.clearLog();
		System.out.println("Sending an A query for en.wikipedia.org");
		String domainStr = "en.wikipedia.org";
		var dnsProtocol = pc1.getDNSProtocol();
		dnsProtocol.lookupIpByName(domainStr);
		
		Jns3Logger.println();
		Jns3Logger.clearLog();
		for(int i=0; i< 9; ++i) {
			System.out.println("Tick " + i);
			GlobalWallClock.advanceBy(1);
			Jns3Logger.println();
			Jns3Logger.clearLog();
		}
		var ip = dnsProtocol.getCacheAddressByName("dyna.wikimedia.org");
		assertEquals("185.15.59.224", ip.toString());
		var ip2 = dnsProtocol.getCacheAddressByName("en.wikipedia.org");
		assertEquals("185.15.59.224", ip2.toString());
		assertTrue(Jns3Logger.isErrorFree());
		
		// Now ensure all sockets have been closed
		assertEquals(1, pc1.getUDPProtocol().getBindings().size());
		assertEquals(0, pc1.getDNSProtocol().sockets.size());
		assertEquals(2, router.getUDPProtocol().getBindings().size());
		assertEquals(0, router.getDNSProtocol().sockets.size());
		assertEquals(2, isp.getUDPProtocol().getBindings().size());
		assertEquals(0, isp.getDNSProtocol().sockets.size());
		assertEquals(0, theInternet.getUDPProtocol().getBindings().size());
		assertEquals(1, rootNameServer.getUDPProtocol().getBindings().size());
		assertEquals(0, rootNameServer.getDNSProtocol().sockets.size());
		assertEquals(1, orgNameServer.getUDPProtocol().getBindings().size());
		assertEquals(0, orgNameServer.getDNSProtocol().sockets.size());
		assertEquals(1, wikiNameServer.getUDPProtocol().getBindings().size());
		assertEquals(0, wikiNameServer.getDNSProtocol().sockets.size());
			
		System.out.println("PC responses:");
		for(var msg: pc1.getDNSProtocol().responses) {
			System.out.println(msg.summary());
		}
		System.out.println("HR questions:");
		for(var msg: router.getDNSProtocol().questions) {
			System.out.println(msg.summary());
		}
		System.out.println("HR responses:");
		for(var msg: router.getDNSProtocol().responses) {
			System.out.println(msg.summary());
		}
		System.out.println("ISP questions:");
		for(var msg: isp.getDNSProtocol().questions) {
			System.out.println(msg.summary());
		}
		System.out.println("ISP responses:");
		for(var msg: isp.getDNSProtocol().responses) {
			System.out.println(msg.summary());
		}
		System.out.println("Root NS questions:");
		for(var msg: rootNameServer.getDNSProtocol().questions) {
			System.out.println(msg.summary());
		}
		System.out.println("Org NS questions:");
		for(var msg: orgNameServer.getDNSProtocol().questions) {
			System.out.println(msg.summary());
		}
		System.out.println("Wiki NS questions:");
		for(var msg: wikiNameServer.getDNSProtocol().questions) {
			System.out.println(msg.summary());
		}

	}

	@Test
	void query_nameserver_for_unknown_host() {
//		EthernetPacketSender.LOG_MESSAGES = true;
		Jns3Logger.println();
		Jns3Logger.clearLog();
		var dnsProtocol = pc1.getDNSProtocol();

		String domainStr = "dyna.wikipedia.org";
		System.out.println("Sending an A query for " + domainStr);
		dnsProtocol.lookupIpByName(domainStr);
		
		Jns3Logger.println();
		assertTrue(Jns3Logger.isErrorFree());
		
		for(int i=0; i< 9; ++i) {
			Jns3Logger.clearLog();
			System.out.println("Tick " + i);
			GlobalWallClock.advanceBy(1);
			Jns3Logger.println();
			assertTrue(Jns3Logger.isErrorFree());
		}

		var ip = dnsProtocol.getCacheAddressByName("dyna.wikimedia.org");
		assertNull(ip);
		var item = Jns3Logger.getItem(Jns3Logger.size()-1);
		assertEquals(Jns3Logger.LogLevel.WARN, item.level());
		assertTrue(item.message().startsWith("No such entry: "));

		System.out.println("PC responses:");
		for(var msg: pc1.getDNSProtocol().responses) {
			System.out.println(msg.summary());
		}
		
		assertEquals(1, dnsProtocol.responses.size());
		var response = dnsProtocol.responses.get(0);
		assertEquals((byte) 0x03, response.getResponseCode());
		
		var responses = dnsProtocol.getResponsesFor(DomainName.fromString(pc1, domainStr));
		assertEquals(1, responses.size());
	}

	@Test
	void query_nameserver_for_partially_known_host() {
		query_nameserver_for_known_host();
		assertTrue(Jns3Logger.isErrorFree());
		Jns3Logger.clearLog();
		System.out.println();

		var dnsProtocol = pc1.getDNSProtocol();

		String domainStr = "meta.wikimedia.beta.wmcloud.org";
		System.out.println("Sending an A query for " + domainStr);
		dnsProtocol.lookupIpByName(domainStr);

		// meta.wikimedia.beta.wmcloud.org. 3600 IN A 185.15.56.36

		Jns3Logger.println();
		assertTrue(Jns3Logger.isErrorFree());
		
		for(int i=0; i< 7; ++i) {
			Jns3Logger.clearLog();
			System.out.println("Tick " + i);
			GlobalWallClock.advanceBy(1);
			Jns3Logger.println();
			assertTrue(Jns3Logger.isErrorFree());
		}

		var ip = dnsProtocol.getCacheAddressByName(domainStr);
		assertEquals("185.15.56.36", ip.toString());

		domainStr = "de.wikipedia.org";
		System.out.println("Sending an A query for " + domainStr);
		dnsProtocol.lookupIpByName(domainStr);

		// meta.wikimedia.beta.wmcloud.org. 3600 IN A 185.15.56.36

		Jns3Logger.println();
		assertTrue(Jns3Logger.isErrorFree());
		
		for(int i=0; i< 5; ++i) {
			Jns3Logger.clearLog();
			System.out.println("Tick " + i);
			GlobalWallClock.advanceBy(1);
			Jns3Logger.println();
			assertTrue(Jns3Logger.isErrorFree());
		}

		ip = dnsProtocol.getCacheAddressByName(domainStr);
		assertEquals("185.15.59.224", ip.toString());

		System.out.println("PC responses:");
		for(var msg: pc1.getDNSProtocol().responses) {
			System.out.println(msg.summary());
		}
		System.out.println("HR questions:");
		for(var msg: router.getDNSProtocol().questions) {
			System.out.println(msg.summary());
		}
		System.out.println("HR responses:");
		for(var msg: router.getDNSProtocol().responses) {
			System.out.println(msg.summary());
		}
		System.out.println("ISP questions:");
		for(var msg: isp.getDNSProtocol().questions) {
			System.out.println(msg.summary());
		}
		System.out.println("ISP responses:");
		for(var msg: isp.getDNSProtocol().responses) {
			System.out.println(msg.summary());
		}
		System.out.println("Root NS questions:");
		for(var msg: rootNameServer.getDNSProtocol().questions) {
			System.out.println(msg.summary());
		}
		System.out.println("Org NS questions:");
		for(var msg: orgNameServer.getDNSProtocol().questions) {
			System.out.println(msg.summary());
		}
		System.out.println("Wiki NS questions:");
		for(var msg: wikiNameServer.getDNSProtocol().questions) {
			System.out.println(msg.summary());
		}
		assertEquals(1, rootNameServer.getDNSProtocol().questions.size());
		assertEquals(2, orgNameServer.getDNSProtocol().questions.size());
		assertEquals(6, wikiNameServer.getDNSProtocol().questions.size());

	}
	
	
	@Test
	void request_page_from_wikipedia() {
//		EthernetPacketSender.LOG_MESSAGES = true;
		Jns3Logger.println();
		Jns3Logger.clearLog();
		var dnsProtocol = pc1.getDNSProtocol();

		System.out.println("Sending an http request");
		http1.requestPage("http://en.wikipedia.org/wiki/Domain_Name_System");
		var domain = DomainName.fromString(pc1,"en.wikipedia.org");
		assertEquals(domain, helper.getRequestDomain(http1));
		assertEquals("wiki/Domain_Name_System", helper.getRequestPage(http1));
		Jns3Logger.println();
		for(int i=0; i< 9; ++i) {
			Jns3Logger.clearLog();
			System.out.println("Tick " + i);
			GlobalWallClock.advanceBy(1);
			Jns3Logger.println();
		}

		var ip2 = dnsProtocol.getCacheAddressByName("en.wikipedia.org");
		assertEquals("185.15.59.224", ip2.toString());
		assertTrue(Jns3Logger.isErrorFree());

		for(int i=9; i< 17; ++i) {
			Jns3Logger.clearLog();
			System.out.println("Tick " + i);
			GlobalWallClock.advanceBy(1);
			Jns3Logger.println();
		}
		
		var pages = http1.getReceivedPages();
		assertEquals(1, pages.size());
		var page = pages.get(0);
		assertEquals(776, page.length());
		var lines2 = page.split("\r\n");
		assertEquals("<html>", lines2[0]);
		assertEquals("<head>", lines2[1]);
		assertEquals("	<title>Domain Name System</title>", lines2[2]);
		assertEquals("</html>", lines2[lines2.length-1]);
		PolledSocket.LOG_MESSAGES = false;
	}

}
