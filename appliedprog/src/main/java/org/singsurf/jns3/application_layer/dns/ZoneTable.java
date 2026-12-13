package org.singsurf.jns3.application_layer.dns;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;

import org.singsurf.jns3.FileLoader;
import org.singsurf.jns3.Jns3Logger;
import org.singsurf.jns3.application_layer.dns.DNSMessage.Question;
import org.singsurf.jns3.application_layer.dns.DNSMessage.Response;
import org.singsurf.jns3.application_layer.dns.DNSMessage.ResponseIP;
import org.singsurf.jns3.application_layer.dns.DNSMessage.ResponseName;
import org.singsurf.jns3.application_layer.dns.DNSMessage.ResponseSOA;
import org.singsurf.jns3.hardware.ProtocolDevice;
import org.singsurf.jns3.network_layer.IPAddress;

/**
 * Represents a DNS zone table, which contains DNS records for a specific domain.
 */
public class ZoneTable {
	public static boolean LOG_MESSAGES = false;
	
	/**
	 * Represents an entry in the zone table.
	 */
	public interface ZoneEntry {
		DomainName key();
		Response response();
	}

	/**
	 * Represents a Name Server (NS) entry in the zone table.
	 */
	record NameServerEntry(DomainName host, DomainName ns,	int ttl) 
			implements ZoneEntry {
		@Override
		public DomainName key() {
			return host;
		}
		@Override
		public Response response() {
			return new ResponseName(host, ns, DNSMessage.TYPE_NS, DNSMessage.CLASS_IN, ttl);
		}
	}

	/**
	 * Represents a Canonical Name (CNAME) entry in the zone table.
	 */
	public record CNameEntry(DomainName host, DomainName cname,	int ttl) 
		implements ZoneEntry {
		@Override
		public DomainName key() {
			return host;
		}
		@Override
		public Response response() {
			return new ResponseName(host, cname, DNSMessage.TYPE_CNAME, DNSMessage.CLASS_IN, ttl);
		}
	}

	/**
	 * Represents an Address (A) entry in the zone table.
	 */
	public record ARecordEntry(DomainName host, IPAddress ip, int ttl) 
			implements ZoneEntry {
		@Override
		public DomainName key() {
			return host;
		}
		@Override
		public Response response() {
			return new ResponseIP(host, ip, DNSMessage.TYPE_A, DNSMessage.CLASS_IN, ttl);
		}
	}

	/**
	 * Represents a Start of Authority (SOA) entry in the zone table.
	 */
	public record SOARecordEntry(DomainName host, int ttl, DomainName ns, DomainName email,
	int serial, int refresh, int retry, int expire, int minttl) implements ZoneEntry {
		@Override
		public DomainName key() {
			return host;
		}

		@Override
		public Response response() {
			return new ResponseSOA(host, ttl, ns, email,
					serial, refresh, retry, expire, minttl);
		}
	}

	ProtocolDevice device;
	String name;

	List<DomainName> origins = new ArrayList<>();
	FileLoader pageLoader;
	List<ZoneEntry> zoneEntries = new ArrayList<>();

	ZoneTable(ProtocolDevice device, String name) {
		super();
		this.device = device;
		this.name = name;
	}
	
