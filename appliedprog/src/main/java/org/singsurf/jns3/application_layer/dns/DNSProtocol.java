package org.singsurf.jns3.application_layer.dns;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.singsurf.jns3.FileLoader;
import org.singsurf.jns3.GlobalWallClock;
import org.singsurf.jns3.Jns3Logger;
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
import org.singsurf.jns3.transport_layer.udp.DatagramSocket;
import org.singsurf.jns3.transport_layer.udp.UDPDatagram;
import org.singsurf.jns3.transport_layer.udp.UDPProtocol;

/**
 * Protocol for handling DNS messages over UDP. 
 * This class can act as a client, server, resolver, or name server depending on its type.	
 */
public class DNSProtocol implements LowerSocketAdapter<UDPDatagram>, Protocol, ProtocolReceiver<UDPDatagram>, GlobalWallClock.TickListener {
	public static final short DNS_PORT = 53;
	/**
	 * Type of DNS server or client.
	 */
	public enum Type {
		CLIENT, SERVER, RESOLVER, NAME_SERVER
	}
	/**
	 * Represents a socket and the 
	 * address quartet for DNS communication.
	 */
	record SockQuartet(DatagramSocket socket, PortAddr portAdd) {}

	Type type;
	String name;
	ProtocolDevice device;

	IPAddress rootNameServer;
	ZoneTable zoneTable;
	
	Map<DomainName, IPAddress> dnsCache = new HashMap<>();
	
	List<DNSMessage> questions = new ArrayList<>();
	List<DNSMessage> responses = new ArrayList<>();
	Map<Short, Short> pendingQueries = new HashMap<>();


	DatagramSocket listenerSocket;
	Map<Short,SockQuartet> sockets = new HashMap<>();
	SocketFactory<UDPDatagram> factory;
	
	public DNSProtocol(ProtocolDevice device, Type type) {
		this.device = device;
		this.type = type;
		this.name = device.getName() + "-DNS";
		zoneTable = new ZoneTable(device, name);
		if(type == Type.CLIENT) {
			GlobalWallClock.getInstance().addTickListener(this);
		}
	}
	
	@Override
	public void setSocketFactory(SocketFactory<UDPDatagram> factory) {
		this.factory = factory;
		if(type == Type.SERVER || type == Type.RESOLVER || type == Type.NAME_SERVER) {
			listenerSocket = (DatagramSocket) factory.createSocket("DHCP Socket", this);
			listenerSocket.bind(IPProtocol.ANY_ADDRESS, DNS_PORT);
		}
	}
	
	/**
	 * Starts the loopkup process for a given domain name. The DNS message is sent to the DNS server.
	 */
	public void lookupIpByName(String domainName) {
		DNSMessage message = DNSMessage.createQuery(device, DNSMessage.TYPE_A, domainName);
		var privPort = device.getUDPProtocol().getNewPrivatePort();

		UDPDatagram datagram = new UDPDatagram(privPort, DNS_PORT,
				message.getBytes());
		Jns3Logger.logSend(name, message.summary());
		
		var socket = (DatagramSocket) factory.createSocket(name);
		socket.bind(device.getIPAddress(), privPort);
		socket.connect(device.getDnsServer(), DNS_PORT);
		var sockQ = new SockQuartet(socket,socket.getLocalPortAddr());
		sockets.put(message.getId(),sockQ);
		socket.send(datagram);
	}
	
