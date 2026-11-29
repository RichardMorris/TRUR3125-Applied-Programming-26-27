package org.singsurf.jns3.transport_layer.tcp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.singsurf.jns3.Jns3Logger;
import org.singsurf.jns3.application_layer.http.HTTPClient;
import org.singsurf.jns3.application_layer.http.HTTPServer;
import org.singsurf.jns3.application_layer.http.HTTPVisibilityHelper;
import org.singsurf.jns3.hardware.DeviceFactory;
import org.singsurf.jns3.hardware.GlobalWallClock;
import org.singsurf.jns3.hardware.PC;
import org.singsurf.jns3.physical_layer.BufferedConnection;

class TestHandshakeWithSimpleNetwork {
	PC pc1;
	PC pc2;
	HTTPClient http1;
	TCPProtocol tcp1;
	TCPProtocol tcp2;
	HTTPServer http2;
	short windowSize = 1024;
	HTTPVisibilityHelper helper = new HTTPVisibilityHelper();

	@BeforeEach
	void setUp() throws Exception {
		pc1 = DeviceFactory.getInstance().createPC("PC1");
		pc2 = DeviceFactory.getInstance().createPC("PC2");
		
		tcp1 = pc1.getTCPProtocol();
		tcp1.setWindowSize(windowSize);
		pc1.getIPProtocol().register(tcp1);
		http1 = new HTTPClient(pc1);
		tcp1.register(http1);
		
		tcp2 = pc2.getTCPProtocol();
		tcp2.setWindowSize(windowSize);
		pc2.getIPProtocol().register(tcp2);
		var pl =helper.getPageLoader();
		http2 = new HTTPServer(pc2,pl);
		tcp2.register(http2);
		
		var connection = new BufferedConnection(pc1.getEndPoint(), pc2.getEndPoint());
		assertNotNull(connection);
		
		pc1.getArpProtocol().sendGARPRequest();
		GlobalWallClock.advanceBy(2);
	}

	@Test
	void test_handshake_stage1() {
		http1.requestPage(pc2.getIPAddress(), "/index.html");
		assertEquals(1, tcp1.getChannels().size());
		
		var ent = tcp1.getChannels().entrySet().iterator().next();
		assertEquals(pc2.getIPAddress(), ent.getKey().ip());
		assertEquals(80, ent.getKey().port());
		var cv = ent.getValue();
		
		System.out.println("SYN "+cv.getInitialSeqNum());
		assertEquals(0, cv.getRemoteInitialSeqNum());
//		var text = new String(cv.getMessage().getContents());
//		assertTrue(text.startsWith("GET /index.html HTTP/0.1"));

		GlobalWallClock.advanceBy(1);

		var ent2 = tcp2.getChannels().entrySet().iterator().next();
		assertEquals(pc1.getIPAddress(), ent2.getKey().ip());
		assertEquals((short) 49152, ent2.getKey().port());
		var sv = ent2.getValue();
		
		assertEquals(cv.getInitialSeqNum(), sv.getRemoteInitialSeqNum());		
		System.out.println("PC2 SYN " + sv.getInitialSeqNum());
	}

	@Test
	void test_handshake_stage2() {
		http1.requestPage(pc2.getIPAddress(), "/index.html");
		
		
		GlobalWallClock.advanceBy(2);

		var cv = tcp1.getChannels().entrySet().iterator().next().getValue();
		var sv = tcp2.getChannels().entrySet().iterator().next().getValue();
		assertNotNull(cv);
		assertNotNull(sv);
		
		assertEquals(cv.getInitialSeqNum(), sv.getRemoteInitialSeqNum());
		assertEquals(cv.getRemoteInitialSeqNum(), sv.getInitialSeqNum());
		assertEquals(cv.getCurrentSeqNum(), sv.getRemoteSeqNum());
		
		assertEquals(cv.getInitialSeqNum()+ 1, cv.getCurrentSeqNum());
	}

	@Test
	void test_handshake_stage3() {
		http1.requestPage(pc2.getIPAddress(), "/index.html");
		
		
		GlobalWallClock.advanceBy(2);
		
		GlobalWallClock.advanceBy(1);

		var cv = tcp1.getChannels().entrySet().iterator().next().getValue();
		var sv = tcp2.getChannels().entrySet().iterator().next().getValue();
		assertNotNull(cv);
		assertNotNull(sv);
		
		assertEquals(cv.getInitialSeqNum(), sv.getRemoteInitialSeqNum());
		assertEquals(cv.getRemoteInitialSeqNum(), sv.getInitialSeqNum());
		
		assertEquals(cv.getCurrentSeqNum(), sv.getRemoteSeqNum());
		assertEquals(cv.getRemoteSeqNum(), sv.getCurrentSeqNum());
		
		assertEquals(cv.getInitialSeqNum()+ 1, cv.getCurrentSeqNum());
		assertEquals(sv.getInitialSeqNum()+ 1, sv.getCurrentSeqNum());
	}

	@Test
	void test_shutdown() {
		http1.requestPage(pc2.getIPAddress(), "/small.html");
		
		for(int i=0; i<20; i++) {
			System.out.println("Tick " + i);
			Jns3Logger.clearLog();
			GlobalWallClock.advanceBy(1);
			Jns3Logger.println();
		}

		assertEquals(0, tcp1.getChannels().size());
		assertEquals(0, tcp2.getChannels().size());
		assertEquals(0, http1.getSockets().size());
		assertEquals(1, http2.getSockets().size());
		
//		var cv = tcp1.getChannels().entrySet().iterator().next().getValue();
//		var sv = tcp2.getChannels().entrySet().iterator().next().getValue();
//		assertNotNull(cv);
//		assertNotNull(sv);
//		
//		assertEquals(cv.getInitialSeqNum(), sv.getRemoteInitialSeqNum());
//		assertEquals(cv.getRemoteInitialSeqNum(), sv.getInitialSeqNum());
//		
//		assertEquals(cv.getCurrentSeqNum(), sv.getRemoteSeqNum());
//		assertEquals(cv.getRemoteSeqNum(), sv.getCurrentSeqNum());
//		
//		assertEquals(cv.getInitialSeqNum()+ 1, cv.getCurrentSeqNum());
//		assertEquals(sv.getInitialSeqNum()+ 1, sv.getCurrentSeqNum());
	}

	@Test
	void can_load_index_html() throws IOException {
		var stream = http2.getPageLoader().loadFile("/index.html");
		var bytes = stream.readAllBytes();
		assertEquals(192, bytes.length);
	}
				
	@AfterEach
	void tearDown() throws Exception {
		GlobalWallClock.getInstance().clear();
		var errorFree = Jns3Logger.isErrorFree();
		if(!errorFree) {
			Jns3Logger.println();
		}
		Jns3Logger.clearLog();
		assertTrue(errorFree);
	}

}