	void parseZoneFile(String name) {
		InputStream is = pageLoader.loadFile(name);
		try(var in = new BufferedReader(new InputStreamReader(is)) ) {
			String line;
			while((line = in.readLine()) != null) {
				line = line.trim();
				if(LOG_MESSAGES)
					System.out.println("Parsing line [" + line+"]");
				if(line.isEmpty() ) {
					continue; // Skip empty lines and comments
				}
				var parts = line.split("\\s+");
				
				if(line.startsWith("$ORIGIN")) {
					if(parts.length < 2) {
						Jns3Logger.logError(name, "Invalid $ORIGIN directive: " + line);
						return;
					}
					var origin = DomainName.fromDotString(device, parts[1]);
					origins.add(origin);
					if(LOG_MESSAGES)
						Jns3Logger.logInfo(name, "Set origin to: " + origin);
					continue;
				}
				if(parts.length < 3) {
					Jns3Logger.logError(name, "Invalid zone file entry: " + line);
					return;
				}
				var dname = DomainName.fromDotString(device, parts[0]);
				int ttl;
				try {
					ttl = Integer.valueOf(parts[1]);
				} catch (NumberFormatException e) {
					Jns3Logger.logError(name, "Invalid TTL value in zone file entry: [" + parts[1]+"]");
					return;
				}
				var cls = parts[2];
				if(!cls.equalsIgnoreCase("IN")) {
					Jns3Logger.logError(name, "Unsupported class in zone file entry: " + line);
					return;
				}
				switch(parts[3].toUpperCase()) {
				case "A":
						if(parts.length < 5) {
							Jns3Logger.logError(name, "Invalid A record in zone file entry: " + line);
							return;
						}
						var ip = new IPAddress(parts[4]);
						var aEntry = new ARecordEntry(dname, ip, ttl);
						zoneEntries.add(aEntry);
						if(LOG_MESSAGES)
							Jns3Logger.logInfo(name, "Loaded A record: " + dname + " -> " + ip + " (TTL: " + ttl + ")");
						break;
				case "NS":
						if(parts.length < 5) {
							Jns3Logger.logError(name, "Invalid NS record in zone file entry: " + line);
							return;
						}
						var ns = DomainName.fromDotString(device, parts[4]);
						var nsEntry = new NameServerEntry(dname, ns, ttl);
						zoneEntries.add(nsEntry);
						if(LOG_MESSAGES)
							Jns3Logger.logInfo(name, "Loaded NS record: " + dname + " -> " + ns );
						break;
				case "CNAME":
					if(parts.length < 5) {
						Jns3Logger.logError(name, "Invalid CNAME record in zone file entry: " + line);
						return;
					}
					var cname = DomainName.fromDotString(device, parts[4]);
					var cnameEntry = new CNameEntry(dname, cname, ttl);
					zoneEntries.add(cnameEntry);
					if(LOG_MESSAGES)
						Jns3Logger.logInfo(name, "Loaded CNAME record: " + dname + " -> " + cname );
					break;
				case "SOA":
					// . 86400  IN  SOA a.root-servers.net. nstld.verisign-grs.com. 2026120902  1800   900 604800 86400
					if(parts.length < 11) {
						Jns3Logger.logError(name, "Invalid SOA record in zone file entry: " + line);
						return;
					}
					var soans = DomainName.fromDotString(device, parts[4]);
					var email = DomainName.fromDotString(device, parts[5]);
					int serial = Integer.valueOf(parts[6]);
					int refresh = Integer.valueOf(parts[7]);
					int retry = Integer.valueOf(parts[8]);
					int expire = Integer.valueOf(parts[9]);
					int minttl = Integer.valueOf(parts[10]);
					var soaEntry = new SOARecordEntry(dname, ttl, soans, email, serial, refresh, retry, expire, minttl);
					zoneEntries.add(soaEntry);
					if(LOG_MESSAGES)
						Jns3Logger.logInfo(name, line);
					break;
					default:
						Jns3Logger.logError(name, "Unsupported record type in zone file entry: " + line);
						return;
				}
			}
		} catch (IOException e) {
			Jns3Logger.logError(name, "Error reading zone file: " + e.getMessage());
		}
	}
	
