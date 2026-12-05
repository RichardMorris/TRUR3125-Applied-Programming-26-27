package org.singsurf.jns3.transport_layer.udp;

import java.util.ArrayList;
import java.util.List;

import org.singsurf.jns3.Jns3Logger;
import org.singsurf.jns3.generic_protocol.LowerAdapter;
import org.singsurf.jns3.generic_protocol.LowerSocketAdapter;
import org.singsurf.jns3.generic_protocol.Protocol;
import org.singsurf.jns3.generic_protocol.ProtocolHandler;
import org.singsurf.jns3.generic_protocol.ProtocolSender;
import org.singsurf.jns3.generic_protocol.ProtocolSocket;
import org.singsurf.jns3.generic_protocol.ProtocolVisitor;
import org.singsurf.jns3.generic_protocol.SocketProtocol;
import org.singsurf.jns3.hardware.ProtocolDevice;
import org.singsurf.jns3.network_layer.IPAddress;
import org.singsurf.jns3.network_layer.IPPacket;
import org.singsurf.jns3.network_layer.PacketSender;
import org.singsurf.jns3.transport_layer.udp.UDPDatagram.PseudoHeader;

/**
 * Implements the User Datagram Protocol.
 * Provides a socket factory for creating UDP sockets, 
 * and a controller for handling incoming UDP packets
 * directed them to the appropriate socket.
 */
public class UDPProtocol implements Protocol, LowerAdapter<IPPacket>, SocketProtocol<UDPDatagram> {
	public static final byte UDP_PROTOCOL = 0x11;

	UDPController udpController;
	ProtocolDevice device;
	String name;
	UDPSocketFactory socketFactory;
	List<LowerSocketAdapter<UDPDatagram>> childProtocols = new ArrayList<>();
	
	List<Short> usedPrivatePorts = new ArrayList<>();

	public UDPProtocol(ProtocolDevice device) {
		this.device = device;
		this.name = device.getName() + "-UDP";
		udpController = new UDPController(device);
		socketFactory = new UDPSocketFactory(this);
	}

	@Override
	public List<ProtocolHandler<IPPacket>> getInboundHandlers() {
		return List.of(udpController);
	}

	@Override
	public void setOutboundSender(ProtocolSender<IPPacket> sender) {
		udpController.setPacketSender((PacketSender) sender);
	}

	@Override
	public void register(LowerSocketAdapter<UDPDatagram> adapter) {
		adapter.setSocketFactory(socketFactory);
		childProtocols.add(adapter);
	}

	public UDPSocketFactory getSocketFactory() {
		return socketFactory;
	}
	
	@Override
	public String getName() {
		return name;
	}

	@Override
	public <R> R accept(ProtocolVisitor<R> visitor, IPPacket packet) {
		if(packet.getProtocol() != UDPProtocol.UDP_PROTOCOL) return null;
		var psudo = new PseudoHeader(packet.getSourceAddress(), 
				packet.getDestinationAddress(), UDPProtocol.UDP_PROTOCOL,
				(short) packet.getContents().length);
		if(!UDPDatagram.isExtractable(packet.getContents()))
			return null;
		var datagram = UDPDatagram.unsafeFromBytes(packet.getContents(),psudo);
		return visitor.visit(this, datagram);
	}

	@Override
	public List<LowerSocketAdapter<UDPDatagram>> getChildProtocols() {
		return childProtocols;
	}

	public short getNewPrivatePort() {
		for(short port = (short) 49152; port <= 65535; port++) {
			if(!usedPrivatePorts.contains(port)) {
				usedPrivatePorts.add(port);
				return port;
			}
		}
		Jns3Logger.logError(name, "No available private ports for device " + name);
		return -1;
	}

	@Override
	public void open(ProtocolSocket<UDPDatagram> tcpSocket) {
		// TODO Auto-generated method stub
		
	}

	@Override
	public void listen(ProtocolSocket<UDPDatagram> tcpSocket) {
		// TODO Auto-generated method stub
		
	}

	@Override
	public ProtocolSocket<UDPDatagram> createSocket(String string) {
		return socketFactory.createSocket(string);
	}

	@Override
	public IPAddress getIPAddress() {
		return device.getIPAddress();
	}


}
