package org.singsurf.jns3.application_layer.dns;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.singsurf.jns3.Jns3Logger;
import org.singsurf.jns3.hardware.DeviceFactory;
import org.singsurf.jns3.hardware.GlobalWallClock;
import org.singsurf.jns3.hardware.HomeRouter;
import org.singsurf.jns3.hardware.PC;
import org.singsurf.jns3.physical_layer.SimpleConnection;

class TestDNSProtocol {
	PC pc = DeviceFactory.getInstance().createPC("PC1");
	HomeRouter router = DeviceFactory.getInstance().createHomeRouter("Router1");
	DNSProtocol dnsProtocol;

	@BeforeEach
	void setUp() throws Exception {
		dnsProtocol = pc.getDNSProtocol();
		assertNotNull(dnsProtocol);
		var connection = new SimpleConnection(pc.getEndPoint(), router.getEndPoint(1));
		assertNotNull(connection);
		pc.getDHCPProtocol().startDiscovery();
		GlobalWallClock.advanceBy(6);
	}

	@Test
	void can_send_a_query_for_host_known_by_router() {
		Jns3Logger.println();
		Jns3Logger.clearLog();
		System.out.println("Sending an A query for en.wikipedia.org");
		String domainStr = "en.wikipedia.org";
		router.getDNSProtocol().addEntry(domainStr, "185.15.59.240");
		dnsProtocol.loopup(domainStr);
		
		Jns3Logger.println();
//		assertEquals(5, Jns3Logger.size());
		var item0 = Jns3Logger.getItem(0);
		var item1 = Jns3Logger.getItem(1);
		assertEquals(Jns3Logger.LogLevel.SENT, item0.level());
		assertEquals(Jns3Logger.LogLevel.RECEIVED, item1.level());
		assertEquals(item0.message(),item1.message());
				
		assertEquals(1, router.getDNSProtocol().responses.size());
		Jns3Logger.clearLog();
		GlobalWallClock.advanceBy(1);
		Jns3Logger.println();
		item0 = Jns3Logger.getItem(0);
		item1 = Jns3Logger.getItem(1);
		assertEquals(Jns3Logger.LogLevel.RECEIVED, item0.level());
		assertEquals("Received A record for en.wikipedia.org: 185.15.59.240", item1.message());
		
		assertEquals(1, dnsProtocol.dnsCache.size());
		var ip = dnsProtocol.getAddressByName(domainStr);
		assertNotNull(ip);
		assertEquals("185.15.59.240", ip.toString());

}

}
