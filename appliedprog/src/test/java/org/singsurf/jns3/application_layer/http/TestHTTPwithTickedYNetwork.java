package org.singsurf.jns3.application_layer.http;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.singsurf.jns3.FileLoader;
import org.singsurf.jns3.Jns3Logger;
import org.singsurf.jns3.hardware.DeviceFactory;
import org.singsurf.jns3.hardware.GlobalWallClock;
import org.singsurf.jns3.hardware.PC;
import org.singsurf.jns3.hardware.TickedYRouter;
import org.singsurf.jns3.physical_layer.BufferedConnection;
import org.singsurf.jns3.physical_layer.CountingConnection;
import org.singsurf.jns3.physical_layer.DelayNConnection;
import org.singsurf.jns3.transport_layer.PolledSocket;
import org.singsurf.jns3.transport_layer.tcp.TCPProtocol;

class TestHTTPwithTickedYNetwork {
	PC pc1;
	PC pc2;
	HTTPClient http1;
	TCPProtocol tcp1;
	TCPProtocol tcp2;
	HTTPServer http2;
	short windowSize = 1024;
	private CountingConnection connection4;
	private CountingConnection connection2;
	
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
		var pl = new FileLoader() {
			@Override
			public InputStream loadFile(String path) {
				if(path.startsWith("/")) {
					path = path.substring(1);
				}
				return getClass().getResourceAsStream(path);
			}};
		http2 = new HTTPServer(pc2,pl);
		tcp2.register(http2);
		
		var yrouter1 = new TickedYRouter("YRouter1", 1, 0);
		var yrouter2 = new TickedYRouter("YRouter2", 9, 1);
		var connection1 = new BufferedConnection(
			pc1.getEndPoint(), 
			yrouter1.getEndPoint(TickedYRouter.LEG_PORT));
		connection2 = new CountingConnection( 
			yrouter1.getEndPoint(TickedYRouter.LEFT_PORT),
			yrouter2.getEndPoint(TickedYRouter.LEFT_PORT));
		var connection3 = new DelayNConnection(11, 
				yrouter1.getEndPoint(TickedYRouter.RIGHT_PORT),
				yrouter2.getEndPoint(TickedYRouter.RIGHT_PORT));
		connection4 = new CountingConnection(
				yrouter2.getEndPoint(TickedYRouter.LEG_PORT),
				pc2.getEndPoint());
		
		assertNotNull(connection1);
		assertNotNull(connection2);
		assertNotNull(connection3);
		assertNotNull(connection4);
		
