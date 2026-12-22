package org.singsurf.jns3.application_layer.dns;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.singsurf.jns3.Jns3Logger;
import org.singsurf.jns3.hardware.DeviceFactory;
import org.singsurf.jns3.hardware.PC;

class TestDomainName {
	DNSProtocol dnsProtocol;
	@BeforeEach
	void setUp() throws Exception {
		PC pc = DeviceFactory.getInstance().createPC("PC1");
		dnsProtocol = pc.getDNSProtocol();
	}

	@Test
	void test_en_wikipedia_org() {
		DomainName domainName = DomainName.fromString(dnsProtocol, "en.wikipedia.org");
		assertNotNull(domainName);
		assertEquals(3, domainName.getLabels().size());
		assertEquals("en", domainName.getLabels().get(0).toString());
		assertEquals("wikipedia", domainName.getLabels().get(1).toString());
		assertEquals("org", domainName.getLabels().get(2).toString());
		assertEquals("en.wikipedia.org", domainName.toString());
		
		byte[] expectedBytes = new byte[] { 2, 'e', 'n', 9, 'w', 'i', 'k', 'i', 'p', 'e', 'd', 'i', 'a', 3, 'o', 'r', 'g', 0 };
		assertArrayEquals(expectedBytes, domainName.toBytes());
		
		byte[] expectedLenBytes = new byte[] { 0, 18, 2, 'e', 'n', 9, 'w', 'i', 'k', 'i', 'p', 'e', 'd', 'i', 'a', 3, 'o', 'r', 'g', 0 };
		assertArrayEquals(expectedLenBytes, domainName.toBytesWithLength());
		
	}

	@Test
	void test_a_dot_b() {
		DomainName domainName = DomainName.fromString(dnsProtocol, "a.b");
		assertNotNull(domainName);
		assertEquals(2, domainName.getLabels().size());
		assertEquals("a", domainName.getLabels().get(0).toString());
		assertEquals("b", domainName.getLabels().get(1).toString());
		
		byte[] expectedBytes = new byte[] { 1, 'a', 1, 'b', 0 };
		assertArrayEquals(expectedBytes, domainName.toBytes());
		
		byte[] expectedLenBytes = new byte[] { 0, 5, 1, 'a', 1, 'b', 0 };
		assertArrayEquals(expectedLenBytes, domainName.toBytesWithLength());
		
	}

	@Test
	void test_A_dot_B_is_lowercase() {
		DomainName domainName = DomainName.fromString(dnsProtocol, "A.B");
		assertNotNull(domainName);
		assertEquals(2, domainName.getLabels().size());
		assertEquals("a", domainName.getLabels().get(0).toString());
		assertEquals("b", domainName.getLabels().get(1).toString());
		
		byte[] expectedBytes = new byte[] { 1, 'a', 1, 'b', 0 };
		assertArrayEquals(expectedBytes, domainName.toBytes());
		
		byte[] expectedLenBytes = new byte[] { 0, 5, 1, 'a', 1, 'b', 0 };
		assertArrayEquals(expectedLenBytes, domainName.toBytesWithLength());
		
	}

	@Test
	void test_ab() {
		DomainName domainName = DomainName.fromString(dnsProtocol, "ab");
		assertNotNull(domainName);
		assertEquals(1, domainName.getLabels().size());
		assertEquals("ab", domainName.getLabels().get(0).toString());
		
		byte[] expectedBytes = new byte[] { 2, 'a', 'b', 0 };
		assertArrayEquals(expectedBytes, domainName.toBytes());
		
		byte[] expectedLenBytes = new byte[] { 0, 4, 2, 'a', 'b', 0 };
		assertArrayEquals(expectedLenBytes, domainName.toBytesWithLength());
		
	}

	@Test
	void test_numeric() {
		DomainName domainName = DomainName.fromString(dnsProtocol, "en.wiki-0123.org");
		assertNotNull(domainName);
		assertEquals(3, domainName.getLabels().size());
		assertEquals("en", domainName.getLabels().get(0).toString());
		assertEquals("wiki-0123", domainName.getLabels().get(1).toString());
		assertEquals("org", domainName.getLabels().get(2).toString());
		
		byte[] expectedBytes = new byte[] { 2, 'e', 'n', 9, 'w', 'i', 'k', 'i', '-', '0', '1', '2', '3', 3, 'o', 'r', 'g', 0 };
		assertArrayEquals(expectedBytes, domainName.toBytes());
	}

