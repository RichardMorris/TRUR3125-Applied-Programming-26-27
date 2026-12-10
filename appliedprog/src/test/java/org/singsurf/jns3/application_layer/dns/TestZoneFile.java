package org.singsurf.jns3.application_layer.dns;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.singsurf.jns3.FileLoader;
import org.singsurf.jns3.Jns3Logger;
import org.singsurf.jns3.application_layer.dns.DNSMessage.Question;
import org.singsurf.jns3.hardware.DeviceFactory;
import org.singsurf.jns3.hardware.PC;

class TestZoneFile {
	PC pc = DeviceFactory.getInstance().createPC("PC1");
	DNSProtocol dnsProtocol;
	FileLoader fileLoader;

	@BeforeEach
	void setUp() throws Exception {
		fileLoader = new FileLoader() {
			@Override
			public InputStream loadFile(String path) {
				if(path.startsWith("/")) {
					path = path.substring(1);
				}
				return getClass().getResourceAsStream(path);
			}};
		dnsProtocol = pc.getDNSProtocol();
		dnsProtocol.setPageLoader(fileLoader);
		
	}
	
	@Nested
	class TestRootZone {
		@BeforeEach
		void setUp() throws Exception {
			dnsProtocol.parseZoneFile("/root.zone");
		}
		
		@Test
		void test_root_zone() {
			Jns3Logger.println();
			assertTrue(Jns3Logger.isErrorFree());
			assertEquals(4, dnsProtocol.getZoneEntries().size());
		}

		@Test
		void query_tld_ns_zone_for_en_wikipedia_org() {
			Question question = new Question(
					DomainName.fromString(pc, "en.wikipedia.org"), 
					DNSMessage.TYPE_NS);
				
			var entries = dnsProtocol.getResponses(question);
			assertEquals(1, entries.size());
			var entry = entries.get(0);
			assertEquals("org", entry.name().toString());
			assertEquals("v0n0.pir-ns.org", entry.rname().toString());
			assertEquals(DNSMessage.TYPE_NS, entry.type());
			assertEquals(DNSMessage.CLASS_IN, entry.cls());
		}

		@Test
		void query_org_tld_ns_ip() {
			Question question = new Question(
					DomainName.fromString(pc, "v0n0.pir-ns.org"), 
					DNSMessage.TYPE_A);
				
			var entries = dnsProtocol.getResponses(question);
			assertEquals(1, entries.size());
			var entry = entries.get(0);
			assertEquals("v0n0.pir-ns.org", entry.name().toString());
			assertEquals("199.19.57.1", entry.ip().toString());
			assertEquals(DNSMessage.TYPE_A, entry.type());
			assertEquals(DNSMessage.CLASS_IN, entry.cls());
		}

	}


}