		pc1.getArpProtocol().sendGARPRequest();
		GlobalWallClock.advanceBy(2);
	}

	@Test
	void received_small_page() {
		PolledSocket.LOG_MESSAGES = true;
		pc1.getTerminal().quite = true;
		Jns3Logger.println();
		Jns3Logger.clearLog();
		http1.requestPage(pc2.getIPAddress(), "/small.html");
		Jns3Logger.println();
		Jns3Logger.clearLog();
		
		
		GlobalWallClock.advanceBy(5);
		var cv = tcp1.getChannels().entrySet().iterator().next().getValue();
		var sv = tcp2.getChannels().entrySet().iterator().next().getValue();

		Jns3Logger.println();
		Jns3Logger.clearLog();
		GlobalWallClock.advanceBy(1);
		Jns3Logger.println();

		Jns3Logger.clearLog();
		GlobalWallClock.advanceBy(1);
		Jns3Logger.println();

		
		Jns3Logger.clearLog();
		GlobalWallClock.advanceBy(1);
		Jns3Logger.println();

		Jns3Logger.clearLog();
		GlobalWallClock.advanceBy(1);
		Jns3Logger.println();

		assertEquals(cv.getInitialSeqNum(), sv.getRemoteInitialSeqNum());
		assertEquals(cv.getRemoteInitialSeqNum(), sv.getInitialSeqNum());
		
		assertEquals(cv.getCurrentSeqNum(), sv.getRemoteSeqNum());
		assertEquals(cv.getRemoteSeqNum(), sv.getCurrentSeqNum());
		
		String request = http1.getRequestString("/small.html");
		String response = http2.getReplyHeader(170,200);

		var term = pc1.getTerminal();
		var lines = term.lines;
		for(var line : lines) {
			System.out.println("Terminal: " + line);
		}
		
		var expectedRelSeq = cv.getInitialSeqNum()+ 1 + request.length() - cv.getInitialSeqNum();
		var actualRelSeq = cv.getCurrentSeqNum() - cv.getInitialSeqNum();
		assertEquals(expectedRelSeq, actualRelSeq);
		
		
		var svExpectedRelSeq = sv.getInitialSeqNum()+ 1
				+response.length() + 170  - sv.getInitialSeqNum();
		var svCurRelSeq = sv.getCurrentSeqNum() - sv.getInitialSeqNum();
		assertEquals(svExpectedRelSeq, svCurRelSeq);
		
		var pages = http1.getReceivedPages();
		assertEquals(1, pages.size());
		var page = pages.get(0);
		assertEquals(170, page.length());
		var lines2 = page.split("\r\n");
		assertEquals("<html>", lines2[0]);
		assertEquals("<head>", lines2[1]);
		assertEquals("	<title>JNS3 Server - small page</title>", lines2[2]);
		assertEquals("</html>", lines2[9]);
		PolledSocket.LOG_MESSAGES = false;
	}

	@Test
	void received_large_page() {
//		PolledSocket.LOG_MESSAGES = true;
		pc1.getTerminal().quite = true;
		tcp1.setWindowSize((short) 1024);
		tcp2.setWindowSize((short) 1024);
		Jns3Logger.clearLog();
		http1.requestPage(pc2.getIPAddress(), "/table.html");
		Jns3Logger.println();

		for(int i=0; i<30; i++) {
			Jns3Logger.clearLog();
			GlobalWallClock.advanceBy(1);
			System.out.println("Tick " + GlobalWallClock.getInstance().getTickCount());
			Jns3Logger.println();
			assertTrue(Jns3Logger.isErrorFree());
		}
		System.out.println(connection2.toString());
		System.out.println(connection4.toString());
		
		int expectedSize = 6306;

		var term = pc1.getTerminal();
		var lines = term.lines;
		for(var line : lines) {
			System.out.println("Terminal: " + line);
		}
		
		
		var pages = http1.getReceivedPages();
		assertEquals(1, pages.size());
		var page = pages.get(0);
		assertEquals(expectedSize, page.length());
		var lines2 = page.split("\r\n");
		assertEquals("<html>", lines2[0]);
		assertEquals("<head>", lines2[1]);
		assertEquals("	<title>Ones Complement Table</title>", lines2[2]);
		assertEquals("0x00FF 255", lines2[517]);
		PolledSocket.LOG_MESSAGES = false;
	}

	@Test
	void received_large_page_in_fragments() {
//		PolledSocket.LOG_MESSAGES = true;
		pc1.getTerminal().quite = true;
		tcp1.setWindowSize((short) 2048);
		tcp2.setWindowSize((short) 2048);

		
		Jns3Logger.clearLog();
		http1.requestPage(pc2.getIPAddress(), "/table.html");
		Jns3Logger.println();

		for(int i=0; i<17; i++) {
			System.out.println("Tick " + i);
			Jns3Logger.clearLog();
			GlobalWallClock.advanceBy(1);
			Jns3Logger.println();
		}
		
		var cv = tcp1.getChannels().entrySet().iterator().next().getValue();
		var sv = tcp2.getChannels().entrySet().iterator().next().getValue();
		assertEquals(cv.getInitialSeqNum(), sv.getRemoteInitialSeqNum());
		assertEquals(cv.getRemoteInitialSeqNum(), sv.getInitialSeqNum());
		
		assertEquals(cv.getCurrentSeqNum(), sv.getRemoteSeqNum());
		assertEquals(cv.getRemoteSeqNum(), sv.getCurrentSeqNum());
		
		int expectedSize = 6306;
		String request = http1.getRequestString("/small.html");
		String response = http2.getReplyHeader(expectedSize, 200);

		var term = pc1.getTerminal();
		var lines = term.lines;
		for(var line : lines) {
			System.out.println("Terminal: " + line);
		}
		
		var expectedRelSeq = cv.getInitialSeqNum()+ 1 + request.length() - cv.getInitialSeqNum();
		var actualRelSeq = cv.getCurrentSeqNum() - cv.getInitialSeqNum();
		assertEquals(expectedRelSeq, actualRelSeq);
		
		
		var svExpectedRelSeq = sv.getInitialSeqNum()+ 1
				+response.length() + expectedSize  - sv.getInitialSeqNum();
		var svCurRelSeq = sv.getCurrentSeqNum() - sv.getInitialSeqNum();
		assertEquals(svExpectedRelSeq, svCurRelSeq);
		
		var pages = http1.getReceivedPages();
		assertEquals(1, pages.size());
		var page = pages.get(0);
		assertEquals(expectedSize, page.length());
		var lines2 = page.split("\r\n");
		assertEquals("<html>", lines2[0]);
		assertEquals("<head>", lines2[1]);
		assertEquals("	<title>Ones Complement Table</title>", lines2[2]);
		assertEquals("0x00FF 255", lines2[517]);
		PolledSocket.LOG_MESSAGES = false;
	}

	@Test
	void received_large_page_with_large_window() throws IOException {
		pc1.getTerminal().quite = true;
		tcp1.setWindowSize((short) 8296);
		tcp2.setWindowSize((short) 8296);

		
		Jns3Logger.clearLog();
		http1.requestPage(pc2.getIPAddress(), "/table.html");
		Jns3Logger.println();

		for(int i=0; i<8; i++) {
			System.out.println("Tick " + i);
			Jns3Logger.clearLog();
			GlobalWallClock.advanceBy(1);
			Jns3Logger.println();
		}
		
		var cv = tcp1.getChannels().entrySet().iterator().next().getValue();
		var sv = tcp2.getChannels().entrySet().iterator().next().getValue();
		assertEquals(cv.getInitialSeqNum(), sv.getRemoteInitialSeqNum());
		assertEquals(cv.getRemoteInitialSeqNum(), sv.getInitialSeqNum());
		
		assertEquals(cv.getCurrentSeqNum(), sv.getRemoteSeqNum());
		assertEquals(cv.getRemoteSeqNum(), sv.getCurrentSeqNum());
		
		int expectedSize = http2.getPageLoader().loadFile("/table.html").readAllBytes().length;
		String request = http1.getRequestString("/small.html");
		String response = http2.getReplyHeader(expectedSize, 200);

		var term = pc1.getTerminal();
		var lines = term.lines;
		for(var line : lines) {
			System.out.println("Terminal: " + line);
		}
		
		var expectedRelSeq = cv.getInitialSeqNum()+ 1 + request.length() - cv.getInitialSeqNum();
		var actualRelSeq = cv.getCurrentSeqNum() - cv.getInitialSeqNum();
		assertEquals(expectedRelSeq, actualRelSeq);
		
		
		var svExpectedRelSeq = sv.getInitialSeqNum()+ 1
				+response.length() + expectedSize  - sv.getInitialSeqNum();
		var svCurRelSeq = sv.getCurrentSeqNum() - sv.getInitialSeqNum();
		assertEquals(svExpectedRelSeq, svCurRelSeq);
		
		var pages = http1.getReceivedPages();
		assertEquals(1, pages.size());
		var page = pages.get(0);
		assertEquals(expectedSize, page.length());
		var lines2 = page.split("\r\n");
		assertEquals("<html>", lines2[0]);
		assertEquals("<head>", lines2[1]);
		assertEquals("	<title>Ones Complement Table</title>", lines2[2]);
		assertEquals("0x00FF 255", lines2[517]);
		PolledSocket.LOG_MESSAGES = false;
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
