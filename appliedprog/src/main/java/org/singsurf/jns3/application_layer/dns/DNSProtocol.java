package org.singsurf.jns3.application_layer.dns;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.singsurf.jns3.FileLoader;
import org.singsurf.jns3.GlobalWallClock;
import org.singsurf.jns3.application_layer.dns.DNSMessage.Question;
import org.singsurf.jns3.application_layer.dns.DNSMessage.ResponseIP;
import org.singsurf.jns3.generic_protocol.LowerSocketAdapter;
import org.singsurf.jns3.generic_protocol.Protocol;
import org.singsurf.jns3.generic_protocol.ProtocolReceiver;
import org.singsurf.jns3.generic_protocol.ProtocolVisitor;
import org.singsurf.jns3.generic_protocol.SocketFactory;
import org.singsurf.jns3.hardware.ProtocolDevice;
import org.singsurf.jns3.hardware.RoutingDevice;
import org.singsurf.jns3.network_layer.IPAddress;
import org.singsurf.jns3.network_layer.IPProtocol;
import org.singsurf.jns3.transport_layer.PortAddr;
import org.singsurf.jns3.transport_layer.SocketMessage;
import org.singsurf.jns3.transport_layer.udp.DatagramSocket;
import org.singsurf.jns3.transport_layer.udp.UDPDatagram;

/**
 * Protocol for handling DNS messages over UDP. 
 * This class can act as a client, server, resolver, or name server depending on its type.	
 */
