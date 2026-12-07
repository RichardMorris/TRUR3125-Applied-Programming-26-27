package org.singsurf.jns3.application_layer.dns;

import java.util.ArrayList;
import java.util.List;

import org.singsurf.jns3.Jns3Logger;
import org.singsurf.jns3.generic_protocol.LowerSocketAdapter;
import org.singsurf.jns3.generic_protocol.Protocol;
import org.singsurf.jns3.generic_protocol.ProtocolReceiver;
import org.singsurf.jns3.generic_protocol.ProtocolVisitor;
import org.singsurf.jns3.generic_protocol.SocketFactory;
import org.singsurf.jns3.generic_protocol.visitors.ToStringVisitor;
import org.singsurf.jns3.hardware.ProtocolDevice;
import org.singsurf.jns3.network_layer.IPProtocol;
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

	private SocketFactory<UDPDatagram> factory;

	List<DatagramSocket> sockets = new ArrayList<>();
	private DatagramSocket multicast_socket;
	ToStringVisitor toStringVisitor;
	public DNSProtocol(ProtocolDevice device, Type type) {
		this.device = device;
		this.type = type;
		this.name = device.getName() + "-DNS";
		toStringVisitor = new ToStringVisitor(device);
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
	public void setSocketFactory(SocketFactory<UDPDatagram> factory) {
		this.factory = factory;
		if(type == Type.SERVER) {
			multicast_socket = (DatagramSocket) factory.createSocket("DHCP Socket", this);
//			multicast_socket.bind(IPProtocol.LIMITED_MULTICAST_ADDRESS,
			multicast_socket.bind(IPProtocol.ANY_ADDRESS, DNS_PORT);
		}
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
	public void receive(UDPDatagram container) {
		var dnsMessage = DNSMessage.fromBytes(device,container.getContents());
		Jns3Logger.logRec(name, dnsMessage.toHeaderString());
	}
}