	@Test
	void test_invalid_domain_name() {
		Jns3Logger.clearLog();
		DomainName domainName = DomainName.fromString(dnsProtocol, null);
		assertNull(domainName);
		Jns3Logger.println();
		assertEquals(1, Jns3Logger.size());
		assertFalse(Jns3Logger.isErrorFree());
				
		Jns3Logger.clearLog();
		domainName = DomainName.fromString(dnsProtocol, "invalid_domain_name");
		assertNull(domainName);
		Jns3Logger.println();
		assertEquals(1, Jns3Logger.size());
		assertFalse(Jns3Logger.isErrorFree());

		Jns3Logger.clearLog();
		domainName = DomainName.fromString(dnsProtocol, "invalid-.com");
		assertNull(domainName);
		Jns3Logger.println();
		assertEquals(1, Jns3Logger.size());
		assertFalse(Jns3Logger.isErrorFree());

		Jns3Logger.clearLog();
		domainName = DomainName.fromString(dnsProtocol, "0invalid.com");
		assertNull(domainName);
		Jns3Logger.println();
		assertEquals(1, Jns3Logger.size());
		assertFalse(Jns3Logger.isErrorFree());

		Jns3Logger.clearLog();
		domainName = DomainName.fromString(dnsProtocol, "-invalid.com");
		assertNull(domainName);
		Jns3Logger.println();
		assertEquals(1, Jns3Logger.size());
		assertFalse(Jns3Logger.isErrorFree());

		Jns3Logger.clearLog();
		domainName = DomainName.fromString(dnsProtocol, ".invalid.com");
		assertNull(domainName);
		Jns3Logger.println();
		assertEquals(1, Jns3Logger.size());
		assertFalse(Jns3Logger.isErrorFree());

		Jns3Logger.clearLog();
		domainName = DomainName.fromString(dnsProtocol, "invalid.com.");
		assertNull(domainName);
		Jns3Logger.println();
		assertEquals(1, Jns3Logger.size());
		assertFalse(Jns3Logger.isErrorFree());

		Jns3Logger.clearLog();
		domainName = DomainName.fromString(dnsProtocol, "invalid..com");
		assertNull(domainName);
		Jns3Logger.println();
		assertEquals(1, Jns3Logger.size());
		assertFalse(Jns3Logger.isErrorFree());

		Jns3Logger.clearLog();
		StringBuilder longLabel = new StringBuilder();
		for (char i = 'a'; i <= 'z'; i++) {
			longLabel.append(i);
		}
		for (char i = 'A'; i <= 'Z'; i++) {
			longLabel.append(i);
		}
		for (char i = '0'; i <= '9'; i++) {
			longLabel.append(i);
		}
		longLabel.append('0'); // 63 characters
		domainName = DomainName.fromString(dnsProtocol, longLabel.toString() + ".com");
		assertNotNull(domainName);
		longLabel.append('1'); // 64 characters, which is invalid
		domainName = DomainName.fromString(dnsProtocol, longLabel.toString() + ".com");
		Jns3Logger.println();
		assertEquals(1, Jns3Logger.size());
		assertFalse(Jns3Logger.isErrorFree());
		
		Jns3Logger.clearLog();
		StringBuilder longDomain = new StringBuilder();
		for (int i = 0; i < 10; i++) {
			if (i > 0) {
				longDomain.append('.');
			}
			for (char c = 'a'; c <= 'z'; c++) {
				longDomain.append(c);
			}
		}
		domainName = DomainName.fromString(dnsProtocol, longDomain.toString());
		assertNull(domainName);
		assertEquals(1, Jns3Logger.size());
		assertFalse(Jns3Logger.isErrorFree());
		Jns3Logger.println();
		Jns3Logger.clearLog();
	}
	
	@Test
	void test_match_tail() {
		var root = DomainName.emptyName();
		var org = DomainName.fromString(dnsProtocol, "org");
		var com = DomainName.fromString(dnsProtocol, "com");
		var wiki_org = DomainName.fromString(dnsProtocol, "wikipedia.org");
		var en_wiki_org = DomainName.fromString(dnsProtocol, "en.wikipedia.org");
		
		assertTrue(root.matchTail(root));
		assertTrue(root.matchTail(org));
		assertTrue(root.matchTail(com));
		assertTrue(root.matchTail(wiki_org));
		assertTrue(root.matchTail(en_wiki_org));
		
		assertFalse(org.matchTail(root));
		assertTrue(org.matchTail(org));
		assertFalse(org.matchTail(com));
		assertTrue(org.matchTail(wiki_org));
		assertTrue(org.matchTail(en_wiki_org));
		
		assertFalse(wiki_org.matchTail(root));
		assertFalse(wiki_org.matchTail(org));
		assertFalse(wiki_org.matchTail(com));
		assertTrue(wiki_org.matchTail(wiki_org));
		assertTrue(wiki_org.matchTail(en_wiki_org));
		
		assertFalse(en_wiki_org.matchTail(root));
		assertFalse(en_wiki_org.matchTail(org));
		assertFalse(en_wiki_org.matchTail(com));
		assertFalse(en_wiki_org.matchTail(wiki_org));
		assertTrue(en_wiki_org.matchTail(en_wiki_org));
	}
	
	@Test
	void parseEmpty() {
		Jns3Logger.clearLog();
		var domainName = DomainName.fromString(dnsProtocol, "");
		assertNotNull(domainName);
		assertEquals(0,domainName.numLabels());
		assertTrue(Jns3Logger.isErrorFree());
	}
	
	@Test
	void parseDottedName() {
		var domainName = DomainName.fromDotString(dnsProtocol, "en.wikipedia.org.");
		assertNotNull(domainName);
		assertEquals("en.wikipedia.org", domainName.toString());
		assertEquals(3, domainName.numLabels());
	}
	
	@Test
	void parseSingleDotName() {
		var empty = DomainName.fromDotString(dnsProtocol, ".");
		assertNotNull(empty);
		assertEquals(0, empty.numLabels());
		assertEquals("<Root>", empty.toString());
	}

	@Test
	void parseEmailName() {
		var domainName = DomainName.fromDotString(dnsProtocol, "hostmaster.wikimedia.org.");
		assertNotNull(domainName);
		assertEquals("hostmaster@wikimedia.org", domainName.asEmail());
	}

}
