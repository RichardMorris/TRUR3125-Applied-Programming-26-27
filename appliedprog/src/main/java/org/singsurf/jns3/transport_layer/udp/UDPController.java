package org.singsurf.jns3.transport_layer.udp;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import org.singsurf.jns3.OnesComplementNumber;
import org.singsurf.jns3.generic_protocol.visitors.ValidityChecker;
import org.singsurf.jns3.hardware.ProtocolDevice;
import org.singsurf.jns3.network_layer.IPPacket;
import org.singsurf.jns3.network_layer.IPProtocol;
import org.singsurf.jns3.network_layer.PacketHandler;
import org.singsurf.jns3.network_layer.PacketSender;
import org.singsurf.jns3.network_layer.icmp.ICMPMessage;
import org.singsurf.jns3.network_layer.icmp.ICMPProtocol;
import org.singsurf.jns3.transport_layer.AddressQuartet;
import org.singsurf.jns3.transport_layer.ProtocolSocket;
import org.singsurf.jns3.transport_layer.SocketMessage;
import org.singsurf.jns3.transport_layer.udp.UDPDatagram.PseudoHeader;

/**
 * Controller for incoming/out-bound data
 * sent via a {@link UDPSocket} using the UDP protocol.
 */
public class UDPController implements PacketHandler {
	UDPProtocol protocol;
	ProtocolDevice device;
	PacketSender packetSender;
	Map<Short, Set<UDPSocket>> bindings = new HashMap<>();
	
	UDPController(UDPProtocol prot) {
		this.protocol = prot;
		this.device = prot.getDevice();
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
		var msg = new SocketMessage(quartet, datagram.getContents());
		var socket = lookup(quartet.fliped());
		if(socket == null) {
			if(packet.getDestinationAddress().equals(IPProtocol.LIMITED_MULTICAST_ADDRESS)) {
				protocol.logInfo("Dopped: "+datagram.toHeaderString());
				return;
			}
			var errorMsg = device.getICMPProtocol().createDestUnreachable(
					packet, ICMPMessage.HOST_UNREACHABLE_CODE);
			var errorPacket = new IPPacket(
					ICMPProtocol.IMCP_PROTOCOL, 64,
					device.getIPAddress(), packet.getSourceAddress(), 
					errorMsg.getBytes());
			protocol.logWarn("Host unreachable "+packet);
				
			packetSender.send(errorPacket);
			return;
		}
		protocol.logInfo("Received datagram from " + packet.getSourceAddress() + " on port " + datagram.getDestinationPort());
		socket.receive(msg);
	}
	
	private UDPSocket lookup(AddressQuartet quartet) {
		var locPort = quartet.localPort();
		var table = bindings.get(locPort);
		if(table == null) {
			protocol.logInfo("No socket found for port " + quartet);
			return null;
		}
		for(var socket : table) {
			if(socket.getLocalPort() != locPort) {
				protocol.logError("Socket port mismatch: " + socket.getLocalPort() + " != " + quartet.remotePort());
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
		protocol.logError("No sockets found for " + quartet);
		return null;
	}
	

	void sendDatagram(SocketMessage msg, UDPSocket socket) {
		var quartet = socket.getAddressQuartet();
		
		var pseudo = new UDPDatagram.PseudoHeader(msg.getSrcIP(), msg.getDestIP(), 
				UDPProtocol.UDP_PROTOCOL , (short) 0);
		UDPDatagram datagram = new UDPDatagram(msg.getSrcPort(), msg.getDestPort(), 
				msg.getContents(), pseudo);
		
		var remIP = quartet.remoteIP() != null ? quartet.remoteIP() : pseudo.destinationIP();
		var locIP = quartet.localIP().equals(IPProtocol.ANY_ADDRESS) ? device.getIPAddress() : quartet.localIP();
//		IPPacket packet = datagram.toIPPacket(
//				device.getIPAddress(), remIP, 64);
		IPPacket packet = datagram.toIPPacket(
				locIP, remIP, 64);
		var check = datagram.calculateHeaderChecksum(datagram.checksum);
		if(!check.equals(OnesComplementNumber.MINUS_ZERO)) {
			protocol.logError("Sending UDP datagram with invalid checksum from " + packet.getSourceAddress() + " on port " + datagram.getDestinationPort());
			return;
		}
		ValidityChecker vc = new ValidityChecker(device);
		if(!vc.check(packet)) {
			protocol.logError("VC failed");
		}
		packetSender.send(packet);		  
	}

	void sendDatagram2(SocketMessage msg, UDPSocket socket) {
		var quartet = socket.getAddressQuartet();

		var locIP = quartet.localIP().equals(IPProtocol.ANY_ADDRESS) 
				? device.getIPAddress() 
				: msg.getSrcIP();
		var remIP = quartet.remoteIP() != null 
				? quartet.remoteIP() 
				: msg.getDestIP();
		
		var pseudo = new UDPDatagram.PseudoHeader(locIP, remIP, 
				UDPProtocol.UDP_PROTOCOL , (short) (msg.getContents().length+ 8));
		UDPDatagram datagram = new UDPDatagram(msg.getSrcPort(), msg.getDestPort(), 
				msg.getContents(), pseudo);
		
//		var remIP = quartet.remoteIP() != null ? quartet.remoteIP() : pseudo.destinationIP();
//		var locIP = quartet.localIP().equals(IPProtocol.ANY_ADDRESS) ? device.getIPAddress() : quartet.localIP();
		IPPacket packet = datagram.toIPPacket(
				locIP, remIP, 64);
//		var check = datagram.calculateHeaderChecksum(datagram.checksum);
//		if(!check.equals(OnesComplementNumber.MINUS_ZERO)) {
		if(!datagram.isValid()) {
			protocol.logError("Sending UDP datagram with invalid checksum from " + packet.getSourceAddress() + " on port " + datagram.getDestinationPort());
			return;
		}
		ValidityChecker vc = new ValidityChecker(device);
		if(!vc.check(packet)) {
			protocol.logError("VC failed");
		}
		packetSender.send(packet);		  
	}

	void bind(ProtocolSocket socket) {
		var table = bindings.computeIfAbsent(socket.getLocalPort(), 
				k -> new HashSet<>());
		table.add((UDPSocket) socket);
	}

	void connect(ProtocolSocket socket) {
		var table = bindings.computeIfAbsent(socket.getLocalPort(), 
				k -> new HashSet<>());
		table.add((UDPSocket) socket);		
	}

	void unbind(ProtocolSocket datagramSocket) {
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
