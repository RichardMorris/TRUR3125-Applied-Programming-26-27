package org.singsurf.jns3.application_layer.dns;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.singsurf.jns3.FileLoader;
import org.singsurf.jns3.Jns3Logger;
import org.singsurf.jns3.application_layer.dns.DNSMessage.Question;
import org.singsurf.jns3.application_layer.dns.DNSMessage.Response;
import org.singsurf.jns3.application_layer.dns.DNSMessage.ResponseIP;
import org.singsurf.jns3.application_layer.dns.DNSMessage.ResponseName;
import org.singsurf.jns3.application_layer.dns.DNSMessage.ResponseSOA;
import org.singsurf.jns3.generic_protocol.LowerSocketAdapter;
import org.singsurf.jns3.generic_protocol.Protocol;
import org.singsurf.jns3.generic_protocol.ProtocolReceiver;
import org.singsurf.jns3.generic_protocol.ProtocolVisitor;
import org.singsurf.jns3.generic_protocol.SocketFactory;
import org.singsurf.jns3.generic_protocol.visitors.ToStringVisitor;
import org.singsurf.jns3.hardware.GlobalWallClock;
import org.singsurf.jns3.hardware.ProtocolDevice;
import org.singsurf.jns3.hardware.RoutingDevice;
import org.singsurf.jns3.network_layer.IPAddress;
import org.singsurf.jns3.network_layer.IPProtocol;
import org.singsurf.jns3.transport_layer.AddressQuartet;
import org.singsurf.jns3.transport_layer.udp.DatagramSocket;
import org.singsurf.jns3.transport_layer.udp.UDPDatagram;
import org.singsurf.jns3.transport_layer.udp.UDPProtocol;

public class DNSProtocol implements LowerSocketAdapter<UDPDatagram>, Protocol, ProtocolReceiver<UDPDatagram>, GlobalWallClock.TickListener {
	public static final short DNS_PORT = 53;
	
	public enum Type {
		CLIENT, SERVER, RESOLVER, NAME_SERVER
	}
	
	public record SockQuartet(DatagramSocket socket, AddressQuartet quartet) {}

	public interface ZoneEntry {
		DomainName key();
		Response response();
	}
	public record NameServerEntry(DomainName host, DomainName ns,	int ttl) 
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

	public record SOARecordEntry(DomainName host, int ttl, DomainName ns, DomainName email,
	int serial, int refresh, int retry, int expire, int minttl) implements ZoneEntry {
		@Override
		public DomainName key() {
			return host;
		}

//		public record ResponseSOA(DomainName name, int ttl, DomainName ns, DomainName email,
//				int serial, int refresh, int retry, int expire, int minttl) implements Response {

		@Override
		public Response response() {
			return new ResponseSOA(host, ttl, ns, email,
					serial, refresh, retry, expire, minttl);
		}
	}

	Type type;
	String name;
	ProtocolDevice device;

	List<DomainName> origins = new ArrayList<>();
	
	FileLoader pageLoader;

	public FileLoader getPageLoader() {
		return pageLoader;
	}

	public void setPageLoader(FileLoader pageLoader) {
		this.pageLoader = pageLoader;
	}

	Map<DomainName, IPAddress> dnsCache = new HashMap<>();

	List<ZoneEntry> zoneEntries = new ArrayList<>();
	
	//	List<NameServerEntry> nameServers;
	
//	NameServerEntry rootNameServer = new NameServerEntry(DomainName.emptyName(),
//			DomainName.fromString(device,"a.root-servers.net"), 
//			new IPAddress("198.41.0.4"), 172800);
	
	private SocketFactory<UDPDatagram> factory;

	Map<Short,SockQuartet> sockets = new HashMap<>();
	DatagramSocket multicast_socket;
	ToStringVisitor toStringVisitor;
	List<DNSMessage> responses = new ArrayList<>();
	
	public DNSProtocol(ProtocolDevice device, Type type) {
		this.device = device;
		this.type = type;
		this.name = device.getName() + "-DNS";
		toStringVisitor = new ToStringVisitor(device);
		if(type == Type.CLIENT) {
			GlobalWallClock.getInstance().addTickListener(this);
		}
	}
	
	@Override
	public void setSocketFactory(SocketFactory<UDPDatagram> factory) {
		this.factory = factory;
		if(type == Type.SERVER) {
			multicast_socket = (DatagramSocket) factory.createSocket("DHCP Socket", this);
			multicast_socket.bind(IPProtocol.ANY_ADDRESS, DNS_PORT);
		}
	}
	
