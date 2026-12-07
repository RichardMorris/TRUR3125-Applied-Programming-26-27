package org.singsurf.jns3.application_layer.dns;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.singsurf.jns3.Jns3Logger;
import org.singsurf.jns3.generic_protocol.LowerSocketAdapter;
import org.singsurf.jns3.generic_protocol.Protocol;
import org.singsurf.jns3.generic_protocol.ProtocolReceiver;
import org.singsurf.jns3.generic_protocol.ProtocolVisitor;
import org.singsurf.jns3.generic_protocol.SocketFactory;
import org.singsurf.jns3.generic_protocol.visitors.ToStringVisitor;
import org.singsurf.jns3.hardware.ProtocolDevice;
import org.singsurf.jns3.network_layer.IPAddress;
import org.singsurf.jns3.network_layer.IPProtocol;
import org.singsurf.jns3.transport_layer.AddressQuartet;
import org.singsurf.jns3.transport_layer.udp.DatagramSocket;
import org.singsurf.jns3.transport_layer.udp.UDPDatagram;

public class DNSProtocol implements LowerSocketAdapter<UDPDatagram>, Protocol, ProtocolReceiver<UDPDatagram> {
	public static final short DNS_PORT = 53;
	
	public enum Type {
		CLIENT, SERVER
	}
	Type type;
	String name;
	ProtocolDevice device;

	Map<DomainName, IPAddress> dnsCache = new HashMap<>();
	private SocketFactory<UDPDatagram> factory;

	List<DatagramSocket> sockets = new ArrayList<>();
	DatagramSocket multicast_socket;
	ToStringVisitor toStringVisitor;
	List<DNSMessage> responses = new ArrayList<>();
	
	public DNSProtocol(ProtocolDevice device, Type type) {
		this.device = device;
		this.type = type;
		this.name = device.getName() + "-DNS";
		toStringVisitor = new ToStringVisitor(device);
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
		UDPDatagram datagram = new UDPDatagram(
				device.getUDPProtocol().getNewPrivatePort(),
				DNS_PORT, message.getBytes());
		Jns3Logger.logSend(name, message.toHeaderString());
		var socket = (DatagramSocket) factory.createSocket(name);
		socket.connect(device.getDefaultGateway(), DNS_PORT);
		sockets.add(socket);
		socket.send(datagram);

	}



	@Override
	public void receive(UDPDatagram container) {
		var dnsMessage = DNSMessage.fromBytes(device,container.getContents());
		var quartet = container.getAddressQuartet();
		Jns3Logger.logRec(name, dnsMessage.toHeaderString());
		Jns3Logger.logInfo(name,quartet.toString());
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
			}
		}
			
	}


	private void respondToQuery(DomainName dname, IPAddress ip, AddressQuartet quartet, int id) {
		DNSMessage message = DNSMessage.createAResponse(device, dname, ip, id);
//		UDPDatagram datagram = new UDPDatagram(
//				device.getUDPProtocol().getNewPrivatePort(),
//				DNS_PORT, message.getBytes());
		responses.add(message);
	}


	public IPAddress getAddressByName(Object key) {
		return dnsCache.get(key);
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


	
}
