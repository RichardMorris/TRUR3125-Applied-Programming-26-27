package org.singsurf.jns3.application_layer.dns;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.singsurf.jns3.FileLoader;
import org.singsurf.jns3.Jns3Logger;
import org.singsurf.jns3.application_layer.dns.DNSMessage.Question;
import org.singsurf.jns3.application_layer.dns.DNSMessage.Response;
import org.singsurf.jns3.application_layer.dns.DNSMessage.ResponseIP;
import org.singsurf.jns3.application_layer.dns.ZoneTable.ZoneEntry;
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


	Type type;
	String name;
	ProtocolDevice device;

	public FileLoader getPageLoader() {
		return zoneTable.pageLoader;
	}

	public void setPageLoader(FileLoader pageLoader) {
		this.zoneTable.pageLoader = pageLoader;
	}

	Map<DomainName, IPAddress> dnsCache = new HashMap<>();

	ZoneTable zoneTable;
		
	private SocketFactory<UDPDatagram> factory;

	Map<Short,SockQuartet> sockets = new HashMap<>();
	DatagramSocket multicast_socket;
	ToStringVisitor toStringVisitor;
	List<DNSMessage> responses = new ArrayList<>();
	
	public DNSProtocol(ProtocolDevice device, Type type) {
		this.device = device;
		this.type = type;
		this.name = device.getName() + "-DNS";
		zoneTable = new ZoneTable(device, name);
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
		DNSMessage message = DNSMessage.createQuery(device, DNSMessage.TYPE_A, domainName);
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
		DNSMessage message = DNSMessage.createAResponse(device, id, dname, ip, false);
		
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

	public void parseZoneFile(String string) {
		zoneTable.parseZoneFile(string);
	}

	public List<Response> getResponses(Question question) {
		return zoneTable.getResponses(question);
	}

	public List<ZoneEntry> getZoneEntries() {
		return zoneTable.getZoneEntries();
	}

	public DNSMessage buildResponse(DNSMessage qmsg) {
		return zoneTable.buildResponse(qmsg);
	}




	
}
