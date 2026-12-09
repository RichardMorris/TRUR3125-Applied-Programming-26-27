package org.singsurf.jns3.application_layer.dns;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.singsurf.jns3.Jns3Logger;
import org.singsurf.jns3.hardware.DeviceFactory;
import org.singsurf.jns3.hardware.HomeRouter;
import org.singsurf.jns3.hardware.PC;
import org.singsurf.jns3.network_layer.IPAddress;

class TestDNSMessage {
	PC pc = DeviceFactory.getInstance().createPC("PC1");
	HomeRouter router = DeviceFactory.getInstance().createHomeRouter("Router1");

	@BeforeEach
	void setUp() throws Exception {
	}

	@Test
	void an_A_query_to_wikipedia() {
		String domainStr = "en.wikipedia.org";
		var msg = DNSMessage.createAQuery(pc,domainStr);
		assertNotNull(msg);
		var id = msg.getId();
		assertFalse(msg.isResponse());
		assertEquals(DNSMessage.OPCODE_QUERY, msg.getOpcode());
		assertFalse(msg.isTruncated());
		assertFalse(msg.isAuthoritative());
		assertFalse(msg.isRecursionAvailable());
		assertTrue(msg.isRecursionDesired());
		assertFalse(msg.isAuthenticatedData());
		assertFalse(msg.isCheckingDisabled());
		assertEquals(DNSMessage.RCODE_NOERROR, msg.getResponseCode());
		assertEquals((short) 0x0100, msg.getFlags());
		assertEquals(1, msg.getNumQuestions());
		assertEquals(0, msg.getNumAnswers());
		assertEquals(0, msg.getNumAuthorities());
		assertEquals(0, msg.getNumAdditionals());
		var question = msg.getQuestion(0);
		assertNotNull(question);
		assertEquals(domainStr, question.name().toString());
		assertEquals(DNSMessage.TYPE_A, question.type());
		assertEquals(DNSMessage.CLASS_IN, question.cls());
		
		var qestExpteded = "Question[name=" + domainStr + ", type=A, class=IN]";
		assertEquals(qestExpteded, question.toString());
		
		var expected = "DNSMessage[id=" + Short.toUnsignedInt(id) 
			+ ", flags=0x0100, numQuest=1, numAns=0, numAuth=0, numAdd=0]";
		assertEquals(expected, msg.toHeaderString());
		
		var fullExpected = expected + "\n  " + qestExpteded + "\n";
		assertEquals(fullExpected, msg.toString());
		
		System.out.println("DNSMessage: " + msg.toString());
		
		byte[] expectedBytes = new byte[] {
				(byte) ((id >> 8) & 0xFF), (byte) (id & 0xFF), // ID
				0x01, 0x00, // Flags
				0x00, 0x01, // QDCOUNT
				0x00, 0x00, // ANCOUNT
				0x00, 0x00, // NSCOUNT
				0x00, 0x00, // ARCOUNT
				// Question section
				2, 'e', 'n', 
				9, 'w', 'i', 'k', 'i', 'p', 'e', 'd', 'i', 'a', 
				3, 'o', 'r', 'g', 
				0,
				0x00, 0x01, // QTYPE A
				0x00, 0x01 // QCLASS IN
		};
		
		byte[] actualBytes = msg.getBytes();
		assertEquals(expectedBytes.length, actualBytes.length);
		assertArrayEquals(expectedBytes, actualBytes);
		
		DNSMessage parsedMsg = DNSMessage.fromBytes(pc, actualBytes);
		assertNotNull(parsedMsg);
		assertEquals(expected, parsedMsg.toHeaderString());

		question = parsedMsg.getQuestion(0);
		assertNotNull(question);
		assertEquals(domainStr, question.name().toString());
		assertEquals(DNSMessage.TYPE_A, question.type());
		assertEquals(DNSMessage.CLASS_IN, question.cls());
	}

