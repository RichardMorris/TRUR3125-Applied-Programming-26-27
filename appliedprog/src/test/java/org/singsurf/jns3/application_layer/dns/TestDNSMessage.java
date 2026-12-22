package org.singsurf.jns3.application_layer.dns;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.singsurf.jns3.Jns3Utils;
import org.singsurf.jns3.application_layer.dns.DNSMessage.ResponseIP;
import org.singsurf.jns3.application_layer.dns.DNSMessage.ResponseName;
import org.singsurf.jns3.hardware.DeviceFactory;
import org.singsurf.jns3.hardware.HomeRouter;
import org.singsurf.jns3.hardware.PC;
import org.singsurf.jns3.network_layer.IPAddress;

class TestDNSMessage {
	HomeRouter router = DeviceFactory.getInstance().createHomeRouter("Router1");
	DNSProtocol dnsProtocol;
	@BeforeEach
	void setUp() throws Exception {
		PC pc = DeviceFactory.getInstance().createPC("PC1");
		dnsProtocol = pc.getDNSProtocol();
	}

	@Test
	void an_A_query_to_wikipedia() {
		String domainStr = "en.wikipedia.org";
		var msg = DNSMessage.createQuery(dnsProtocol,DNSMessage.TYPE_A, domainStr);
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
		
		DNSMessage parsedMsg = DNSMessage.fromBytes(dnsProtocol, actualBytes);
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
		var domain = DomainName.fromString(router.getDNSProtocol(),"en.wikipedia.org");
		var ip = new IPAddress("185.15.59.240");
		short id = 12345;
		var msg = DNSMessage.createAResponse(dnsProtocol,id,domain,ip, (short) 0x8580);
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
		
		var answer = msg.getAnswers().getFirst();
		assertNotNull(answer);
		assertEquals(domain.toString(), answer.name().toString());
		assertEquals(DNSMessage.TYPE_A, answer.type());
		assertEquals(DNSMessage.CLASS_IN, answer.cls());
		assertEquals(ip, answer.ip());
		
		var ansExpected = "Response[name=" + domain.toString() + ", ttl=3600, type=A, class=IN, ip=" + ip.toString() + "]";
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
		System.out.println(Jns3Utils.odc(actualBytes));
		System.out.println(Jns3Utils.odx(actualBytes));
		System.out.println(Jns3Utils.odi(actualBytes));
		System.out.println(Jns3Utils.odw(actualBytes));
		System.out.println(Jns3Utils.odl(actualBytes));

		assertEquals(expectedBytes.length, actualBytes.length);
		assertArrayEquals(expectedBytes, actualBytes);
		
		DNSMessage parsedMsg = DNSMessage.fromBytes(dnsProtocol, actualBytes);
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
		var domain = DomainName.fromString(dnsProtocol,"en.wikipedia.org");
		var ns1 = DomainName.fromString(dnsProtocol, "dyna.wikimedia.org");
		short id = 12345;
		int ttl = 3600;
		var question = new DNSMessage.Question(domain,DNSMessage.TYPE_A);
		var msg = DNSMessage.createCnameResponse(dnsProtocol,id, question, ns1, ttl);

		assertNotNull(msg);
		assertEquals(id, msg.getId());
		assertTrue(msg.isResponse());
		assertEquals(DNSMessage.OPCODE_QUERY, msg.getOpcode());
		assertFalse(msg.isTruncated());
		assertTrue(msg.isAuthoritative());
		assertFalse(msg.isRecursionAvailable());
		assertFalse(msg.isRecursionDesired());
		assertFalse(msg.isAuthenticatedData());
		assertFalse(msg.isCheckingDisabled());
		assertEquals(DNSMessage.RCODE_NOERROR, msg.getResponseCode());
		assertEquals((short) 0x8400, msg.getFlags());
		assertEquals(1, msg.getNumQuestions());
		assertEquals(1, msg.getNumAnswers());
		assertEquals(0, msg.getNumAuthorities());
		assertEquals(0, msg.getNumAdditionals());
		
		assertSame(question,msg.getQuestion(0));
		assertNotNull(question);
		assertEquals(domain.toString(), question.name().toString());
		assertEquals(DNSMessage.TYPE_A, question.type());
		assertEquals(DNSMessage.CLASS_IN, question.cls());
		
		var qestExpteded = "Question[name=" + domain.toString() + ", type=A, class=IN]";
		assertEquals(qestExpteded, question.toString());
		
		var answer = msg.getAnswers().getFirst();
		assertNotNull(answer);
		assertEquals(domain.toString(), answer.name().toString());
		assertEquals(DNSMessage.TYPE_CNAME, answer.type());
		assertEquals(DNSMessage.CLASS_IN, answer.cls());
		assertEquals(ns1, answer.rname());
		
		var ansExpected = "Response[name=" + domain.toString() + ", ttl=3600, type=CNAME, class=IN, rname=" + ns1.toString() + "]";
		assertEquals(ansExpected, answer.toString());
		
		var expected = "DNSMessage[id=" + Short.toUnsignedInt(id) 
			+ ", flags=0x8400, numQuest=1, numAns=1, numAuth=0, numAdd=0]";
		assertEquals(expected, msg.toHeaderString());
		
		var fullExpected = expected + "\n  " + qestExpteded + "\n" +
				"  " + ansExpected + "\n";
		assertEquals(fullExpected, msg.toString());
		
		System.out.println("DNSMessage: " + msg.toString());
		
		byte[] expectedBytes = new byte[] {
				(byte) ((id >> 8) & 0xFF), (byte) (id & 0xFF), // ID
				(byte) 0x84, (byte) 0x00, // Flags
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
				0x00, 0x05, // QTYPE CNAME
				0x00, 0x01, // QCLASS IN
				0x00, 0x00, 0x0E, 0x10, // TTL 3600 seconds
				0x00, 0x14, // RDLENGTH 4 bytes
				4, 'd', 'y', 'n', 'a',
				9, 'w', 'i', 'k', 'i', 'm', 'e', 'd', 'i', 'a', 
				3, 'o', 'r', 'g',
				0

		};
		
		byte[] actualBytes = msg.getBytes();
		System.out.println(Jns3Utils.odc(actualBytes));
		System.out.println(Jns3Utils.odx(actualBytes));
		System.out.println(Jns3Utils.odi(actualBytes));
		System.out.println(Jns3Utils.odw(actualBytes));
		System.out.println(Jns3Utils.odl(actualBytes));

		assertEquals(expectedBytes.length, actualBytes.length);
		assertArrayEquals(expectedBytes, actualBytes);
		
		DNSMessage parsedMsg = DNSMessage.fromBytes(dnsProtocol, actualBytes);
		assertNotNull(parsedMsg);
		assertEquals(expected, parsedMsg.toHeaderString());

		byte[] parsedBytes = parsedMsg.getBytes();
		assertEquals(expectedBytes.length, parsedBytes.length);
		assertArrayEquals(expectedBytes, parsedBytes);

		question = parsedMsg.getQuestion(0);
		assertNotNull(question);
		assertEquals(domain.toString(), question.name().toString());
		System.out.println(parsedMsg.toString());
	}