	@Override
	public void onTick() {
		List<Short> toRemove = new ArrayList<>();
		for(var ent: sockets.entrySet()) {
			var socket = ent.getValue().socket();
			if(!socket.isEmpty()) {
				var datagram = socket.poll();
				if(datagram != null) {
					var dnsMessage = DNSMessage.fromBytes(device,datagram.getContents());
					Jns3Logger.logRec(name, dnsMessage.summary());
					processResponse(dnsMessage);
					toRemove.add(ent.getKey());
					responses.add(dnsMessage);
				}
			}
		}
		for(var id: toRemove) {
			var sq = sockets.remove(id);
			sq.socket().close();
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
			Jns3Logger.logInfo(name, line);
		}
		if(dnsMessage.getResponseCode() == DNSMessage.RCODE_NO_SUCH_ENTRY) {
			Jns3Logger.logWarn(name, "No such entry: " + dnsMessage.summary());
			return;
		}
		if(dnsMessage.getResponseCode() != DNSMessage.RCODE_NOERROR) {
			Jns3Logger.logWarn(name, "Received error response: " + dnsMessage.getResponseCode());
			return;
		}
		
		var answers = dnsMessage.getAnswers();
		for(var answer: answers) {
			if(answer.type() == DNSMessage.TYPE_A) {
				var dname = answer.name();
				var ip = ((ResponseIP) answer).ip();
				Jns3Logger.logInfo(name, "Adding A record for " + dname + ": " + ip);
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
				Jns3Logger.logInfo(name, "Received CNAME record for " + dname + ": " + cname);
				Jns3Logger.logInfo(name, "Adding A record for " + dname + ": " + ip);
				dnsCache.put(dname, ip);
			}
		}
	}

	/**
	 * Handles an incoming UDP datagram, used by servers.
	 * 
	 * If the message is a response to a query sent by this device call {@link #forwardResponse(DNSMessage, PortAddr)}.
	 * or {@link #resolveResponse(DNSMessage, PortAddr)} for resolvers.
	 * <p>
	 * For a query, check the cache for the answer. 
	 * If found, call {@link #respondFromCache(short, Question, IPAddress, PortAddr)}.
	 * Name servers will call {@link #serveResponse(DNSMessage, PortAddr)} to respond with the answer from the zone file,
	 * resolvers will call {@link #iterateResponse(DNSMessage, PortAddr)} to query the root name server
	 * and forwarders will call {@link #forwardQuery(DNSMessage, PortAddr)} to forward the query to the upstream gateway.
	 */

	@Override
	public void receive(UDPDatagram datagram) {
		var dnsMessage = DNSMessage.fromBytes(device,datagram.getContents());
		Jns3Logger.logRec(name, dnsMessage.summary());
		Jns3Logger.logInfo(name, datagram.getAddressQuartet().toString());

		var id = dnsMessage.getId();
		var sockQ = sockets.get(id);
		if(sockQ != null) {
			responses.add(dnsMessage);
			if(type == Type.RESOLVER) {
				resolveResponse(dnsMessage, sockQ.portAdd());
			} else {
				forwardResponse(dnsMessage, sockQ.portAdd());
			}
			sockets.remove(id);
			sockQ.socket().close();
			return;
		}
		
		var queries = dnsMessage.getQuestions();
		questions.add(dnsMessage);
		var portAddr = datagram.getSourcePortAddr();

		for(var query: queries) {
			Jns3Logger.logInfo(name, query.toString());
			var dname = query.name();
			var ip = dnsCache.get(dname);
			if(ip != null) {
				Jns3Logger.logInfo(name, "Found IP for " + dname + ": " + ip);
				respondFromCache(dnsMessage.getId(), query, ip, portAddr);
			} else {
				if(type == Type.RESOLVER) {
					iterateResponse(dnsMessage, portAddr);
				} else if(type == Type.NAME_SERVER) {
					serveResponse(dnsMessage, portAddr);
				} else {
					forwardQuery(dnsMessage, portAddr);
				}
			}
		}
	}

	/**
	 * Serves a response to a query from the zone file.
	 * 
	 * @param qmsg the query message
	 * @param portAddr the address quartet of the sender
	 */
	void serveResponse(DNSMessage qmsg, PortAddr portAddr) {
		var rmsg = zoneTable.buildResponse(qmsg);
		Jns3Logger.logInfo(name, "Serving response for " + qmsg.getQuestions().get(0).name());

		var pseudo = new UDPDatagram.PseudoHeader(device.getIPAddress(), 
				portAddr.ip(), UDPProtocol.UDP_PROTOCOL , (short) 0);
		UDPDatagram datagram = new UDPDatagram(
				DNS_PORT, portAddr.port(), rmsg.getBytes(), pseudo);

		Jns3Logger.logSend(name, rmsg.summary());
		listenerSocket.send(datagram);
	
	}