	@Test
	void an_A_response_to_wikipedia() {
		var domain = DomainName.fromString(router,"en.wikipedia.org");
		var ip = new IPAddress("185.15.59.240");
		short id = 12345;
		var msg = DNSMessage.createAResponse(pc,domain,ip,id, true);
		assertNotNull(msg);
		assertEquals(id, msg.getId());
		assertTrue(msg.isResponse());
		assertEquals(DNSMessage.OPCODE_QUERY, msg.getOpcode());
		assertFalse(msg.isTruncated());
		assertTrue(msg.isAuthoritative());
		assertTrue(msg.isRecursionAvailable());
		assertTrue(msg.isRecursionDesired());
		assertFalse(msg.isAuthenticatedData());
		assertFalse(msg.isCheckingDisabled());
		assertEquals(DNSMessage.RCODE_NOERROR, msg.getResponseCode());
		assertEquals((short) 0x8580, msg.getFlags());
		assertEquals(1, msg.getNumQuestions());
		assertEquals(1, msg.getNumAnswers());
		assertEquals(0, msg.getNumAuthorities());
		assertEquals(0, msg.getNumAdditionals());
		
		var question = msg.getQuestion(0);
		assertNotNull(question);
		assertEquals(domain.toString(), question.name().toString());
		assertEquals(DNSMessage.TYPE_A, question.type());
		assertEquals(DNSMessage.CLASS_IN, question.cls());
		
		var qestExpteded = "Question[name=" + domain.toString() + ", type=A, class=IN]";
		assertEquals(qestExpteded, question.toString());
		
		var answer = msg.getAnswer(0);
		assertNotNull(answer);
		assertEquals(domain.toString(), answer.name().toString());
		assertEquals(DNSMessage.TYPE_A, answer.type());
		assertEquals(DNSMessage.CLASS_IN, answer.cls());
		assertEquals(ip, answer.ip());
		
		var ansExpected = "Response[name=" + domain.toString() + ", ip=" + ip.toString() + ", type=A, class=IN, ttl=3600]";
		assertEquals(ansExpected, answer.toString());
		
		var expected = "DNSMessage[id=" + Short.toUnsignedInt(id) 
			+ ", flags=0x8580, numQuest=1, numAns=1, numAuth=0, numAdd=0]";
		assertEquals(expected, msg.toHeaderString());
		
		var fullExpected = expected + "\n  " + qestExpteded + "\n" +
				"  " + ansExpected + "\n";
		assertEquals(fullExpected, msg.toString());
		
		System.out.println("DNSMessage: " + msg.toString());
		
		byte[] expectedBytes = new byte[] {
				(byte) ((id >> 8) & 0xFF), (byte) (id & 0xFF), // ID
				(byte) 0x85, (byte) 0x80, // Flags
				0x00, 0x01, // QDCOUNT
				0x00, 0x01, // ANCOUNT
				0x00, 0x00, // NSCOUNT
				0x00, 0x00, // ARCOUNT
				// Question section
				2, 'e', 'n', 
				9, 'w', 'i', 'k', 'i', 'p', 'e', 'd', 'i', 'a', 
				3, 'o', 'r', 'g', 
				0,
				0x00, 0x01, // QTYPE A
				0x00, 0x01, // QCLASS IN
				// Answer section
				2, 'e', 'n', 
				9, 'w', 'i', 'k', 'i', 'p', 'e', 'd', 'i', 'a', 
				3, 'o', 'r', 'g', 
				0,
				0x00, 0x01, // QTYPE A
				0x00, 0x01, // QCLASS IN
				0x00, 0x00, 0x0E, 0x10, // TTL 3600 seconds
				0x00, 0x04, // RDLENGTH 4 bytes
				(byte) 185, 15, 59, (byte) 240 // RDATA
		};
		
		byte[] actualBytes = msg.getBytes();
		System.out.println(Jns3Logger.odc(actualBytes));
		System.out.println(Jns3Logger.odx(actualBytes));
		System.out.println(Jns3Logger.odi(actualBytes));
		System.out.println(Jns3Logger.odw(actualBytes));
		System.out.println(Jns3Logger.odl(actualBytes));

		assertEquals(expectedBytes.length, actualBytes.length);
		assertArrayEquals(expectedBytes, actualBytes);
		
		DNSMessage parsedMsg = DNSMessage.fromBytes(pc, actualBytes);
		assertNotNull(parsedMsg);
		assertEquals(expected, parsedMsg.toHeaderString());

		byte[] parsedBytes = parsedMsg.getBytes();
		assertEquals(expectedBytes.length, parsedBytes.length);
		assertArrayEquals(expectedBytes, parsedBytes);

		question = parsedMsg.getQuestion(0);
		assertNotNull(question);
		assertEquals(domain.toString(), question.name().toString());
		assertEquals(DNSMessage.TYPE_A, question.type());
		assertEquals(DNSMessage.CLASS_IN, question.cls());
	}

	
	@Test
	void an_CNAME_response_for_wikipedia() {
		var domain = DomainName.fromString(pc,"en.wikipedia.org");
		var ns1 = DomainName.fromString(pc, "dyna.wikimedia.org");
		short id = 12345;
		var msg = DNSMessage.createCnameResponse(pc,domain,ns1, id, true);
		assertNotNull(msg);
		assertEquals(id, msg.getId());
		assertTrue(msg.isResponse());
		assertEquals(DNSMessage.OPCODE_QUERY, msg.getOpcode());
		assertFalse(msg.isTruncated());
		assertTrue(msg.isAuthoritative());
		assertTrue(msg.isRecursionAvailable());
		assertTrue(msg.isRecursionDesired());
		assertFalse(msg.isAuthenticatedData());
		assertFalse(msg.isCheckingDisabled());
		assertEquals(DNSMessage.RCODE_NOERROR, msg.getResponseCode());
		assertEquals((short) 0x8580, msg.getFlags());
		assertEquals(1, msg.getNumQuestions());
		assertEquals(1, msg.getNumAnswers());
		assertEquals(0, msg.getNumAuthorities());
		assertEquals(0, msg.getNumAdditionals());
		
		var question = msg.getQuestion(0);
		assertNotNull(question);
		assertEquals(domain.toString(), question.name().toString());
		assertEquals(DNSMessage.TYPE_CNAME, question.type());
		assertEquals(DNSMessage.CLASS_IN, question.cls());
		
		var qestExpteded = "Question[name=" + domain.toString() + ", type=CNAME, class=IN]";
		assertEquals(qestExpteded, question.toString());
		
		var answer = msg.getAnswer(0);
		assertNotNull(answer);
		assertEquals(domain.toString(), answer.name().toString());
		assertEquals(DNSMessage.TYPE_NS, answer.type());
		assertEquals(DNSMessage.CLASS_IN, answer.cls());
		assertEquals(ns1, answer.rname());
		
		var ansExpected = "Response[name=" + domain.toString() + ", rname=" + ns1.toString() + ", type=NS, class=IN, ttl=3600]";
		assertEquals(ansExpected, answer.toString());
		
		var expected = "DNSMessage[id=" + Short.toUnsignedInt(id) 
			+ ", flags=0x8580, numQuest=1, numAns=1, numAuth=0, numAdd=0]";
		assertEquals(expected, msg.toHeaderString());
		
		var fullExpected = expected + "\n  " + qestExpteded + "\n" +
				"  " + ansExpected + "\n";
		assertEquals(fullExpected, msg.toString());
		
		System.out.println("DNSMessage: " + msg.toString());
		
		byte[] expectedBytes = new byte[] {
				(byte) ((id >> 8) & 0xFF), (byte) (id & 0xFF), // ID
				(byte) 0x85, (byte) 0x80, // Flags
				0x00, 0x01, // QDCOUNT
				0x00, 0x01, // ANCOUNT
				0x00, 0x00, // NSCOUNT
				0x00, 0x00, // ARCOUNT
				// Question section
				2, 'e', 'n', 
				9, 'w', 'i', 'k', 'i', 'p', 'e', 'd', 'i', 'a', 
				3, 'o', 'r', 'g', 
				0,
				0x00, 0x05, // QTYPE CNAME
				0x00, 0x01, // QCLASS IN
				// Answer section
				2, 'e', 'n', 
				9, 'w', 'i', 'k', 'i', 'p', 'e', 'd', 'i', 'a', 
				3, 'o', 'r', 'g',
				0,
				0x00, 0x02, // QTYPE A
				0x00, 0x01, // QCLASS IN
				0x00, 0x00, 0x0E, 0x10, // TTL 3600 seconds
				0x00, 0x14, // RDLENGTH 4 bytes
				4, 'd', 'y', 'n', 'a',
				9, 'w', 'i', 'k', 'i', 'm', 'e', 'd', 'i', 'a', 
				3, 'o', 'r', 'g',
				0

		};
		
		byte[] actualBytes = msg.getBytes();
		System.out.println(Jns3Logger.odc(actualBytes));
		System.out.println(Jns3Logger.odx(actualBytes));
		System.out.println(Jns3Logger.odi(actualBytes));
		System.out.println(Jns3Logger.odw(actualBytes));
		System.out.println(Jns3Logger.odl(actualBytes));

		assertEquals(expectedBytes.length, actualBytes.length);
		assertArrayEquals(expectedBytes, actualBytes);
		
		DNSMessage parsedMsg = DNSMessage.fromBytes(pc, actualBytes);
		assertNotNull(parsedMsg);
		assertEquals(expected, parsedMsg.toHeaderString());

		byte[] parsedBytes = parsedMsg.getBytes();
		assertEquals(expectedBytes.length, parsedBytes.length);
		assertArrayEquals(expectedBytes, parsedBytes);

		question = parsedMsg.getQuestion(0);
		assertNotNull(question);
		assertEquals(domain.toString(), question.name().toString());
		assertEquals(DNSMessage.TYPE_CNAME, question.type());
		assertEquals(DNSMessage.CLASS_IN, question.cls());
	}

