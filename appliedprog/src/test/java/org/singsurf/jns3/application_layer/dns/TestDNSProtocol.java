package org.singsurf.jns3.application_layer.dns;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.singsurf.jns3.GlobalWallClock;
import org.singsurf.jns3.Jns3Logger;
import org.singsurf.jns3.Jns3Logger.LogLevel;
import org.singsurf.jns3.hardware.DeviceFactory;
import org.singsurf.jns3.hardware.HomeRouter;
import org.singsurf.jns3.hardware.ISP;
import org.singsurf.jns3.hardware.PC;
import org.singsurf.jns3.network_layer.IPAddress;
import org.singsurf.jns3.network_layer.IPPrefix;
import org.singsurf.jns3.physical_layer.SimpleConnection;

class TestDNSProtocol {
	PC pc;
	HomeRouter router;
	ISP isp;
	DNSProtocol dnsProtocol;
	private DeviceFactory deviceFactory;

	@BeforeEach
	void setUp() throws Exception {
		deviceFactory = DeviceFactory.getInstance();
		pc = deviceFactory.createPC("PC1");
		router = deviceFactory.createHomeRouter("Router1");
		dnsProtocol = pc.getDNSProtocol();
		assertNotNull(dnsProtocol);
		var prefix = new IPPrefix("89.240.192.0/18");
		var ispIP = new IPAddress("89.240.192.231");
		var fixedIP = new IPAddress("89.240.225.42");
		
		assertTrue(prefix.matches(fixedIP));
		isp = deviceFactory.createISP("ISP1",ispIP, prefix);
		
		var connection = new SimpleConnection(pc.getEndPoint(), router.getEndPoint(1));
		var connectio2 = new SimpleConnection(router.getEndPoint(4), isp.getEndPoint(0));
		assertNotNull(connection);
		assertNotNull(connectio2);
		
		router.registerDevice(4, isp);
		router.setUpstreamGateway(isp.getPublicIP());
		isp.registerDevice(0, router);
		
		pc.getDHCPProtocol().startDiscovery();
		GlobalWallClock.advanceBy(6);
	}

	@Test
	void can_query_router_for_known_host() {
		deviceFactory.setLogLevel(DNSProtocol.class, LogLevel.RECEIVED);

		Jns3Logger.println();
		Jns3Logger.clearLog();
		System.out.println("Sending an A query for en.wikipedia.org");
		String domainStr = "en.wikipedia.org";
		router.getDNSProtocol().addEntry(domainStr, "185.15.59.240");
		dnsProtocol.lookupIpByName(domainStr);
		
		Jns3Logger.println();
//		assertEquals(5, Jns3Logger.size());
		var item0 = Jns3Logger.getItem(0);
		var item1 = Jns3Logger.getItem(1);
		assertEquals(Jns3Logger.LogLevel.SENT, item0.level());
		assertEquals(Jns3Logger.LogLevel.RECEIVED, item1.level());
		assertEquals(item0.message(),item1.message());
				
		assertEquals(0, router.getDNSProtocol().responses.size());
		Jns3Logger.clearLog();
		GlobalWallClock.advanceBy(1);
		Jns3Logger.println();
		item0 = Jns3Logger.getItem(0);
		item1 = Jns3Logger.getItem(4);
		assertEquals(Jns3Logger.LogLevel.RECEIVED, item0.level());
		assertEquals("Adding A record for en.wikipedia.org: 185.15.59.240", item1.message());
		
		assertEquals(1, dnsProtocol.dnsCache.size());
		var ip = dnsProtocol.getCacheAddressByName(domainStr);
		assertNotNull(ip);
		assertEquals("185.15.59.240", ip.toString());

}

	@Test
	void can_query_ISP_for_known_host() {
		Jns3Logger.println();
		Jns3Logger.clearLog();
		deviceFactory.setLogLevel(DNSProtocol.class, LogLevel.RECEIVED);
		
		System.out.println(isp);
		System.out.println(router);
		System.out.println(pc);

		System.out.println("Sending an A query for en.wikipedia.org");
		String domainStr = "en.wikipedia.org";
		isp.getDNSProtocol().addEntry(domainStr, "185.15.59.240");
		dnsProtocol.lookupIpByName(domainStr);
		
		Jns3Logger.println();
//		assertEquals(5, Jns3Logger.size());
		var item0 = Jns3Logger.getItem(0);
		var item1 = Jns3Logger.getItem(1);
		assertEquals(Jns3Logger.LogLevel.SENT, item0.level());
		assertEquals(Jns3Logger.LogLevel.RECEIVED, item1.level());
		assertEquals(item0.message(),item1.message());
				
//		assertEquals(1, router.getDNSProtocol().responses.size());
		Jns3Logger.clearLog();
		GlobalWallClock.advanceBy(1);
		Jns3Logger.println();
		item0 = Jns3Logger.getItem(0);
		item1 = Jns3Logger.getItem(4);
		assertEquals(Jns3Logger.LogLevel.RECEIVED, item0.level());
		assertEquals("Adding A record for en.wikipedia.org: 185.15.59.240", item1.message());
		
		assertEquals(1, dnsProtocol.dnsCache.size());
		var ip = dnsProtocol.getCacheAddressByName(domainStr);
		assertNotNull(ip);
		assertEquals("185.15.59.240", ip.toString());

}

}
