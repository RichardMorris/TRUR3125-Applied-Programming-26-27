package org.singsurf.jns3.transport_layer.tcp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.singsurf.jns3.Jns3Logger;
import org.singsurf.jns3.application_layer.http.HTTPClient;
import org.singsurf.jns3.application_layer.http.HTTPServer;
import org.singsurf.jns3.application_layer.http.PageLoader;
import org.singsurf.jns3.generic_protocol.PolledSocket;
import org.singsurf.jns3.hardware.DeviceFactory;
import org.singsurf.jns3.hardware.GlobalWallClock;
import org.singsurf.jns3.hardware.PC;
import org.singsurf.jns3.physical_layer.BufferedConnection;

class TestHTTPwithSimpleNetwork {
	PC pc1;
	PC pc2;
	HTTPClient http1;
	TCPProtocol tcp1;
	TCPProtocol tcp2;
	HTTPServer http2;
	short windowSize = 1024;
	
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
		var pl = new PageLoader() {
			@Override
			public InputStream loadFile(String path) {
				if(path.startsWith("/")) {
					path = path.substring(1);
				}
				return getClass().getResourceAsStream(path);
			}};
		http2 = new HTTPServer(pc2,pl);
		tcp2.register(http2);
		
		var connection = new BufferedConnection(pc1.getEndPoint(), pc2.getEndPoint());
		assertNotNull(connection);
		