	@Test
	void an_NS_response_for_wikipedia() {
		var domain = DomainName.fromString(pc,"en.wikipedia.org");
		var rdomain = DomainName.fromString(pc,"wikipedia.org");
		var ns1 = DomainName.fromString(pc, "ns1.wikimedia.org");
		var nsip = new IPAddress("208.80.153.231");
		short id = 12345;
		var msg = DNSMessage.createNSResponse(pc,domain,rdomain,ns1,nsip,id);
		assertNotNull(msg);
		assertEquals(id, msg.getId());
		assertTrue(msg.isResponse());
		assertEquals(DNSMessage.OPCODE_QUERY, msg.getOpcode());
		assertFalse(msg.isTruncated());
		assertFalse(msg.isAuthoritative());
		assertTrue(msg.isRecursionAvailable());
		assertTrue(msg.isRecursionDesired());
		assertFalse(msg.isAuthenticatedData());
		assertFalse(msg.isCheckingDisabled());
		assertEquals(DNSMessage.RCODE_NOERROR, msg.getResponseCode());
		assertEquals((short) 0x8180, msg.getFlags());
		assertEquals(1, msg.getNumQuestions());
		assertEquals(0, msg.getNumAnswers());
		assertEquals(1, msg.getNumAuthorities());
		assertEquals(1, msg.getNumAdditionals());
		
		var question = msg.getQuestion(0);
		assertNotNull(question);
		assertEquals(domain.toString(), question.name().toString());
		assertEquals(DNSMessage.TYPE_NS, question.type());
		assertEquals(DNSMessage.CLASS_IN, question.cls());
		
		var qestExpteded = "Question[name=" + domain.toString() + ", type=NS, class=IN]";
		assertEquals(qestExpteded, question.toString());
		
		var auth = msg.getAuthority(0);
		assertNotNull(auth);
		assertEquals(rdomain.toString(), auth.name().toString());
		assertEquals(DNSMessage.TYPE_NS, auth.type());
		assertEquals(DNSMessage.CLASS_IN, auth.cls());
		assertEquals(ns1, auth.rname());

		var add = msg.getAdditional(0);
		assertNotNull(add);
		assertEquals(ns1.toString(), add.name().toString());
		assertEquals(DNSMessage.TYPE_A, add.type());
		assertEquals(DNSMessage.CLASS_IN, add.cls());
		assertEquals(nsip, add.ip());

		var authExpected = "Response[name=" + rdomain.toString() + ", rname=" + ns1.toString() + ", type=NS, class=IN, ttl=3600]";
		assertEquals(authExpected, auth.toString());
		
		var addExpected = "Response[name=" + ns1.toString() + ", ip=" + nsip.toString() + ", type=A, class=IN, ttl=3600]";
		assertEquals(addExpected, add.toString());

		
		var expected = "DNSMessage[id=" + Short.toUnsignedInt(id) 
			+ ", flags=0x8180, numQuest=1, numAns=0, numAuth=1, numAdd=1]";
		assertEquals(expected, msg.toHeaderString());
		
		var fullExpected = expected + "\n  " + qestExpteded + "\n" +
				"  " + authExpected + "\n" +
				"  " + addExpected + "\n";
		assertEquals(fullExpected, msg.toString());
		
		System.out.println("DNSMessage: " + msg.toString());
		
		byte[] expectedBytes = new byte[] {
				(byte) ((id >> 8) & 0xFF), (byte) (id & 0xFF), // ID
				(byte) 0x81, (byte) 0x80, // Flags
				0x00, 0x01, // QDCOUNT
				0x00, 0x00, // ANCOUNT
				0x00, 0x01, // NSCOUNT
				0x00, 0x01, // ARCOUNT
				// Question section
				2, 'e', 'n', 
				9, 'w', 'i', 'k', 'i', 'p', 'e', 'd', 'i', 'a', 
				3, 'o', 'r', 'g', 
				0,
				0x00, 0x02, // RTYPE NS
				0x00, 0x01, // QCLASS IN
				// Auth section
				9, 'w', 'i', 'k', 'i', 'p', 'e', 'd', 'i', 'a', 
				3, 'o', 'r', 'g',
				0,
				0x00, 0x02, // QTYPE NS
				0x00, 0x01, // QCLASS IN
				0x00, 0x00, 0x0E, 0x10, // TTL 3600 seconds
				0x00, 0x13, // RDLENGTH 4 bytes
				3, 'n', 's', '1',
				9, 'w', 'i', 'k', 'i', 'm', 'e', 'd', 'i', 'a', 
				3, 'o', 'r', 'g',
				0,
				// Additional section
				3, 'n', 's', '1',
				9, 'w', 'i', 'k', 'i', 'm', 'e', 'd', 'i', 'a',
				3, 'o', 'r', 'g',
				0,
				0x00, 0x01, // QTYPE A
				0x00, 0x01, // QCLASS IN
				0x00, 0x00, 0x0E, 0x10, // TTL 3600 seconds
				0x00, 0x04, // RDLENGTH 4 bytes
				(byte) 208, (byte) 80, (byte) 153, (byte) 231 // RDATA
		};
		
		byte[] actualBytes = msg.getBytes();
		System.out.println(Jns3Logger.odc(actualBytes));
		System.out.println(Jns3Logger.odx(actualBytes));
		System.out.println(Jns3Logger.odi(actualBytes));
		System.out.println(Jns3Logger.odw(actualBytes));
		System.out.println(Jns3Logger.odl(actualBytes));

		assertEquals(expectedBytes.length, actualBytes.length);
		assertArrayEquals(expectedBytes, actualBytes);
		
		DNSMessage parsedMsg = DNSMessage.fromBytes(pc, actualBytes);
		assertNotNull(parsedMsg);
		assertEquals(expected, parsedMsg.toHeaderString());

		byte[] parsedBytes = parsedMsg.getBytes();
		assertEquals(expectedBytes.length, parsedBytes.length);
		assertArrayEquals(expectedBytes, parsedBytes);

		question = parsedMsg.getQuestion(0);
		assertNotNull(question);
		assertEquals(domain.toString(), question.name().toString());
		assertEquals(DNSMessage.TYPE_NS, question.type());
		assertEquals(DNSMessage.CLASS_IN, question.cls());
	}

}
