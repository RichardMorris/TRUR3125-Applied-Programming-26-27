package org.singsurf.jns3.application_layer.dns;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.singsurf.jns3.FileLoader;
import org.singsurf.jns3.Jns3Logger;
import org.singsurf.jns3.application_layer.dns.DNSMessage.Question;
import org.singsurf.jns3.application_layer.dns.DNSMessage.ResponseSOA;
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
			Jns3Logger.clearLog();
			dnsProtocol.parseZoneFile("/root.zone");
		}
		
		@Test
		void test_root_zone() {
			Jns3Logger.println();
			assertTrue(Jns3Logger.isErrorFree());
			assertEquals(5, dnsProtocol.zoneTable.getZoneEntries().size());
		}

		@Test
		void query_root_soa() {
			// .  86400  IN  SOA a.root-servers.net. nstld.verisign-grs.com. 2026120902  1800   900 604800 86400

			Question question = new Question(
					DomainName.emptyName(), 
					DNSMessage.TYPE_SOA);

			var entries = dnsProtocol.zoneTable.getResponses(question);
			assertEquals(1, entries.size());
			var entry = (ResponseSOA) entries.get(0);
			assertEquals("<Root>", entry.name().toString());
			assertEquals(86400, entry.ttl());
			assertEquals(DNSMessage.CLASS_IN, entry.cls());
			assertEquals(DNSMessage.TYPE_SOA, entry.type());
			assertEquals("a.root-servers.net", entry.ns().toString());
			assertEquals("nstld.verisign-grs.com", entry.email().toString());
			assertEquals(2026120902, entry.serial());
			assertEquals(1800, entry.refresh());
			assertEquals(900, entry.retry());
			assertEquals(604800, entry.expire());
			assertEquals(86400, entry.minttl());
		}

		@Test
		void query_root_ns_dot() {
			Question question = new Question(
					DomainName.emptyName(), 
					DNSMessage.TYPE_NS);
				
			var entries = dnsProtocol.zoneTable.getResponses(question);
			assertEquals(1, entries.size());
			var entry = entries.get(0);
			assertEquals("<Root>", entry.name().toString());
			assertEquals("a.root-servers.net", entry.rname().toString());
			assertEquals(DNSMessage.TYPE_NS, entry.type());
			assertEquals(DNSMessage.CLASS_IN, entry.cls());
		}

		@Test
		void query_tld_ns_for_en_wikipedia_org() {
			Question question = new Question(
					DomainName.fromString(dnsProtocol, "en.wikipedia.org"), 
					DNSMessage.TYPE_NS);
				
			var entries = dnsProtocol.zoneTable.getResponses(question);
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
					DomainName.fromString(dnsProtocol, "v0n0.pir-ns.org"), 
					DNSMessage.TYPE_A);
				
			var entries = dnsProtocol.zoneTable.getResponses(question);
			assertEquals(1, entries.size());
			var entry = entries.get(0);
			assertEquals("v0n0.pir-ns.org", entry.name().toString());
			assertEquals("199.19.57.1", entry.ip().toString());
			assertEquals(DNSMessage.TYPE_A, entry.type());
			assertEquals(DNSMessage.CLASS_IN, entry.cls());
		}

		@Test
		void query_root_ns_ip() {
			Question question = new Question(
					DomainName.fromString(dnsProtocol, "a.root-servers.net"), 
					DNSMessage.TYPE_A);
				
			var entries = dnsProtocol.zoneTable.getResponses(question);
			assertEquals(1, entries.size());
			var entry = entries.get(0);
			assertEquals("a.root-servers.net", entry.name().toString());
			assertEquals("198.41.0.4", entry.ip().toString());
			assertEquals(DNSMessage.TYPE_A, entry.type());
			assertEquals(DNSMessage.CLASS_IN, entry.cls());
		}
		
		
		@Test
		void build_response_message_root_ns() {
			var qmsg = DNSMessage.createQuery(dnsProtocol, DNSMessage.TYPE_NS, "" );
			var rmsg = dnsProtocol.zoneTable.buildResponse(qmsg);
			assertNotNull(rmsg);
			assertEquals((short) 0x8400, rmsg.getFlags());
			assertEquals(1, rmsg.getNumQuestions());
			assertEquals(0, rmsg.getNumAnswers());
			assertEquals(1, rmsg.getNumAuthorities());
			assertEquals(1, rmsg.getNumAdditionals());
			
			var expected = "DNSMessage[id=" + Short.toUnsignedInt(rmsg.getId()) 
					+ ", flags=0x8400, numQuest=1, numAns=0, numAuth=1, numAdd=1]\n"
					+ "  Question[name=<Root>, type=NS, class=IN]\n"
					+ "  Response[name=<Root>, ttl=518400, type=NS, class=IN, rname=a.root-servers.net]\n"
					+ "  Response[name=a.root-servers.net, ttl=518400, type=A, class=IN, ip=198.41.0.4]\n";
			System.out.println(rmsg.toString());
			assertEquals(expected, rmsg.toString());
		}

		@Test
		void build_response_message_wikipedia_ns() {
			var qmsg = DNSMessage.createQuery(dnsProtocol, DNSMessage.TYPE_NS, "en.wikipedia.org" );
			var rmsg = dnsProtocol.zoneTable.buildResponse(qmsg);
			Jns3Logger.println();
			assertNotNull(rmsg);
			assertEquals((short) 0x8000, rmsg.getFlags());
			assertEquals(1, rmsg.getNumQuestions());
			assertEquals(0, rmsg.getNumAnswers());
			assertEquals(1, rmsg.getNumAuthorities());
			assertEquals(1, rmsg.getNumAdditionals());
			
			var expected = "DNSMessage[id=" + Short.toUnsignedInt(rmsg.getId()) 
					+ ", flags=0x8000, numQuest=1, numAns=0, numAuth=1, numAdd=1]\n"
					+ "  Question[name=en.wikipedia.org, type=NS, class=IN]\n"
					+ "  Response[name=org, ttl=172800, type=NS, class=IN, rname=v0n0.pir-ns.org]\n"
					+ "  Response[name=v0n0.pir-ns.org, ttl=172800, type=A, class=IN, ip=199.19.57.1]\n";
			System.out.println(rmsg.toString());
			assertEquals(expected, rmsg.toString());
		}

		@Test
		void build_response_message_SOA() {
			var qmsg = DNSMessage.createQuery(dnsProtocol, DNSMessage.TYPE_SOA, "" );
			var rmsg = dnsProtocol.zoneTable.buildResponse(qmsg);
			assertNotNull(rmsg);
			System.out.println(rmsg.toString());
			assertEquals((short) 0x8400, rmsg.getFlags());
			assertEquals(1, rmsg.getNumQuestions());
			assertEquals(1, rmsg.getNumAnswers());
			assertEquals(1, rmsg.getNumAuthorities());
			assertEquals(1, rmsg.getNumAdditionals());
			
			var expected = "DNSMessage[id="+Short.toUnsignedInt(qmsg.getId())+", flags=0x8400, numQuest=1, numAns=1, numAuth=1, numAdd=1]\n"
					+ "  Question[name=<Root>, type=SOA, class=IN]\n"
					+ "  Response[name=<Root>, ttl=86400, type=SOA, class=IN, ns=a.root-servers.net, email=nstld@verisign-grs.com, "
						+ "serial=2026120902, refresh=1800, retry=900, expire=604800, minttl=86400]\n"
					+ "  Response[name=<Root>, ttl=518400, type=NS, class=IN, rname=a.root-servers.net]\n"
					+ "  Response[name=a.root-servers.net, ttl=518400, type=A, class=IN, ip=198.41.0.4]\n";

			assertEquals(expected, rmsg.toString());
		}
	}

	@Nested
	class TestOrgZone {
		@BeforeEach
		void setUp() throws Exception {
			Jns3Logger.clearLog();
			dnsProtocol.parseZoneFile("/org.zone");
		}
		
		@Test
		void test_org_zone() {
			Jns3Logger.println();
			assertTrue(Jns3Logger.isErrorFree());
			assertEquals(7, dnsProtocol.zoneTable.getZoneEntries().size());
		}

		@Test
		void query_tld_soa() {
			// org.  3600    IN  SOA 
			// v0n0.pir-ns.org. hostmaster.donuts.email. 
			// 1796882233 7200 900 1209600 3600

			Question question = new Question(
					DomainName.fromString(dnsProtocol, "org"), 
					DNSMessage.TYPE_SOA);
				
			var entries = dnsProtocol.zoneTable.getResponses(question);
			assertEquals(1, entries.size());
			var entry = (ResponseSOA) entries.get(0);
			assertEquals("org", entry.name().toString());
			assertEquals(3600, entry.ttl());
			assertEquals(DNSMessage.CLASS_IN, entry.cls());
			assertEquals(DNSMessage.TYPE_SOA, entry.type());
			assertEquals("v0n0.pir-ns.org", entry.ns().toString());
			assertEquals("hostmaster@donuts.email", entry.email().asEmail());
			assertEquals(1796882233, entry.serial());
			assertEquals(7200, entry.refresh());
			assertEquals(900, entry.retry());
			assertEquals(1209600, entry.expire());
			assertEquals(3600, entry.minttl());
		}

		@Test
		void query_tld_ns() {
			// org. 172800  IN  NS  v0n0.pir-ns.org.
			Question question = new Question(
					DomainName.fromString(dnsProtocol, "org"), 
					DNSMessage.TYPE_NS);
				
			var entries = dnsProtocol.zoneTable.getResponses(question);
			assertEquals(1, entries.size());
			var entry = entries.get(0);
			assertEquals("org", entry.name().toString());
			assertEquals("v0n0.pir-ns.org", entry.rname().toString());
			assertEquals(DNSMessage.TYPE_NS, entry.type());
			assertEquals(DNSMessage.CLASS_IN, entry.cls());
		}

		@Test
		void query_root_ns_ip() {
			Question question = new Question(
					DomainName.fromString(dnsProtocol, "v0n0.pir-ns.org"), 
					DNSMessage.TYPE_A);
				
			var entries = dnsProtocol.zoneTable.getResponses(question);
			assertEquals(1, entries.size());
			var entry = entries.get(0);
			assertEquals("v0n0.pir-ns.org", entry.name().toString());
			assertEquals("199.19.57.1", entry.ip().toString());
			assertEquals(DNSMessage.TYPE_A, entry.type());
			assertEquals(DNSMessage.CLASS_IN, entry.cls());
		}

		@Test
		void query_auth_ns_for_en_wikipedia_org() {
			Question question = new Question(
					DomainName.fromString(dnsProtocol, "en.wikipedia.org"), 
					DNSMessage.TYPE_NS);
				
			var entries = dnsProtocol.zoneTable.getResponses(question);
			assertEquals(1, entries.size());
			var entry = entries.get(0);
			assertEquals("wikipedia.org", entry.name().toString());
			assertEquals("ns0.wikimedia.org", entry.rname().toString());
			assertEquals(DNSMessage.TYPE_NS, entry.type());
			assertEquals(DNSMessage.CLASS_IN, entry.cls());
		}

		@Test
		void query_auth_ns_ip_for_en_wikipedia_org() {
			Question question = new Question(
					DomainName.fromString(dnsProtocol, "ns0.wikimedia.org"), 
					DNSMessage.TYPE_A);
				
			var entries = dnsProtocol.zoneTable.getResponses(question);
			assertEquals(1, entries.size());
			var entry = entries.get(0);
			assertEquals("ns0.wikimedia.org", entry.name().toString());
			assertEquals("208.80.154.238", entry.ip().toString());
			assertEquals(DNSMessage.TYPE_A, entry.type());
			assertEquals(DNSMessage.CLASS_IN, entry.cls());
		}

		@Test
		void build_response_message_wikipedia_ns() {
			var qmsg = DNSMessage.createQuery(dnsProtocol, DNSMessage.TYPE_NS, "en.wikipedia.org" );
			var rmsg = dnsProtocol.zoneTable.buildResponse(qmsg);
			assertNotNull(rmsg);
			assertEquals((short) 0x8000, rmsg.getFlags());
			assertEquals(1, rmsg.getNumQuestions());
			assertEquals(0, rmsg.getNumAnswers());
			assertEquals(1, rmsg.getNumAuthorities());
			assertEquals(1, rmsg.getNumAdditionals());
			
			var expected = "DNSMessage[id=" + Short.toUnsignedInt(rmsg.getId()) 
					+ ", flags=0x8000, numQuest=1, numAns=0, numAuth=1, numAdd=1]\n"
					+ "  Question[name=en.wikipedia.org, type=NS, class=IN]\n"
					+ "  Response[name=wikipedia.org, ttl=3600, type=NS, class=IN, rname=ns0.wikimedia.org]\n"
					+ "  Response[name=ns0.wikimedia.org, ttl=3600, type=A, class=IN, ip=208.80.154.238]\n";
			System.out.println(rmsg.toString());
			assertEquals(expected, rmsg.toString());
		}
	}
	
	@Nested
	class TestWikipediaZone {
		@BeforeEach
		void setUp() throws Exception {
			Jns3Logger.clearLog();
			dnsProtocol.parseZoneFile("/wikimedia.zone");
		}
		
		@Test
		void test_wikimedia_zone() {
			Jns3Logger.println();
			assertTrue(Jns3Logger.isErrorFree());
			assertEquals(9, dnsProtocol.zoneTable.getZoneEntries().size());
		}

		@Test
		void query_tld_soa() {
			// wikimedia.org.      600     IN  SOA   
			// ns0.wikimedia.org. hostmaster.wikimedia.org. 
			// 2026120914 43200 7200 1209600 600

			Question question = new Question(
					DomainName.fromString(dnsProtocol, "wikimedia.org"), 
					DNSMessage.TYPE_SOA);
				
			var entries = dnsProtocol.zoneTable.getResponses(question);
			assertEquals(1, entries.size());
			var entry = (ResponseSOA) entries.get(0);
			assertEquals("wikimedia.org", entry.name().toString());
			assertEquals(600, entry.ttl());
			assertEquals(DNSMessage.CLASS_IN, entry.cls());
			assertEquals(DNSMessage.TYPE_SOA, entry.type());
			assertEquals("ns0.wikimedia.org", entry.ns().toString());
			assertEquals("hostmaster@wikimedia.org", entry.email().asEmail());
			assertEquals(2026120914, entry.serial());
			assertEquals(43200, entry.refresh());
			assertEquals(7200, entry.retry());
			assertEquals(1209600, entry.expire());
			assertEquals(600, entry.minttl());
		}

		@Test
		void query_auth_ns() {
			//wikimedia.org.      3600    IN  NS  ns0.wikimedia.org.
			Question question = new Question(
					DomainName.fromString(dnsProtocol, "wikimedia.org"), 
					DNSMessage.TYPE_NS);
				
			var entries = dnsProtocol.zoneTable.getResponses(question);
			assertEquals(1, entries.size());
			var entry = entries.get(0);
			assertEquals("wikimedia.org", entry.name().toString());
			assertEquals("ns0.wikimedia.org", entry.rname().toString());
			assertEquals(DNSMessage.TYPE_NS, entry.type());
			assertEquals(DNSMessage.CLASS_IN, entry.cls());
		}

		@Test
		void query_root_ns_ip() {
			// ns0.wikimedia.org.  3600    IN  A   208.80.154.238
			Question question = new Question(
					DomainName.fromString(dnsProtocol, "ns0.wikimedia.org"), 
					DNSMessage.TYPE_A);
				
			var entries = dnsProtocol.zoneTable.getResponses(question);
			assertEquals(1, entries.size());
			var entry = entries.get(0);
			assertEquals("ns0.wikimedia.org", entry.name().toString());
			assertEquals("208.80.154.238", entry.ip().toString());
			assertEquals(DNSMessage.TYPE_A, entry.type());
			assertEquals(DNSMessage.CLASS_IN, entry.cls());
		}

		@Test
		void query_auth_ns_for_en_wikipedia_org() {
			Question question = new Question(
					DomainName.fromString(dnsProtocol, "en.wikipedia.org"), 
					DNSMessage.TYPE_NS);
				
			var entries = dnsProtocol.zoneTable.getResponses(question);
			assertEquals(1, entries.size());
			var entry = entries.get(0);
			assertEquals("wikipedia.org", entry.name().toString());
			assertEquals("ns0.wikimedia.org", entry.rname().toString());
			assertEquals(DNSMessage.TYPE_NS, entry.type());
			assertEquals(DNSMessage.CLASS_IN, entry.cls());
		}

		@Test
		void query_auth_ns_ip_for_en_wikipedia_org() {
			Question question = new Question(
					DomainName.fromString(dnsProtocol, "ns0.wikimedia.org"), 
					DNSMessage.TYPE_A);
				
			var entries = dnsProtocol.zoneTable.getResponses(question);
			assertEquals(1, entries.size());
			var entry = entries.get(0);
			assertEquals("ns0.wikimedia.org", entry.name().toString());
			assertEquals("208.80.154.238", entry.ip().toString());
			assertEquals(DNSMessage.TYPE_A, entry.type());
			assertEquals(DNSMessage.CLASS_IN, entry.cls());
		}

		@Test
		void query_dyna_for_en_wikipedia_org() {
			Question question = new Question(
					DomainName.fromString(dnsProtocol, "dyna.wikimedia.org"), 
					DNSMessage.TYPE_A);
				
			var entries = dnsProtocol.zoneTable.getResponses(question);
			assertEquals(1, entries.size());
			var entry = entries.get(0);
			assertEquals("dyna.wikimedia.org", entry.name().toString());
			assertEquals("185.15.59.224", entry.ip().toString());
			assertEquals(DNSMessage.TYPE_A, entry.type());
			assertEquals(DNSMessage.CLASS_IN, entry.cls());
		}

		@Test
		void build_response_message_wikipedia_ns() {
			var qmsg = DNSMessage.createQuery(dnsProtocol, DNSMessage.TYPE_NS, "en.wikipedia.org" );
			var rmsg = dnsProtocol.zoneTable.buildResponse(qmsg);
			assertNotNull(rmsg);
			assertEquals((short) 0x8400, rmsg.getFlags());
			assertEquals(1, rmsg.getNumQuestions());
			assertEquals(0, rmsg.getNumAnswers());
			assertEquals(1, rmsg.getNumAuthorities());
			assertEquals(1, rmsg.getNumAdditionals());
			
			var expected = "DNSMessage[id=" + Short.toUnsignedInt(rmsg.getId()) 
					+ ", flags=0x8400, numQuest=1, numAns=0, numAuth=1, numAdd=1]\n"
					+ "  Question[name=en.wikipedia.org, type=NS, class=IN]\n"
					+ "  Response[name=wikipedia.org, ttl=3600, type=NS, class=IN, rname=ns0.wikimedia.org]\n"
					+ "  Response[name=ns0.wikimedia.org, ttl=3600, type=A, class=IN, ip=208.80.154.238]\n";
			System.out.println(rmsg.toString());
			assertEquals(expected, rmsg.toString());
		}

		@Test
		void query_ip_for_en_wikipedia_org() {
			Question question = new Question(
					DomainName.fromString(dnsProtocol, "en.wikipedia.org"), 
					DNSMessage.TYPE_A);
				
			var entries = dnsProtocol.zoneTable.getResponses(question);
			assertEquals(1, entries.size());
			var entry = entries.get(0);
			assertEquals("en.wikipedia.org", entry.name().toString());
			assertEquals("dyna.wikimedia.org", entry.rname().toString());
			assertEquals(DNSMessage.TYPE_CNAME, entry.type());
			assertEquals(DNSMessage.CLASS_IN, entry.cls());
		}
		
		@Test
		void build_response_message_wikipedia_cname() {
			var qmsg = DNSMessage.createQuery(dnsProtocol, DNSMessage.TYPE_A, "en.wikipedia.org" );
			var rmsg = dnsProtocol.zoneTable.buildResponse(qmsg);
			assertNotNull(rmsg);
			assertEquals((short) 0x8400, rmsg.getFlags());
			assertEquals(1, rmsg.getNumQuestions());
			assertEquals(2, rmsg.getNumAnswers());
			assertEquals(0, rmsg.getNumAuthorities());
			assertEquals(0, rmsg.getNumAdditionals());
			
			var expected = "DNSMessage[id=" + Short.toUnsignedInt(rmsg.getId()) 
					+ ", flags=0x8400, numQuest=1, numAns=2, numAuth=0, numAdd=0]\n"
					+ "  Question[name=en.wikipedia.org, type=A, class=IN]\n"
					+ "  Response[name=en.wikipedia.org, ttl=86400, type=CNAME, class=IN, rname=dyna.wikimedia.org]\n"
					+ "  Response[name=dyna.wikimedia.org, ttl=180, type=A, class=IN, ip=185.15.59.224]\n";
			System.out.println(rmsg.toString());
			assertEquals(expected, rmsg.toString());
		}

		@Test
		void build_response_message_wikipedia_dyna() {
			var qmsg = DNSMessage.createQuery(dnsProtocol, DNSMessage.TYPE_A, "dyna.wikimedia.org" );
			var rmsg = dnsProtocol.zoneTable.buildResponse(qmsg);
			assertNotNull(rmsg);
			System.out.println(rmsg.toString());
			assertEquals((short) 0x8400, rmsg.getFlags());
			assertEquals(1, rmsg.getNumQuestions());
			assertEquals(1, rmsg.getNumAnswers());
			assertEquals(0, rmsg.getNumAuthorities());
			assertEquals(0, rmsg.getNumAdditionals());
			
			var expected = "DNSMessage[id=" + Short.toUnsignedInt(rmsg.getId()) 
					+ ", flags=0x8400, numQuest=1, numAns=1, numAuth=0, numAdd=0]\n"
					+ "  Question[name=dyna.wikimedia.org, type=A, class=IN]\n"
					+ "  Response[name=dyna.wikimedia.org, ttl=180, type=A, class=IN, ip=185.15.59.224]\n";
			assertEquals(expected, rmsg.toString());
		}

		@Test
		void build_response_message_unknowm() {
			var qmsg = DNSMessage.createQuery(dnsProtocol, DNSMessage.TYPE_A, "dyna.wikipedia.org" );
			var rmsg = dnsProtocol.zoneTable.buildResponse(qmsg);
			assertNotNull(rmsg);
			System.out.println(rmsg.toString());
			assertEquals((short) 0x8403, rmsg.getFlags());
			assertEquals(1, rmsg.getNumQuestions());
			assertEquals(0, rmsg.getNumAnswers());
			assertEquals(1, rmsg.getNumAuthorities());
			assertEquals(0, rmsg.getNumAdditionals());
			
			var expected = "DNSMessage[id=" + Short.toUnsignedInt(rmsg.getId()) 
					+ ", flags=0x8403, numQuest=1, numAns=0, numAuth=1, numAdd=0]\n"
					+ "  Question[name=dyna.wikipedia.org, type=A, class=IN]\n"
					+ "  Response[name=wikimedia.org, ttl=600, type=SOA, class=IN, ns=ns0.wikimedia.org, email=hostmaster@wikimedia.org, "
					+ "serial=2026120914, refresh=43200, retry=7200, expire=1209600, minttl=600]\n";
			assertEquals(expected, rmsg.toString());
		}

		@Test
		void query_unknown() {
			Question question = new Question(
					DomainName.fromString(dnsProtocol, "dyna.wikipedia.org"), 
					DNSMessage.TYPE_A);
				
			var entries = dnsProtocol.zoneTable.getResponses(question);
			assertEquals(0, entries.size());
		}
	}
}
