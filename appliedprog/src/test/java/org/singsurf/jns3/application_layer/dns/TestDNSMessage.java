package org.singsurf.jns3.application_layer.dns;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.singsurf.jns3.hardware.DeviceFactory;
import org.singsurf.jns3.hardware.HomeRouter;
import org.singsurf.jns3.hardware.PC;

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
		assertEquals(DNSMessage.OPCDOE_QUERY, msg.getOpcode());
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

}