public class DNSProtocol extends Protocol implements 
		LowerSocketAdapter<DatagramSocket,UDPDatagram>, 
		ProtocolReceiver<SocketMessage>,
		GlobalWallClock.TickListener {
	public static final short DNS_PORT = 53;
	/**
	 * Type of DNS server or client.
	 */
	public enum Type {
		CLIENT, SERVER, RESOLVER, NAME_SERVER
	}

	Type type;

	IPAddress rootNameServer;
	ZoneTable zoneTable;
	
	/** The cache of DNS entries, mapping domain names to IP addresses. */
	Map<DomainName, IPAddress> dnsCache = new HashMap<>();
	
	List<DNSMessage> questions = new ArrayList<>();
	List<DNSMessage> responses = new ArrayList<>();

	/**
	 * Maps the ID of a DNS query to the original ID of the query that initiated it.
	 */
	Map<Short, Short> originalId = new HashMap<>();
	/**
	 * Maps the ID of a DNS query to the port and address quartet of the original query.
	 */
	Map<Short, PortAddr> originalAddr = new HashMap<>();

	/**
	 * The socket used to listen for incoming DNS messages.
	 */
	DatagramSocket listenerSocket;
	/**
	 * Maps the ID of a DNS query to the socket used to send it.
	 */
	Map<Short,DatagramSocket> sockets = new HashMap<>();
	SocketFactory<DatagramSocket> factory;
	
	public DNSProtocol(ProtocolDevice device, Type type) {
		super(device.getName() + "-DNS", device);
		this.type = type;
		zoneTable = new ZoneTable(this);
		if(type == Type.CLIENT) {
			GlobalWallClock.getInstance().addTickListener(this);
		}
	}
	
	@Override
	public void setSocketFactory(SocketFactory<DatagramSocket> factory) {
		this.factory = factory;
		if(type == Type.SERVER || type == Type.RESOLVER || type == Type.NAME_SERVER) {
			listenerSocket = factory.createSocket("DHCP Socket", this);
			listenerSocket.bind(IPProtocol.ANY_ADDRESS, DNS_PORT);
		}
	}
	
	/**
	 * Starts the loopkup process for a given domain name. The DNS message is sent to the DNS server.
	 */
	public void lookupIpByName(String domainName) {
		DNSMessage message = DNSMessage.createQuery(this, DNSMessage.TYPE_A, domainName);
		var privPort = device.getUDPProtocol().getNewPrivatePort();

//		UDPDatagram datagram = new UDPDatagram(privPort, DNS_PORT,
//				message.getBytes());
		var sockMsg = new SocketMessage(
				device.getIPAddress(), privPort, 
				device.getDnsServer(), DNS_PORT, 
				message.getBytes());
		
		logSend(message.summary());
		
		var socket = factory.createSocket(name);
		socket.bind(device.getIPAddress(), privPort);
		socket.connect(device.getDnsServer(), DNS_PORT);
		sockets.put(message.getId(), socket);
		socket.send(sockMsg);
	}
	
	@Override
	public void onTick() {
		List<Short> toRemove = new ArrayList<>();
		for(var ent: sockets.entrySet()) {
			var socket = ent.getValue();
			if(!socket.isEmpty()) {
				var datagram = socket.poll();
				if(datagram != null) {
					var dnsMessage = DNSMessage.fromBytes(this,datagram.getContents());
					logRec(dnsMessage.summary());
					processResponse(dnsMessage);
					toRemove.add(ent.getKey());
					responses.add(dnsMessage);
				}
			}
		}
		for(var id: toRemove) {
			var sq = sockets.remove(id);
			sq.close();
		}
	}

	/**
	 * Called by onTick by client when a response is received.
	 * 
	 * @param dnsMessage the DNS response message
	 */
	void processResponse(DNSMessage dnsMessage) {
		var lines = dnsMessage.toString().split("\n");
		for(var line: lines) {
			logInfo(line);
		}
		if(dnsMessage.getResponseCode() == DNSMessage.RCODE_NO_SUCH_ENTRY) {
			logWarn("No such entry: " + dnsMessage.summary());
			return;
		}
		if(dnsMessage.getResponseCode() != DNSMessage.RCODE_NOERROR) {
			logWarn("Received error response: " + dnsMessage.getResponseCode());
			return;
		}
		
		var answers = dnsMessage.getAnswers();
		for(var answer: answers) {
			if(answer.type() == DNSMessage.TYPE_A) {
				var dname = answer.name();
				var ip = ((ResponseIP) answer).ip();
				logInfo("Adding A record for " + dname + ": " + ip);
				dnsCache.put(dname, ip);
			}
		}
		if(dnsMessage.getNumAnswers() == 2) {

			var ans1 = dnsMessage.getAnswers().get(0);
			var ans2 = dnsMessage.getAnswers().get(1);
			if(ans1.type() == DNSMessage.TYPE_CNAME
					&& ans2.type() == DNSMessage.TYPE_A) {
				var dname = ans1.name();
				var cname = ans1.rname();
				var ip = ((ResponseIP) ans2).ip();
				logInfo("Received CNAME record for " + dname + ": " + cname);
				logInfo("Adding A record for " + dname + ": " + ip);
				dnsCache.put(dname, ip);
			}
		}
	}

	/**
	 * Handles an incoming UDP datagram, used by servers.
	 * 
	 * If the message is a response to a query sent by this device call 
	 * {@link #forwardResponse(DNSMessage, short)}.
	 * or {@link #resolveResponse(DNSMessage, short)} for resolvers.
	 * <p>
	 * For a query, check the cache for the answer. 
	 * If found, call {@link #respondFromCache(short, Question, IPAddress)}.
	 * Name servers will call {@link #serveResponse(DNSMessage)} to respond with the answer from the zone file,
	 * resolvers will call {@link #iterateResponse(DNSMessage)} to query the root name server
	 * and forwarders will call {@link #forwardQuery(DNSMessage)} to forward the query to the upstream gateway.
	 */

	@Override
	public void receive(SocketMessage datagram) {
		var dnsMessage = DNSMessage.fromBytes(this,datagram.getContents());
		logRec(dnsMessage.summary());
		logInfo(datagram.getAddressQuartet().toString());

		var id = dnsMessage.getId();
		var sock = sockets.get(id);
		if(sock != null) {
			var origId = originalId.get(id);
			responses.add(dnsMessage);
			if(type == Type.RESOLVER) {
				resolveResponse(dnsMessage, origId);
			} else {
				forwardResponse(dnsMessage, origId);
			}
			sockets.remove(id);
			sock.close();
			return;
		}
		
		var queries = dnsMessage.getQuestions();
		questions.add(dnsMessage);
		originalAddr.put(dnsMessage.getId(), datagram.getSrcPortAddr());

		for(var query: queries) {
			logInfo(query.toString());
			var dname = query.name();
			var ip = dnsCache.get(dname);
			if(ip != null) {
				logInfo("Found IP for " + dname + ": " + ip);
				respondFromCache(dnsMessage.getId(), query, ip);
			} else {
				if(type == Type.RESOLVER) {
					iterateResponse(dnsMessage);
				} else if(type == Type.NAME_SERVER) {
					serveResponse(dnsMessage);
				} else {
					forwardQuery(dnsMessage);
				}
			}
		}
	}

	/**
	 * Serves a response to a query from the zone file.
	 * 
	 * @param qmsg the query message
	 */
	void serveResponse(DNSMessage qmsg) {
		var rmsg = zoneTable.buildResponse(qmsg);
		logInfo("Serving response for " + qmsg.getQuestions().get(0).name());

		var portAddr = originalAddr.get(qmsg.getId());
//		var pseudo = new UDPDatagram.PseudoHeader(
//				device.getIPAddress(), portAddr.ip(), 
//				UDPProtocol.UDP_PROTOCOL , (short) 0);
//		UDPDatagram datagram = new UDPDatagram(
//				DNS_PORT, portAddr.port(), 
//				rmsg.getBytes(), pseudo);

		var sockMsg = new SocketMessage(
				device.getIPAddress(), DNS_PORT, 
				portAddr.ip(), portAddr.port(), 
				rmsg.getBytes());

		logSend(rmsg.summary());
		listenerSocket.send(sockMsg);
	}

	/**
	 * Respond to query with address from the cache.
	 * 
	 * @param id the ID of the query
	 * @param question the question from the query
	 * @param foundIP the IP address to respond with
	 */
	void respondFromCache(short id, Question question, IPAddress foundIP) {
		DNSMessage message = DNSMessage.createAResponse(this, id, 
				(short) 0x8180, question, foundIP);
		var portAddr = originalAddr.get(id);
//		var pseudo = new UDPDatagram.PseudoHeader(
//				device.getIPAddress(), portAddr.ip(), 
//				UDPProtocol.UDP_PROTOCOL , (short) 0);
//		var datagram = new UDPDatagram(DNS_PORT, portAddr.port(), 
//				message.getBytes(), pseudo);
		var sockMsg = new SocketMessage(
				device.getIPAddress(), DNS_PORT, 
				portAddr.ip(), portAddr.port(), 
				message.getBytes());

		logSend(message.summary());
		listenerSocket.send(sockMsg);
	}

	/**
	 * Forwards a response to the original sender of the query.
	 * 
	 * @param message the DNS response message
	 * @param origId the original ID of the query
	 */
	void forwardResponse(DNSMessage message, short origId) {
		var portAddr = originalAddr.get(origId);
//		var pseudo = new UDPDatagram.PseudoHeader(
//				device.getIPAddress(), portAddr.ip(), 
//				UDPProtocol.UDP_PROTOCOL , (short) 0);
//		var datagram = new UDPDatagram(
//				DNS_PORT, portAddr.port(),
//				message.getBytes(), pseudo);

		var sockMsg = new SocketMessage(
				device.getIPAddress(), DNS_PORT, 
				portAddr.ip(), portAddr.port(), 
				message.getBytes());
		logSend(message.summary());
		listenerSocket.send(sockMsg);
	}

	/**
	 * Forwards a query to the upstream gateway.
	 * @param message the DNS query message
	 */
	void forwardQuery(DNSMessage message) {
		originalId.put(message.getId(), message.getId());

		var upstreamGateway = ((RoutingDevice)device).getUpstreamGateway();
		sendWithNewSocket(message, upstreamGateway);		
	}

	/**
	 * Start the recursion process with a query to the root name server.
	 * 
	 * @param message the DNS query message
	 */
	void iterateResponse(DNSMessage message) {
		if(message.getQuestions().size() != 1) {
			logError("Only single question queries are supported."+message.toString());
			return;
		}
		// First query the root name server for the IP of the domain
		var question = message.getQuestions().get(0);
		var qname = question.name();
		logInfo("Iterating for " + qname);
		
		var resps = responses.stream()
				.filter(msg -> msg.getAuthorities().stream()
						.anyMatch(ans -> ans.name().matchTail(qname)))
						.toList();
		for(var resp: resps) {
			logInfo("Found authority for " + qname + ": " + resp.summary());
		}
		if(!resps.isEmpty()) {
			int maxLen = resps.stream()
					.mapToInt(msg -> msg.getAuthorities().stream()
							.mapToInt(ans -> ans.name().numLabels())
							.max().orElse(0))
					.max().orElse(0);
			var bestResp = resps.stream()
					.filter(msg -> msg.getAuthorities().stream()
							.anyMatch(ans -> ans.name().numLabels() == maxLen))
					.findFirst().orElse(null);
			var qtype = bestResp.isAuthoritative() 
					? DNSMessage.TYPE_A
					: DNSMessage.TYPE_NS;

			var qmsg = DNSMessage.createQuery(this, qtype, qname);
			originalId.put(qmsg.getId(), message.getId());
			var nsip = bestResp.getAdditionals().get(0).ip();
			sendWithNewSocket(qmsg, nsip);
			return;			
		}
		// not found in cache, query the root name server
		var qmsg = DNSMessage.createQuery(this, DNSMessage.TYPE_NS, qname );
		originalId.put(qmsg.getId(), message.getId());
		sendWithNewSocket(qmsg, rootNameServer);		
	}

	/**
	 * Called by {@link #receive(UDPDatagram)} when a response is received to a query sent by this device.
	 * 
	 * @param rmsg the DNS response message
	 * @param origId the original ID of the query
	 */
	void resolveResponse(DNSMessage rmsg, short origId) {
		logInfo("Resolving response for " + rmsg.getQuestions().get(0).name());
		var lines = rmsg.toString().split("\n");
		for(var line: lines) {
			logInfo(line);
		}
		var nQst = rmsg.getNumQuestions();
		var nAns = rmsg.getNumAnswers();
		var nAut = rmsg.getNumAuthorities();
		var nAdd = rmsg.getNumAdditionals();
		
		// A nameserver response with an A record in the answer section
		if(nQst == 1 && nAns == 0 && nAut == 1 && nAdd == 1) {
			var qname = rmsg.getQuestions().get(0).name();
			var qtype = rmsg.isAuthoritative() 
					? DNSMessage.TYPE_A
					: DNSMessage.TYPE_NS;
			// Response with Auth NS and Additional A record
			var qmsg = DNSMessage.createQuery(this, qtype, qname );
			originalId.put(qmsg.getId(), origId);
			var nsip = rmsg.getAdditionals().get(0).ip();
			sendWithNewSocket(qmsg, nsip);
			return;
		}
		// an A response
		if(nQst == 1 && nAns == 1 && nAut == 0 && nAdd == 0) {
			var ans = rmsg.getAnswers().get(0);
			if(ans.type() == DNSMessage.TYPE_A) {
				var msg = DNSMessage.createAResponse(this, origId, ans.name(), ((ResponseIP) ans).ip(), rmsg.getFlags());
				forwardResponse(msg, origId);
				return;
			}
		}
		// a CNAME response with an A record in the answer section
		if(nQst == 1 && nAns == 2 && nAut == 0 && nAdd == 0) {
			var ans1 = rmsg.getAnswers().get(0);
			var ans2 = rmsg.getAnswers().get(1);
			if(ans1.type() == DNSMessage.TYPE_CNAME
					&& ans2.type() == DNSMessage.TYPE_A) {
				var msg = DNSMessage.createCnameResponse(this, origId,
						rmsg.getQuestions().get(0), ans1, ans2);
				forwardResponse(msg, origId);
				return;
			}
		}
		if(nQst == 1 && nAns == 0 && nAut == 1 && nAdd == 0) {
			var rcode = rmsg.getResponseCode();
			var auth = rmsg.getAuthorities().get(0);
			var msg = DNSMessage.createErrorResponse(this, origId,
					rmsg.getQuestions().get(0), rcode, auth);
			forwardResponse(msg, origId);
			return;
		}
		logError("Unsupported response format: " + rmsg.summary());
	}
	
	/**
	 * Sends a DNS message to the given destination using a new socket.
	 * 
	 * @param message the DNS message to send
	 * @param destIP the destination IP address
	 */
	private void sendWithNewSocket(DNSMessage message, IPAddress destIP) {
		var srcIP = ((RoutingDevice)device).getPublicIP();
		var privPort = device.getUDPProtocol().getNewPrivatePort();

//		var pseudo = new UDPDatagram.PseudoHeader(
//				srcIP, destIP, 
//				UDPProtocol.UDP_PROTOCOL , (short) 0);
//		UDPDatagram datagram = new UDPDatagram(privPort, DNS_PORT, 
//				message.getBytes(), pseudo);

		var sockMsg = new SocketMessage(
				srcIP, privPort, 
				destIP, DNS_PORT, 
				message.getBytes());

		var socket = factory.createSocket(name, this);
		socket.bind(srcIP, privPort);
		socket.connect(destIP, DNS_PORT);
		sockets.put(message.getId(), socket);
		logSend(message.summary());
		logInfo(socket.getAddressQuartet().toString());
		socket.send(sockMsg);
	}

	public IPAddress getCacheAddressByName(String key) {
		return dnsCache.get(DomainName.fromString(this, key));
	}

	public IPAddress getCacheAddressByName(DomainName domain) {
		return dnsCache.get(domain);
	}

	public void addEntry(String key, String string) {
		dnsCache.put(DomainName.fromString(this,key), new IPAddress(string));
	}
	
	@Override
	public <R> R accept(ProtocolVisitor<R> visitor, UDPDatagram container) {
		if(container.getDestinationPort() != DNS_PORT && container.getSourcePort() != DNS_PORT) {
			return null;
		}
		var dnsMessage = DNSMessage.fromBytes(this,container.getContents());
		return visitor.visit(this, dnsMessage);
	}

	public void setPageLoader(FileLoader pageLoader) {
		this.zoneTable.pageLoader = pageLoader;
	}

	public void parseZoneFile(String string) {
		zoneTable.parseZoneFile(string);
	}

	public void setRootNameServer(IPAddress ipAddress) {
		this.rootNameServer = ipAddress;
	}

	public List<DNSMessage> getResponsesFor(DomainName domain) {
		return responses.stream()
				.filter(msg -> msg.getQuestions().stream()
						.anyMatch(ans -> ans.name().matchTail(domain)))
						.toList();
	}
}
