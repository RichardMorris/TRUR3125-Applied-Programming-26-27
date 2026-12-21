package org.singsurf.jns3.transport_layer.udp;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import org.singsurf.jns3.Jns3Logger;
import org.singsurf.jns3.generic_protocol.HandlerStatus;
import org.singsurf.jns3.generic_protocol.ProtocolSocket;
import org.singsurf.jns3.generic_protocol.visitors.ValidityChecker;
import org.singsurf.jns3.hardware.ProtocolDevice;
import org.singsurf.jns3.network_layer.IPPacket;
import org.singsurf.jns3.network_layer.IPProtocol;
import org.singsurf.jns3.network_layer.OnesComplementNumber;
import org.singsurf.jns3.network_layer.PacketHandler;
import org.singsurf.jns3.network_layer.PacketSender;
import org.singsurf.jns3.network_layer.icmp.ICMPMessage;
import org.singsurf.jns3.network_layer.icmp.ICMPProtocol;
import org.singsurf.jns3.transport_layer.AddressQuartet;
import org.singsurf.jns3.transport_layer.udp.UDPDatagram.PseudoHeader;

/**
 * Controller for incoming/outbound data
 * sent via a {@link DatagramSocket} using the UDP protocol.
 */
public class UDPController implements PacketHandler {
	static boolean LOG_MESSAGES = false;
	String name;
	ProtocolDevice device;
	PacketSender packetSender;
//	Map<IPAddress,Map<Short, ProtocolSocket<UDPDatagram>>> bindings = new HashMap<>();
	Map<Short, Set<DatagramSocket>> bindings = new HashMap<>();
	
	UDPController(ProtocolDevice device) {
		this.name = device.getName() + "-UDPController";
		this.device = device;
	}
	
	void setPacketSender(PacketSender packetSender) {
		this.packetSender = packetSender;
	}

	private void receive(IPPacket packet) {
		var psudo = new PseudoHeader(packet.getSourceAddress(), 
				packet.getDestinationAddress(), 
				UDPProtocol.UDP_PROTOCOL, (short) packet.getContents().length);
		var datagram = UDPDatagram.fromBytes(packet.getContents(),psudo);
		var quartet = datagram.getAddressQuartet();
		var socket = lookup(quartet.fliped());
		if(socket == null) {
			if(packet.getDestinationAddress().equals(IPProtocol.LIMITED_MULTICAST_ADDRESS)) {
				Jns3Logger.logInfo(name, "Dopped: "+datagram.toExtenedHeaderString());
				return;
			}
			
			var errorMsg = ICMPMessage.createDestUnreachable(packet, ICMPMessage.PORT_UNREACHABLE_CODE);
			var errorPacket = new IPPacket(
					ICMPProtocol.IMCP_PROTOCOL, 64,
					device.getIPAddress(), packet.getSourceAddress(), 
					errorMsg.getBytes());
			Jns3Logger.logWarn(device.getName(), "Host unreachable "+packet);
				
			packetSender.send(errorPacket);
			return;
		}
		if(LOG_MESSAGES)
			Jns3Logger.logInfo(name, "Received datagram from " + packet.getSourceAddress() + " on port " + datagram.getDestinationPort());
		socket.receive(datagram);
	}
	
	private DatagramSocket lookup(AddressQuartet quartet) {
		var locPort = quartet.localPort();
		var table = bindings.get(locPort);
		if(table == null) {
			Jns3Logger.logInfo(name, "No socket found for port " + quartet);
			return null;
		}
		for(var socket : table) {
			if(socket.getLocalPort() != locPort) {
				Jns3Logger.logError(name, "Socket port mismatch: " + socket.getLocalPort() + " != " + quartet.remotePort());
				return null;
			}
			if(socket.getLocalAddress().equals(quartet.localIP())
				|| socket.getLocalAddress().equals(IPProtocol.ANY_ADDRESS) 
				|| socket.getLocalAddress().equals(device.getMulticastAddress())) {
				if(socket.getRemotePort() == -1 
						|| socket.getRemotePort() == quartet.remotePort()) {
					if(socket.getRemoteAddress() == null 
							|| socket.getRemoteAddress().equals(quartet.remoteIP())
							|| socket.getRemoteAddress().equals(IPProtocol.LIMITED_MULTICAST_ADDRESS)) {
						return socket;
					}
				}
			}
		}
		Jns3Logger.logError(name, "No sockets found for " + quartet);
		return null;
	}
	

	void sendDatagram(UDPDatagram datagram, DatagramSocket socket) {
		var quartet = socket.getAddressQuartet();
		var pseudo = datagram.getPsudoHeader();

		var remIP = quartet.remoteIP() != null ? quartet.remoteIP() : pseudo.destinationIP();
		var locIP = quartet.localIP().equals(IPProtocol.ANY_ADDRESS) ? device.getIPAddress() : quartet.localIP();
//		IPPacket packet = datagram.toIPPacket(
//				device.getIPAddress(), remIP, 64);
		IPPacket packet = datagram.toIPPacket(
				locIP, remIP, 64);
		var check = datagram.calculateHeaderChecksum();
		if(!check.equals(OnesComplementNumber.MINUS_ZERO)) {
			Jns3Logger.logError(name, "Sending UDP datagram with invalid checksum from " + packet.getSourceAddress() + " on port " + datagram.getDestinationPort());
			return;
		}
		ValidityChecker vc = new ValidityChecker(device);
		if(!vc.check(packet)) {
			Jns3Logger.logError(name, "VC failed");
		}
		packetSender.send(packet);		  
	}

	public void bind(ProtocolSocket<UDPDatagram> socket) {
		var table = bindings.computeIfAbsent(socket.getLocalPort(), 
				k -> new HashSet<>());
		table.add((DatagramSocket) socket);
	}

	public void connect(ProtocolSocket<UDPDatagram> socket) {
		var table = bindings.computeIfAbsent(socket.getLocalPort(), 
				k -> new HashSet<>());
		table.add((DatagramSocket) socket);		
	}

	void unbind(ProtocolSocket<UDPDatagram> datagramSocket) {
		var table = bindings.get(datagramSocket.getLocalPort());
		if(table != null) {
			table.remove(datagramSocket);
		}
		if(table != null && table.isEmpty()) {
			bindings.remove(datagramSocket.getLocalPort());
		}
	}

	@Override
	public HandlerStatus handle(IPPacket packet) {
		if(packet.getProtocol() != UDPProtocol.UDP_PROTOCOL) {
			return HandlerStatus.CONTINUE;
		}
		receive(packet);
		return HandlerStatus.COMPLETED;
	}

	
}
