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
	void can_send_an_A_query() {
		Jns3Logger.println();
		Jns3Logger.clearLog();
		System.out.println("Sending an A query for en.wikipedia.org");
		String domainStr = "en.wikipedia.org";
		dnsProtocol.loopup(domainStr);
		
		Jns3Logger.println();
		assertEquals(2, Jns3Logger.size());
		var item0 = Jns3Logger.getItem(0);
		var item1 = Jns3Logger.getItem(1);
		assertEquals(Jns3Logger.LogLevel.SENT, item0.level());
		assertEquals(Jns3Logger.LogLevel.RECEIVED, item1.level());
		assertEquals(item0.message(),item1.message());
		
	}

}