	public void loopup(String domainName) {
		DNSMessage message = DNSMessage.createAQuery(device, domainName);
		var privPort = device.getUDPProtocol().getNewPrivatePort();
		UDPDatagram datagram = new UDPDatagram(
				privPort,
				DNS_PORT, message.getBytes());
		Jns3Logger.logSend(name, message.toHeaderString());
		var socket = (DatagramSocket) factory.createSocket(name);
		socket.bind(device.getIPAddress(), privPort);
		socket.connect(device.getDnsServer(), DNS_PORT);
		sockets.put(message.getId(),new SockQuartet(socket,socket.getAddressQuartet()));
		socket.send(datagram);

	}



	@Override
	public void receive(UDPDatagram container) {
		var dnsMessage = DNSMessage.fromBytes(device,container.getContents());
		var quartet = container.getAddressQuartet();
		Jns3Logger.logRec(name, dnsMessage.toHeaderString());
		Jns3Logger.logInfo(name,quartet.toString());
		var id = dnsMessage.getId();
		var sockQ = sockets.get(id);
		if(sockQ != null) {
			forwardResponse(dnsMessage, sockQ);
			return;
		}
		var queries = dnsMessage.getQuestions();
		for(var query: queries) {
			Jns3Logger.logInfo(name, query.toString());
			var dname = query.name();
			var ip = dnsCache.get(dname);
			if(ip != null) {
				Jns3Logger.logInfo(name, "Found IP for " + dname + ": " + ip);
				respondToQuery(dname, ip, quartet, dnsMessage.getId());
			} else {
				Jns3Logger.logInfo(name, "No IP found for " + dname);
				forwardQuery(quartet, dnsMessage);
			}
		}
			
	}



	void respondToQuery(DomainName dname, IPAddress ip, AddressQuartet quartet, int id) {
		DNSMessage message = DNSMessage.createAResponse(device, dname, ip, id, false);
		
		var pseudo = new UDPDatagram.PseudoHeader(device.getIPAddress(), 
				quartet.localIP(), UDPProtocol.UDP_PROTOCOL , (short) 0);
		UDPDatagram datagram = new UDPDatagram(
				DNS_PORT, quartet.localPort(), message.getBytes(), pseudo);

		responses.add(message);
		Jns3Logger.logSend(name, datagram.toExtenedHeaderString());
		multicast_socket.send(datagram);
	}

	void forwardResponse(DNSMessage message, SockQuartet sockQ) {
		var quartet = sockQ.quartet();
		var pseudo = new UDPDatagram.PseudoHeader(device.getIPAddress(), 
				quartet.localIP(), UDPProtocol.UDP_PROTOCOL , (short) 0);
		UDPDatagram datagram = new UDPDatagram(
				DNS_PORT, quartet.localPort(), message.getBytes(), pseudo);

		responses.add(message);
		Jns3Logger.logSend(name, datagram.toExtenedHeaderString());
		multicast_socket.send(datagram);
	}

	void forwardQuery(AddressQuartet quartet, DNSMessage message) {
		var socket = (DatagramSocket) factory.createSocket(name, this);
		var privPort = device.getUDPProtocol().getNewPrivatePort();
		var publicIP = ((RoutingDevice)device).getPublicIP();
		var upstreamGateway = ((RoutingDevice)device).getUpstreamGateway();

		
		var pseudo = new UDPDatagram.PseudoHeader(publicIP, upstreamGateway, UDPProtocol.UDP_PROTOCOL , (short) 0);
		UDPDatagram datagram = new UDPDatagram(
				privPort,
				DNS_PORT, message.getBytes(), pseudo);

		socket.bind(publicIP, privPort);
		socket.connect(upstreamGateway, DNS_PORT);
		sockets.put(message.getId(),new SockQuartet(socket, quartet));
		socket.send(datagram);
		
	}

	public IPAddress getAddressByName(String key) {
		return dnsCache.get(DomainName.fromString(device, key));
	}


	public IPAddress addEntry(String key, IPAddress value) {
		return dnsCache.put(DomainName.fromString(device,key), value);
	}


	public void addEntry(String key, String string) {
		dnsCache.put(DomainName.fromString(device,key), new IPAddress(string));
	}
	
	@Override
	public <R> R accept(ProtocolVisitor<R> visitor, UDPDatagram container) {
		if(container.getDestinationPort() != DNS_PORT && container.getSourcePort() != DNS_PORT) {
			return null;
		}
		var dnsMessage = DNSMessage.fromBytes(device,container.getContents());
		return visitor.visit(this, dnsMessage);
	}

	@Override
	public String getName() {
		return name;
	}

	@Override
	public void onTick() {
		for(var sockQ: sockets.values()) {
			var socket = sockQ.socket();
			if(!socket.isEmpty()) {
				var datagram = socket.poll();
				var dnsMessage = DNSMessage.fromBytes(device,datagram.getContents());

				if(datagram != null) {
					Jns3Logger.logRec(name, dnsMessage.toHeaderString());
					processResponse(dnsMessage);
				}
			}
		}

		
	}