	@Test
	void an_NS_response_for_wikipedia() {
		var domain = DomainName.fromString(dnsProtocol,"en.wikipedia.org");
		var rdomain = DomainName.fromString(dnsProtocol,"wikipedia.org");
		var ns1 = DomainName.fromString(dnsProtocol, "ns1.wikimedia.org");
		var nsip = new IPAddress("208.80.153.231");
		short id = 12345;
		int ttl = 3600;
		
		var question = new DNSMessage.Question(domain,DNSMessage.TYPE_NS);
		var auth = new ResponseName(rdomain, ns1, DNSMessage.TYPE_NS, DNSMessage.CLASS_IN, ttl);
		var add = new ResponseIP(ns1, nsip, DNSMessage.TYPE_A, DNSMessage.CLASS_IN, ttl);
		var msg = DNSMessage.createNSResponse(dnsProtocol,id,question,auth, add, true);
		
		assertNotNull(msg);
		assertEquals(id, msg.getId());
		assertTrue(msg.isResponse());
		assertEquals(DNSMessage.OPCODE_QUERY, msg.getOpcode());
		assertFalse(msg.isTruncated());
		assertTrue(msg.isAuthoritative());
		assertFalse(msg.isRecursionAvailable());
		assertFalse(msg.isRecursionDesired());
		assertFalse(msg.isAuthenticatedData());
		assertFalse(msg.isCheckingDisabled());
		assertEquals(DNSMessage.RCODE_NOERROR, msg.getResponseCode());
		assertEquals((short) 0x8400, msg.getFlags());
		assertEquals(1, msg.getNumQuestions());
		assertEquals(0, msg.getNumAnswers());
		assertEquals(1, msg.getNumAuthorities());
		assertEquals(1, msg.getNumAdditionals());
		
		assertSame(question, msg.getQuestion(0));
		assertNotNull(question);
		assertEquals(domain.toString(), question.name().toString());
		assertEquals(DNSMessage.TYPE_NS, question.type());
		assertEquals(DNSMessage.CLASS_IN, question.cls());
		
		var qestExpteded = "Question[name=" + domain.toString() + ", type=NS, class=IN]";
		assertEquals(qestExpteded, question.toString());
		

		assertSame(add, msg.getAdditionals().getFirst());
		assertNotNull(add);
		assertEquals(ns1.toString(), add.name().toString());
		assertEquals(DNSMessage.TYPE_A, add.type());		
		assertSame(auth, msg.getAuthorities().getFirst());
		assertNotNull(auth);
		assertEquals(rdomain.toString(), auth.name().toString());
		assertEquals(DNSMessage.TYPE_NS, auth.type());
		assertEquals(DNSMessage.CLASS_IN, auth.cls());
		assertEquals(ns1, auth.rname());

		assertEquals(DNSMessage.CLASS_IN, add.cls());
		assertEquals(nsip, add.ip());

		var authExpected = "Response[name=" + rdomain.toString() + ", ttl=3600, type=NS, class=IN, rname=" + ns1.toString() + "]";
		assertEquals(authExpected, auth.toString());
		
		var addExpected = "Response[name=" + ns1.toString() + ", ttl=3600, type=A, class=IN, ip=" + nsip.toString() + "]";
		assertEquals(addExpected, add.toString());

		
		var expected = "DNSMessage[id=" + Short.toUnsignedInt(id) 
			+ ", flags=0x8400, numQuest=1, numAns=0, numAuth=1, numAdd=1]";
		assertEquals(expected, msg.toHeaderString());
		
		var fullExpected = expected + "\n  " + qestExpteded + "\n" +
				"  " + authExpected + "\n" +
				"  " + addExpected + "\n";
		assertEquals(fullExpected, msg.toString());
		
		System.out.println("DNSMessage: " + msg.toString());
		
		byte[] expectedBytes = new byte[] {
				(byte) ((id >> 8) & 0xFF), (byte) (id & 0xFF), // ID
				(byte) 0x84, (byte) 0x00, // Flags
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
		System.out.println(Jns3Utils.odc(actualBytes));
		System.out.println(Jns3Utils.odx(actualBytes));
		System.out.println(Jns3Utils.odi(actualBytes));
		System.out.println(Jns3Utils.odw(actualBytes));
		System.out.println(Jns3Utils.odl(actualBytes));

		assertEquals(expectedBytes.length, actualBytes.length);
		assertArrayEquals(expectedBytes, actualBytes);
		
		DNSMessage parsedMsg = DNSMessage.fromBytes(dnsProtocol, actualBytes);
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

	@Test
	void an_SOA_response() {
		// org. 3600    IN  SOA v0n0.pir-ns.org hostmaster.donuts.email 1796882233 7200 900 1209600 3600

		var domain = DomainName.fromString(dnsProtocol,"org");
		int soattl = 86400;
		var ns = DomainName.fromString(dnsProtocol, "v0n0.pir-ns.org");
		var email = DomainName.fromString(dnsProtocol, "hostmaster.donuts.email");
		var emailstr = "hostmaster@donuts.email";
		int serial = 1796882233;
		int refresh = 7200;
		int retry = 900;
		int expire = 1209600;
		int minttl = 3600;
		short id = 12345;
		var nsip = new IPAddress("199.19.57.1");
		var nsttl = 518400;
		
		var question = new DNSMessage.Question(domain,DNSMessage.TYPE_SOA);
		var soa = new DNSMessage.ResponseSOA(domain, soattl, ns, email, serial, refresh, retry, expire, minttl);	
		var auth = new ResponseName(domain, ns, DNSMessage.TYPE_NS, DNSMessage.CLASS_IN, nsttl);
		var add = new ResponseIP(ns, nsip, DNSMessage.TYPE_A, DNSMessage.CLASS_IN, nsttl);

		var msg = DNSMessage.createSOAResponse(dnsProtocol,id, question, soa, auth, add);
		assertNotNull(msg);
		assertEquals(id, msg.getId());
		assertTrue(msg.isResponse());
		assertEquals(DNSMessage.OPCODE_QUERY, msg.getOpcode());
		assertFalse(msg.isTruncated());
		assertTrue(msg.isAuthoritative());
		assertFalse(msg.isRecursionAvailable());
		assertFalse(msg.isRecursionDesired());
		assertFalse(msg.isAuthenticatedData());
		assertFalse(msg.isCheckingDisabled());
		assertEquals(DNSMessage.RCODE_NOERROR, msg.getResponseCode());
		assertEquals((short) 0x8400, msg.getFlags());
		assertEquals(1, msg.getNumQuestions());
		assertEquals(1, msg.getNumAnswers());
		assertEquals(1, msg.getNumAuthorities());
		assertEquals(1, msg.getNumAdditionals());
		
		assertSame(question, msg.getQuestion(0));
		assertNotNull(question);
		assertEquals(domain.toString(), question.name().toString());
		assertEquals(DNSMessage.TYPE_SOA, question.type());
		assertEquals(DNSMessage.CLASS_IN, question.cls());
		
		var qestExpteded = "Question[name=" + domain.toString() + ", type=SOA, class=IN]";
		assertEquals(qestExpteded, question.toString());
		
		var ans = msg.getAnswers().getFirst();
		assertNotNull(ans);
		assertInstanceOf(DNSMessage.ResponseSOA.class, ans);
		assertSame(soa, ans);
		
		assertEquals(domain.toString(), soa.name().toString());
		assertEquals(DNSMessage.TYPE_SOA, soa.type());
		assertEquals(DNSMessage.CLASS_IN, soa.cls());
		assertEquals(ns, soa.ns());
		assertEquals(email, soa.email());
		assertEquals(serial, soa.serial());
		assertEquals(refresh, soa.refresh());
		assertEquals(retry, soa.retry());
		assertEquals(expire, soa.expire());
		assertEquals(minttl, soa.minttl());
		
		assertSame(auth,msg.getAuthorities().getFirst());
		assertNotNull(auth);
		assertEquals(domain.toString(), auth.name().toString());
		assertEquals(DNSMessage.TYPE_NS, auth.type());
		assertEquals(DNSMessage.CLASS_IN, auth.cls());
		assertEquals(ns, auth.rname());

		assertSame(add, msg.getAdditionals().getFirst());
		assertNotNull(add);
		assertEquals(ns.toString(), add.name().toString());
		assertEquals(DNSMessage.TYPE_A, add.type());
		assertEquals(DNSMessage.CLASS_IN, add.cls());
		assertEquals(nsip, add.ip());
		
		var ansExpected = "Response[name=" + domain.toString() 
			+ ", ttl=86400, type=SOA, class=IN"
			+ ", ns=" + ns.toString() 
			+ ", email=" + emailstr
			+ ", serial=" + serial
			+ ", refresh=" + refresh
			+ ", retry=" + retry
			+ ", expire=" + expire
			+ ", minttl=" + minttl
			+ "]";
		assertEquals(ansExpected, ans.toString());

		var authExpected = "Response[name=" + domain.toString() + ", ttl=518400, type=NS, class=IN, rname=" + ns.toString() + "]";
		assertEquals(authExpected, auth.toString());

		var addExpected = "Response[name=" + ns.toString() + ", ttl=518400, type=A, class=IN, ip=" + nsip.toString() + "]";
		assertEquals(addExpected, add.toString());

		
		var expected = "DNSMessage[id=" + Short.toUnsignedInt(id) 
			+ ", flags=0x8400, numQuest=1, numAns=1, numAuth=1, numAdd=1]";
		assertEquals(expected, msg.toHeaderString());
		
		var fullExpected = expected + "\n  " + qestExpteded + "\n" +
				"  " + ansExpected + "\n" +
				"  " + authExpected + "\n" +
				"  " + addExpected + "\n";
		assertEquals(fullExpected, msg.toString());
		
		System.out.println("DNSMessage: " + msg.toString());
		
		byte[] expectedBytes = new byte[] {
				(byte) ((id >> 8) & 0xFF), (byte) (id & 0xFF), // ID
				(byte) 0x84, (byte) 0x00, // Flags
				0x00, 0x01, // QDCOUNT
				0x00, 0x01, // ANCOUNT
				0x00, 0x01, // NSCOUNT
				0x00, 0x01, // ADCOUNT
				// Question section
				3, 'o', 'r', 'g', 
				0,
				0x00, 0x06, // RTYPE SOA
				0x00, 0x01, // QCLASS IN
				// SOA section
				3, 'o', 'r', 'g',
				0,
				0x00, 0x06, // QTYPE SOA
				0x00, 0x01, // QCLASS IN
				0x00, 0x01, 0x51, (byte) 0x80, // TTL 86400 seconds
				0x00, 0x3e, // RDLENGTH 4 bytes
				
//					var ns = DomainName.fromString(pc, "v0n0.pir-ns.org");
//				var email = DomainName.fromString(pc, "hostmaster.donuts.email");
				// ns
				4, 'v', '0', 'n', '0', 
				6, 'p', 'i', 'r', '-', 'n', 's',
				3, 'o', 'r', 'g',
				0,
				// email
				10, 'h', 'o', 's', 't', 'm', 'a', 's', 't', 'e', 'r',
				6, 'd', 'o', 'n', 'u', 't', 's',
				5, 'e', 'm', 'a', 'i', 'l',
				0,
				// serial
				(byte) ((serial >> 24) & 0xFF), (byte) ((serial >> 16) & 0xFF), (byte) ((serial >> 8) & 0xFF), (byte) (serial & 0xFF),
				// refresh
				(byte) ((refresh >> 24) & 0xFF), (byte) ((refresh >> 16) & 0xFF), (byte) ((refresh >> 8) & 0xFF), (byte) (refresh & 0xFF),
				// retry
				(byte) ((retry >> 24) & 0xFF), (byte) ((retry >> 16) & 0xFF), (byte) ((retry >> 8) & 0xFF), (byte) (retry & 0xFF),
				// expire
				(byte) ((expire >> 24) & 0xFF), (byte) ((expire >> 16) & 0xFF), (byte) ((expire >> 8) & 0xFF), (byte) (expire & 0xFF),
				// minttl
				(byte) ((minttl >> 24) & 0xFF), (byte) ((minttl >> 16) & 0xFF), (byte) ((minttl >> 8) & 0xFF), (byte) (minttl & 0xFF),

				
				// Authorative Name server section
				3, 'o', 'r', 'g',
				0,
				0x00, 0x02, // QTYPE NS
				0x00, 0x01, // QCLASS IN
				0x00, 0x07, (byte) 0xE9, 0x00, // TTL 3600 seconds
				0x00, 0x11, // RDLENGTH 4 bytes
				4, 'v', '0', 'n', '0', 
				6, 'p', 'i', 'r', '-', 'n', 's',
				3, 'o', 'r', 'g',
				0,
				
				// Additional section
				4, 'v', '0', 'n', '0', 
				6, 'p', 'i', 'r', '-', 'n', 's',
				3, 'o', 'r', 'g',
				0,
				0x00, 0x01, // QTYPE A
				0x00, 0x01, // QCLASS IN
				0x00, 0x07, (byte) 0xE9, 0x00, // TTL 518400 seconds
				0x00, 0x04, // RDLENGTH 4 bytes
				(byte) 199, (byte) 19, (byte) 57, (byte) 1 // RDATA
				//199.19.57.1
		};
		
		byte[] actualBytes = msg.getBytes();
		System.out.println(Jns3Utils.odc(actualBytes));
		System.out.println(Jns3Utils.odx(actualBytes));
		System.out.println(Jns3Utils.odi(actualBytes));
		System.out.println(Jns3Utils.odw(actualBytes));
		System.out.println(Jns3Utils.odl(actualBytes));

		assertEquals(expectedBytes.length, actualBytes.length);
		assertArrayEquals(expectedBytes, actualBytes);
		
		DNSMessage parsedMsg = DNSMessage.fromBytes(dnsProtocol, actualBytes);
		assertNotNull(parsedMsg);
		assertEquals(expected, parsedMsg.toHeaderString());

		byte[] parsedBytes = parsedMsg.getBytes();
		assertEquals(expectedBytes.length, parsedBytes.length);
		assertArrayEquals(expectedBytes, parsedBytes);

		question = parsedMsg.getQuestion(0);
		assertNotNull(question);
		assertEquals(domain.toString(), question.name().toString());
		assertEquals(DNSMessage.TYPE_SOA, question.type());
		assertEquals(DNSMessage.CLASS_IN, question.cls());
		
		System.out.println("Parsed DNSMessage: " + parsedMsg.toString());
	}

}