	/**
	 * Respond to query with address from the cache.
	 * 
	 * @param id the ID of the query
	 * @param question the question from the query
	 * @param foundIP the IP address to respond with
	 * @param portAddr the port and address quartet of original query
	 */
	void respondFromCache(short id, Question question, IPAddress foundIP, PortAddr portAddr) {
		DNSMessage message = DNSMessage.createAResponse(device, id, 
				(short) 0x8180, question, foundIP);
		
		var pseudo = new UDPDatagram.PseudoHeader(
				device.getIPAddress(), portAddr.ip(), 
				UDPProtocol.UDP_PROTOCOL , (short) 0);
		var datagram = new UDPDatagram(DNS_PORT, portAddr.port(), 
				message.getBytes(), pseudo);

		Jns3Logger.logSend(name, message.summary());
		listenerSocket.send(datagram);
	}

	/**
	 * Forwards a response to the original sender of the query.
	 * 
	 * @param message the DNS response message
	 * @param portAddr the port and address to send the response to
	 */
	void forwardResponse(DNSMessage message, PortAddr portAddr) {
		var pseudo = new UDPDatagram.PseudoHeader(
				device.getIPAddress(), portAddr.ip(), 
				UDPProtocol.UDP_PROTOCOL , (short) 0);
		var datagram = new UDPDatagram(
				DNS_PORT, portAddr.port(),
				message.getBytes(), pseudo);

		Jns3Logger.logSend(name, message.summary());
		listenerSocket.send(datagram);
	}

	/**
	 * Forwards a query to the upstream gateway.
	 * @param message the DNS query message
	 * @param portAddr the port and address quartet of original query
	 */
	void forwardQuery(DNSMessage message, PortAddr portAddr) {
		var upstreamGateway = ((RoutingDevice)device).getUpstreamGateway();
		sendWithNewSocket(message, upstreamGateway, portAddr);		
	}

	/**
	 * Start the recursion process with a query to the root name server.
	 * 
	 * @param message the DNS query message
	 * @param portAddr the port and address quartet of original query
	 */
	void iterateResponse(DNSMessage message, PortAddr portAddr) {
		if(message.getQuestions().size() != 1) {
			Jns3Logger.logError(name, "Only single question queries are supported."+message.toString());
			return;
		}
		// First query the root name server for the IP of the domain
		var question = message.getQuestions().get(0);
		var qname = question.name();
		Jns3Logger.logInfo(name, "Iterating for " + qname);
		
		var resps = responses.stream()
				.filter(msg -> msg.getAuthorities().stream()
						.anyMatch(ans -> ans.name().matchTail(qname)))
						.toList();
		for(var resp: resps) {
			Jns3Logger.logInfo(name, "Found authority for " + qname + ": " + resp.summary());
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

			var qmsg = DNSMessage.createQuery(device, qtype, qname );
			pendingQueries.put(qmsg.getId(), message.getId());
			var nsip = bestResp.getAdditionals().get(0).ip();
			sendWithNewSocket(qmsg, nsip, portAddr);
			return;			
		}
		
		var qmsg = DNSMessage.createQuery(device, DNSMessage.TYPE_NS, qname );
		pendingQueries.put(qmsg.getId(), message.getId());
		sendWithNewSocket(qmsg, rootNameServer, portAddr);		
	}