	/**
	 * Builds a DNS response message based on the provided query message.
	 *
	 * @param qmsg The DNS query message.
	 * @return The constructed DNS response message.
	 */
	DNSMessage buildResponse(DNSMessage qmsg) {
		if(qmsg.getQuestions().size() != 1) {
			Jns3Logger.logError(name, "Only single question queries are supported."+qmsg.toString());
			return buildErrorResponse(qmsg.getId(), qmsg.getQuestions().getFirst(), DNSMessage.RCODE_NOT_IMP);
		}
		var question = qmsg.getQuestions().get(0);
		var responses = getResponses(question);
		if(responses.isEmpty()) {
			Jns3Logger.logWarn(name, "No responses found for " + question.name());
			return buildErrorResponse(qmsg.getId(), question, DNSMessage.RCODE_NO_SUCH_ENTRY);
		}
		if(responses.size() != 1) {
			Jns3Logger.logError(name, "Expected 1 A record for " + question.name() + ", but found " + responses.size());
			return buildErrorResponse(qmsg.getId(), question, DNSMessage.RCODE_NOT_IMP);
		}
		var rsp = responses.get(0);
		
		switch(rsp.type()) {
		case DNSMessage.TYPE_A: {
			var flags = (short) 0x8400; // standard query response, authorative no error

			var msg = DNSMessage.createAResponse(device, qmsg.getId(), flags, question, rsp);
//					rsp.ip(), flags);
			if(LOG_MESSAGES)
				Jns3Logger.logInfo(name, "Building A response for " + question.name());
			return msg;
			}
		case DNSMessage.TYPE_NS: {
			var q2 = new Question(rsp.rname(), DNSMessage.TYPE_A, DNSMessage.CLASS_IN);
			var resp2 = getResponses(q2);
			if(resp2.size() != 1) {
				Jns3Logger.logError(name, "Failed to build A response for NS record: " + question.name());
				return buildErrorResponse(qmsg.getId(), question, DNSMessage.RCODE_NOT_IMP);
			}
			var r2 = resp2.get(0);
			var authorative = isAuthorative(rsp.name());
			var msg = DNSMessage.createNSResponse(device, qmsg.getId(), 
					question, rsp, r2, authorative);
			return msg;
		}
		case DNSMessage.TYPE_CNAME: {
			var q2 = new Question(rsp.rname(), DNSMessage.TYPE_A, DNSMessage.CLASS_IN);
			var resp2 = getResponses(q2);
			if(resp2.size() != 1) {
				Jns3Logger.logError(name, "Failed to build A response for NS record: " + question.name());
				return buildErrorResponse(qmsg.getId(), question, DNSMessage.RCODE_NOT_IMP);
			}
			var r2 = resp2.get(0);
			var msg = DNSMessage.createCnameResponse(device, qmsg.getId(),
					question, rsp, r2);
			if(LOG_MESSAGES)
				Jns3Logger.logInfo(name, "Building CNAME response for " + question.name());
			return msg;
			}
		case DNSMessage.TYPE_SOA: {
			var soa = (ResponseSOA) rsp;
			var q2 = new Question(soa.name(), DNSMessage.TYPE_NS, DNSMessage.CLASS_IN);
			var resp2 = getResponses(q2);
			if(resp2.size() != 1) {
				Jns3Logger.logError(name, "Failed to build A response for NS record: " + question.name());
				return buildErrorResponse(qmsg.getId(), question, DNSMessage.RCODE_NOT_IMP);
			}
			var r2 = resp2.get(0);

			var q3 = new Question(soa.ns(), DNSMessage.TYPE_A, DNSMessage.CLASS_IN);
			var resp3 = getResponses(q3);
			if(resp3.size() != 1) {
				Jns3Logger.logError(name, "Failed to build A response for NS record: " + question.name());
				return buildErrorResponse(qmsg.getId(), question, DNSMessage.RCODE_NOT_IMP);
			}
			var r3 = resp3.get(0);

			var msg = DNSMessage.createSOAResponse(device, qmsg.getId(), question, soa, r2, r3);
			return msg;
		}
		}		
		Jns3Logger.logError(name, "Unsupported query type: " + question.type());
		return buildErrorResponse(qmsg.getId(), question, DNSMessage.RCODE_NOT_IMP);
	}

	DNSMessage buildErrorResponse(short id, Question question, short rcode) {
		var soa = (ResponseSOA) zoneEntries.getFirst().response();
		var msg = DNSMessage.createErrorResponse(device, id, question, rcode, soa);
		return msg;
	}

	List<Response> getResponses(Question question) {
		var qname = question.name();
		List<Response> matchingResponses = new ArrayList<>();
		for(var entry: zoneEntries) {
			if(entry.key().matchTail(qname)) {
				var response = entry.response();
				if(response.type() == question.type()
					|| (response.type() == DNSMessage.TYPE_CNAME
						&& question.type() == DNSMessage.TYPE_A) ) {
					matchingResponses.add(response);
				}
			}
		}
		if(matchingResponses.size() <2) {
			return matchingResponses;
		}
		int maxlen = matchingResponses.stream()
				.mapToInt(r -> r.name().numLabels()).max().orElse(0);
		matchingResponses.removeIf(r -> r.name().numLabels() < maxlen);
		return matchingResponses;
	}

	List<ZoneEntry> getZoneEntries() {
		return zoneEntries;
	}

	/**
	 * Checks if the given domain name is authoritative for this zone.
	 *
	 * @param domainName The domain name to check.
	 * @return true if the domain name is authoritative, false otherwise.
	 */
	boolean isAuthorative(DomainName domainName) {
		return origins.contains(domainName);
	}
}