package org.singsurf.jns3.transport_layer.udp;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.singsurf.jns3.generic_protocol.LowerAdapter;
import org.singsurf.jns3.generic_protocol.LowerSocketAdapter;
import org.singsurf.jns3.generic_protocol.Protocol;
import org.singsurf.jns3.generic_protocol.ProtocolHandler;
import org.singsurf.jns3.generic_protocol.ProtocolSender;
import org.singsurf.jns3.generic_protocol.UpperSocketPort;
import org.singsurf.jns3.generic_protocol.visitors.ProtocolVisitor;
import org.singsurf.jns3.hardware.ProtocolDevice;
import org.singsurf.jns3.network_layer.IPPacket;
import org.singsurf.jns3.network_layer.PacketSender;
import org.singsurf.jns3.transport_layer.udp.UDPDatagram.PseudoHeader;

/**
 * Implements the User Datagram Protocol.
 * Provides a socket factory for creating UDP sockets, 
 * and a controller for handling incoming UDP packets
 * directed them to the appropriate socket.
 */
public class UDPProtocol extends Protocol implements LowerAdapter<IPPacket>, UpperSocketPort<UDPSocket,UDPDatagram> {
	public static final byte UDP_PROTOCOL = 0x11;

	UDPController udpController;
	UDPSocketFactory socketFactory;
	List<LowerSocketAdapter<UDPSocket,UDPDatagram>> childProtocols = new ArrayList<>();
	
	List<Short> usedPrivatePorts = new ArrayList<>();

	public UDPProtocol(ProtocolDevice device) {
		super(device.getName() + "-UDP", device);
		udpController = new UDPController(this);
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
	public void register(LowerSocketAdapter<UDPSocket,UDPDatagram> adapter) {
		adapter.setSocketFactory(socketFactory);
		childProtocols.add(adapter);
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
	public List<LowerSocketAdapter<UDPSocket,UDPDatagram>> getChildProtocols() {
		return childProtocols;
	}

	/**
	 * Returns a new private port number that can be used by applications
	 * for creating new sockets. Private ports are in the range 49152-65535.
	 * @return a new private port number, or -1 if no ports are available.
	 */
	public short getNewPrivatePort() {
		for(short port = (short) 49152; port <= 65535; port++) {
			if(!usedPrivatePorts.contains(port)) {
				usedPrivatePorts.add(port);
				return port;
			}
		}
		logError("No available private ports for device " + name);
		return -1;
	}

	public Map<Short, Set<UDPSocket>> getBindings() {
		return udpController.bindings;
	}


}