	/**
	 * Called by {@link #receive(UDPDatagram)} when a response is received to a query sent by this device.
	 * 
	 * @param rmsg the DNS response message
	 * @param portAddr the port and address quartet of original query
	 */
	void resolveResponse(DNSMessage rmsg, PortAddr portAddr) {
		Jns3Logger.logInfo(name, "Resolving response for " + rmsg.getQuestions().get(0).name());
		var lines = rmsg.toString().split("\n");
		for(var line: lines) {
			Jns3Logger.logInfo(name, line);
		}
		var nQst = rmsg.getNumQuestions();
		var nAns = rmsg.getNumAnswers();
		var nAut = rmsg.getNumAuthorities();
		var nAdd = rmsg.getNumAdditionals();
		
		if(nQst == 1 && nAns == 0 && nAut == 1 && nAdd == 1) {
			var qname = rmsg.getQuestions().get(0).name();
			var qtype = rmsg.isAuthoritative() 
					? DNSMessage.TYPE_A
					: DNSMessage.TYPE_NS;
			// Response with Auth NS and Additional A record
			var qmsg = DNSMessage.createQuery(device, qtype, qname );
			pendingQueries.put(qmsg.getId(), rmsg.getId());
			var nsip = rmsg.getAdditionals().get(0).ip();
			sendWithNewSocket(qmsg, nsip, portAddr);
			return;
		}
		if(nQst == 1 && nAns == 1 && nAut == 0 && nAdd == 0) {
			var ans = rmsg.getAnswers().get(0);
			if(ans.type() == DNSMessage.TYPE_A) {
				var origId = getOriginator(rmsg.getId());
				var msg = DNSMessage.createAResponse(device, origId, ans.name(), ((ResponseIP) ans).ip(), rmsg.getFlags());
				forwardResponse(msg, portAddr);
				return;
			}
		}
		if(nQst == 1 && nAns == 2 && nAut == 0 && nAdd == 0) {
			var ans1 = rmsg.getAnswers().get(0);
			var ans2 = rmsg.getAnswers().get(1);
			if(ans1.type() == DNSMessage.TYPE_CNAME
					&& ans2.type() == DNSMessage.TYPE_A) {
				var origId = getOriginator(rmsg.getId());
				var msg = DNSMessage.createCnameResponse(device, origId,
						rmsg.getQuestions().get(0), ans1, ans2);
				forwardResponse(msg, portAddr);
				return;
			}
		}
		if(nQst == 1 && nAns == 0 && nAut == 1 && nAdd == 0) {
			var rcode = rmsg.getResponseCode();
			var origId = getOriginator(rmsg.getId());
			var auth = rmsg.getAuthorities().get(0);
			var msg = DNSMessage.createErrorResponse(device, origId,
					rmsg.getQuestions().get(0), rcode, auth);
			forwardResponse(msg, portAddr);
			return;
		}
		Jns3Logger.logError(name, "Unsupported response format: " + rmsg.summary());
	}
	
	/**
	 * Sends a DNS message to the given destination IP address using a new socket.
	 * 
	 * @param message the DNS message to send
	 * @param destIP the destination IP address
	 * @param portAddr the port and address quartet of original query
	 */
	private void sendWithNewSocket(DNSMessage message, IPAddress destIP, PortAddr portAddr) {
		var srcIP = ((RoutingDevice)device).getPublicIP();
		var privPort = device.getUDPProtocol().getNewPrivatePort();
		var pseudo = new UDPDatagram.PseudoHeader(srcIP, destIP, UDPProtocol.UDP_PROTOCOL , (short) 0);
		UDPDatagram datagram = new UDPDatagram(privPort, DNS_PORT, message.getBytes(), pseudo);

		var socket = (DatagramSocket) factory.createSocket(name, this);
		socket.bind(srcIP, privPort);
		socket.connect(destIP, DNS_PORT);
		sockets.put(message.getId(), new SockQuartet(socket, portAddr));
		Jns3Logger.logSend(name, message.summary());
		Jns3Logger.logInfo(name, socket.getAddressQuartet().toString());
		Jns3Logger.logInfo(name, portAddr.toString());
		socket.send(datagram);
	}

	private Short getOriginator(short id) {
		var origId = pendingQueries.get(id);
		if(origId == null) {
			return id;
		}
		return getOriginator(origId);
	}

	public IPAddress getCacheAddressByName(String key) {
		return dnsCache.get(DomainName.fromString(device, key));
	}

	public IPAddress getCacheAddressByName(DomainName domain) {
		return dnsCache.get(domain);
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