		pc1.getArpProtocol().sendGARPRequest();
		GlobalWallClock.advanceBy(2);
	}

	@Test
	void test_request_string() {
		String path = "/index.html";
		String request = http1.getRequestString(path);
		System.out.println("Request:\n" + request);
		String expected = "GET /index.html HTTP/0.1\r\nUser-Agent: HTTPClient/0.1\r\nAccept: text/html\r\n\r\n";
		assertEquals(expected, request);
	}
	@Test
	void test_handshake_stage1() {
		http1.requestPage(pc2.getIPAddress(), "/index.html");
		System.out.println(http1.getRequestString("/index.html"));
		assertEquals(1, tcp1.channels.size());
		
		var ent = tcp1.channels.entrySet().iterator().next();
		assertEquals(pc2.getIPAddress(), ent.getKey().ip());
		assertEquals(80, ent.getKey().port());
		var cv = ent.getValue();
		
		System.out.println("SYN "+cv.getInitialSeqNum());
		assertEquals(0, cv.getInitialRemoteSeqNum());
//		var text = new String(cv.getMessage().getContents());
//		assertTrue(text.startsWith("GET /index.html HTTP/0.1"));

		GlobalWallClock.advanceBy(1);

		var ent2 = tcp2.channels.entrySet().iterator().next();
		assertEquals(pc1.getIPAddress(), ent2.getKey().ip());
		assertEquals(12345, ent2.getKey().port());
		var sv = ent2.getValue();
		
		assertEquals(cv.getInitialSeqNum(), sv.getInitialRemoteSeqNum());		
		System.out.println("PC2 SYN " + sv.getInitialSeqNum());
	}

	@Test
	void test_handshake_stage2() {
		http1.requestPage(pc2.getIPAddress(), "/index.html");
		
		
		GlobalWallClock.advanceBy(2);

		var cv = tcp1.channels.entrySet().iterator().next().getValue();
		var sv = tcp2.channels.entrySet().iterator().next().getValue();
		assertNotNull(cv);
		assertNotNull(sv);
		
		assertEquals(cv.getInitialSeqNum(), sv.getInitialRemoteSeqNum());
		assertEquals(cv.getInitialRemoteSeqNum(), sv.getInitialSeqNum());
		assertEquals(cv.getCurrentSeqNum(), sv.getCurrentRemoteSeqNum());
		
		assertEquals(cv.getInitialSeqNum()+ 1, cv.getCurrentSeqNum());
	}

	@Test
	void test_handshake_stage3() {
		http1.requestPage(pc2.getIPAddress(), "/index.html");
		
		
		GlobalWallClock.advanceBy(2);
		
		GlobalWallClock.advanceBy(1);

		var cv = tcp1.channels.entrySet().iterator().next().getValue();
		var sv = tcp2.channels.entrySet().iterator().next().getValue();
		assertNotNull(cv);
		assertNotNull(sv);
		
		assertEquals(cv.getInitialSeqNum(), sv.getInitialRemoteSeqNum());
		assertEquals(cv.getInitialRemoteSeqNum(), sv.getInitialSeqNum());
		
		assertEquals(cv.getCurrentSeqNum(), sv.getCurrentRemoteSeqNum());
		assertEquals(cv.getCurrentRemoteSeqNum(), sv.getCurrentSeqNum());
		
		assertEquals(cv.getInitialSeqNum()+ 1, cv.getCurrentSeqNum());
		assertEquals(sv.getInitialSeqNum()+ 1, sv.getCurrentSeqNum());
	}

	@Test
	void http_request_receive_by_server() {
		Jns3Logger.clearLog();
		http1.requestPage(pc2.getIPAddress(), "/index.html");
		
		
		GlobalWallClock.advanceBy(4);
		var cv = tcp1.channels.entrySet().iterator().next().getValue();
//		assertNotNull(cv.currentMessage);
		GlobalWallClock.advanceBy(1);

		Jns3Logger.println();
		
		var sv = tcp2.channels.entrySet().iterator().next().getValue();
		assertNotNull(cv);
		assertNotNull(sv);
		
		assertEquals(cv.getInitialSeqNum(), sv.getInitialRemoteSeqNum());
		assertEquals(cv.getInitialRemoteSeqNum(), sv.getInitialSeqNum());
		
		assertEquals(cv.getCurrentSeqNum(), sv.getCurrentRemoteSeqNum());
		assertEquals(cv.getCurrentRemoteSeqNum(), sv.getCurrentSeqNum());
		
		String request = http1.getRequestString("/index.html");

		assertEquals(cv.getInitialSeqNum()+ 1 + request.length(), cv.getCurrentSeqNum());
		assertEquals(sv.getInitialSeqNum()+ 1, sv.getCurrentSeqNum());
		
		var lastRequest = http2.getRequests().getFirst();
		assertEquals(request, lastRequest);
		var item = Jns3Logger.getItem(2);
		assertEquals("PC2-HTTPD", item.deviceName());
		assertEquals(Jns3Logger.LogLevel.RECEIVED, item.level());
		assertEquals("SocketMessage["+ pc1.getIPAddress() + ":12345->" + pc2.getIPAddress() + ":80]", item.message());
		System.out.println("Request received by server:\n[" + lastRequest + "]");
		
	}

	@Test
	void received_small_page() {
//		PolledSocket.LOG_MESSAGES = true;
		pc1.getTerminal().quite = true;
		Jns3Logger.clearLog();
		http1.requestPage(pc2.getIPAddress(), "/small.html");
		
		
		GlobalWallClock.advanceBy(5);
		var cv = tcp1.channels.entrySet().iterator().next().getValue();
		var sv = tcp2.channels.entrySet().iterator().next().getValue();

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

		assertEquals(cv.getInitialSeqNum(), sv.getInitialRemoteSeqNum());
		assertEquals(cv.getInitialRemoteSeqNum(), sv.getInitialSeqNum());
		
		assertEquals(cv.getCurrentSeqNum(), sv.getCurrentRemoteSeqNum());
		assertEquals(cv.getCurrentRemoteSeqNum(), sv.getCurrentSeqNum());
		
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
			System.out.println("Tick " + i);
			Jns3Logger.clearLog();
			GlobalWallClock.advanceBy(1);
			Jns3Logger.println();
		}
		
		var cv = tcp1.channels.entrySet().iterator().next().getValue();
		var sv = tcp2.channels.entrySet().iterator().next().getValue();
		assertEquals(cv.getInitialSeqNum(), sv.getInitialRemoteSeqNum());
		assertEquals(cv.getInitialRemoteSeqNum(), sv.getInitialSeqNum());
		
		assertEquals(cv.getCurrentSeqNum(), sv.getCurrentRemoteSeqNum());
		assertEquals(cv.getCurrentRemoteSeqNum(), sv.getCurrentSeqNum());
		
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
	void received_large_page_in_fragments() {
//		PolledSocket.LOG_MESSAGES = true;
		pc1.getTerminal().quite = true;
		tcp1.setWindowSize((short) 2048);
		tcp2.setWindowSize((short) 2048);

		
		Jns3Logger.clearLog();
		http1.requestPage(pc2.getIPAddress(), "/table.html");
		Jns3Logger.println();

		for(int i=0; i<30; i++) {
			System.out.println("Tick " + i);
			Jns3Logger.clearLog();
			GlobalWallClock.advanceBy(1);
			Jns3Logger.println();
		}
		
		var cv = tcp1.channels.entrySet().iterator().next().getValue();
		var sv = tcp2.channels.entrySet().iterator().next().getValue();
		assertEquals(cv.getInitialSeqNum(), sv.getInitialRemoteSeqNum());
		assertEquals(cv.getInitialRemoteSeqNum(), sv.getInitialSeqNum());
		
		assertEquals(cv.getCurrentSeqNum(), sv.getCurrentRemoteSeqNum());
		assertEquals(cv.getCurrentRemoteSeqNum(), sv.getCurrentSeqNum());
		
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
//		PolledSocket.LOG_MESSAGES = true;
		pc1.getTerminal().quite = true;
		tcp1.setWindowSize((short) 8296);
		tcp2.setWindowSize((short) 8296);

		
		Jns3Logger.clearLog();
		http1.requestPage(pc2.getIPAddress(), "/table.html");
		Jns3Logger.println();

		for(int i=0; i<30; i++) {
			System.out.println("Tick " + i);
			Jns3Logger.clearLog();
			GlobalWallClock.advanceBy(1);
			Jns3Logger.println();
		}
		
		var cv = tcp1.channels.entrySet().iterator().next().getValue();
		var sv = tcp2.channels.entrySet().iterator().next().getValue();
		assertEquals(cv.getInitialSeqNum(), sv.getInitialRemoteSeqNum());
		assertEquals(cv.getInitialRemoteSeqNum(), sv.getInitialSeqNum());
		
		assertEquals(cv.getCurrentSeqNum(), sv.getCurrentRemoteSeqNum());
		assertEquals(cv.getCurrentRemoteSeqNum(), sv.getCurrentSeqNum());
		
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
	
	@Test
	void test_response_header() {
		var bytes = http2.getFullResponse("/table.html");
		System.out.println(new String(bytes));
		var str = new String(bytes);
		var lines = str.split("\r\n");
		assertEquals("HTTP/0.1 200 OK", lines[0]);
		assertEquals("Server: JNS-HTTP-Server/0.1", lines[1]);
		assertEquals("Content-Type: text/html; charset=ASCII", lines[2]);
		assertEquals("Content-Length: 6306", lines[3]);
		assertEquals("",lines[4]);
		assertEquals("<html>", lines[5]);
		assertEquals("<head>", lines[6]);
		assertEquals("	<title>Ones Complement Table</title>", lines[7]);
	}
	
	@Test
	void test_response_header_not_found() {
		var bytes = http2.getFullResponse("/notfound.html");
		var str = new String(bytes);
		System.out.println(str);
		var lines = str.split("\r\n");
		assertEquals("HTTP/0.1 404 Not Found", lines[0]);
		assertEquals("Server: JNS-HTTP-Server/0.1", lines[1]);
		Jns3Logger.clearLog();
	}
	
	@Test
	void parse_request() {
		var request = http1.getRequestString("/index.html");
		var response = http2.parseRequest(request);
		var str = new String(response);
		var lines = str.split("\r\n");
		assertEquals("HTTP/0.1 200 OK", lines[0]);
	}
	
	@Test
	void test_before() {
		assertTrue(TCPChannel.before(2, 3, 0));
		int initial = Integer.MAX_VALUE - 5;
		assertTrue(TCPChannel.before(initial+1, initial+2, initial));
		assertTrue(TCPChannel.before(initial+1, initial+20, initial));
		assertFalse(initial+1< initial+20);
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