	void processResponse(DNSMessage dnsMessage) {

		var answers = dnsMessage.getAnswers();
		for(var answer: answers) {
			if(answer.type() == DNSMessage.TYPE_A) {
				var dname = answer.name();
				var ip = ((ResponseIP) answer).ip();
				Jns3Logger.logInfo(name, "Received A record for " + dname + ": " + ip);
				dnsCache.put(dname, ip);
			}
		}		
	}

	public void parseZoneFile(String name) {
		InputStream is = pageLoader.loadFile(name);
		try(var in = new BufferedReader(new InputStreamReader(is)) ) {
			String line;
			while((line = in.readLine()) != null) {
				line = line.trim();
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
					Jns3Logger.logIgn(name, line);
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
	
	List<Response> getResponses(Question question) {
		var qname = question.name();
		List<Response> matchingResponses = new ArrayList<>();
		for(var entry: zoneEntries) {

//			boolean matches = question.type() == DNSMessage.TYPE_NS
//			boolean matches = isAuthorative(entry.key())
//					? entry.key().equals(qname)
//					: entry.key().matchTail(qname);
			boolean matches = entry.key().matchTail(qname);
			
			if(matches) {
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

	public List<ZoneEntry> getZoneEntries() {
		return zoneEntries;
	}

	public DNSMessage buildResponse(DNSMessage qmsg) {
		if(qmsg.getQuestions().size() != 1) {
			Jns3Logger.logError(name, "Only single question queries are supported."+qmsg.toString());
			return null;
//			return DNSMessage.createErrorResponse(device, qmesg.getId(), DNSMessage.RCODE_NOT_IMPLEMENTED);
		}
		var question = qmsg.getQuestions().get(0);
		var responses = getResponses(question);
		if(responses.size() != 1) {
			Jns3Logger.logError(name, "Expected 1 A record for " + question.name() + ", but found " + responses.size());
		}
		var rsp = responses.get(0);
		
		switch(rsp.type()) {
		case DNSMessage.TYPE_A: {
			var authorative = isAuthorative(rsp.name());
			var msg = DNSMessage.createAResponse(device, 
					question.name(), rsp.ip(), 
					qmsg.getId(), authorative);
			Jns3Logger.logInfo(name, "Building A response for " + question.name());
			return msg;
			}
		case DNSMessage.TYPE_NS: {
			var q2 = new Question(rsp.rname(), DNSMessage.TYPE_A, DNSMessage.CLASS_IN);
			var resp2 = getResponses(q2);
			if(resp2.size() != 1) {
				Jns3Logger.logError(name, "Failed to build A response for NS record: " + question.name());
				return null;
			}
			var r2 = resp2.get(0);
			var authorative = isAuthorative(rsp.name());
			var msg = DNSMessage.createNSResponse(device, question.name(), 
					rsp.name(), rsp.rname(), r2.ip(), qmsg.getId(), r2.ttl(), authorative);
			return msg;
		}
		case DNSMessage.TYPE_CNAME: {
//			var authorative = isAuthorative(rsp.name());
			var msg = DNSMessage.createCnameResponse(device, qmsg.getId(),
					question.name(), question.type(), rsp.rname(), 
					rsp.ttl());
			Jns3Logger.logInfo(name, "Building A response for " + question.name());
			return msg;
			}
		case DNSMessage.TYPE_SOA: {
			var soa = (ResponseSOA) rsp;
			var q2 = new Question(soa.name(), DNSMessage.TYPE_NS, DNSMessage.CLASS_IN);
			var resp2 = getResponses(q2);
			if(resp2.size() != 1) {
				Jns3Logger.logError(name, "Failed to build A response for NS record: " + question.name());
				return null;
			}
			var r2 = resp2.get(0);

			var q3 = new Question(soa.ns(), DNSMessage.TYPE_A, DNSMessage.CLASS_IN);
			var resp3 = getResponses(q3);
			if(resp3.size() != 1) {
				Jns3Logger.logError(name, "Failed to build A response for NS record: " + question.name());
				return null;
			}
			var r3 = resp3.get(0);

			var msg = DNSMessage.createSOAResponse(device, question.name(), qmsg.getId(),
					soa.ttl(),
					soa.ns(), r3.ip(), r2.ttl(),
					soa.email(), 
					soa.serial(), soa.refresh(), soa.retry(), soa.expire(), soa.minttl());
			return msg;
		}
		}		
		Jns3Logger.logError(name, "Unsupported query type: " + question.type());
		return null;
	}

	public boolean isAuthorative(DomainName domainName) {
		return origins.contains(domainName);
//		return origin != null && origin.equals(domainName);
	}

	
}
