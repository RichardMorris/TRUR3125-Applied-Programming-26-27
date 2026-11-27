package org.singsurf.jns3.transport_layer.tcp;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import org.singsurf.jns3.Jns3Logger;
import org.singsurf.jns3.generic_protocol.LowerAdapter;
import org.singsurf.jns3.generic_protocol.LowerSocketAdapter;
import org.singsurf.jns3.generic_protocol.Protocol;
import org.singsurf.jns3.generic_protocol.ProtocolHandler;
import org.singsurf.jns3.generic_protocol.ProtocolReceiver;
import org.singsurf.jns3.generic_protocol.ProtocolSender;
import org.singsurf.jns3.generic_protocol.ProtocolVisitor;
import org.singsurf.jns3.generic_protocol.UpperSocketPort;
import org.singsurf.jns3.hardware.ProtocolDevice;
import org.singsurf.jns3.network_layer.IPAddress;
import org.singsurf.jns3.network_layer.IPPacket;
import org.singsurf.jns3.network_layer.IPProtocol;
import org.singsurf.jns3.network_layer.PacketSender;

public class TCPProtocol implements Protocol, LowerAdapter<IPPacket>, UpperSocketPort<SocketMessage> {
	public static final byte TCP_PROTOCOL = 0x06;

	String name;
	ProtocolDevice device;
	short windowSize = 2048;

	TCPSocketFactory socketFactory;
	List<LowerSocketAdapter<SocketMessage>> childProtocols = new ArrayList<>();
	PacketSender sender;
	Map<IPAddress,Map<Short, TCPSocket>> bindings = new HashMap<>();
//	ProtocolDelegator<TCPSegment> delegator;
	ProtocolReceiver<TCPSegment> receiver;
	TCPPacketHandler packetHandler;
	
	public record PortAddr(IPAddress ip, short port) {}
	
	Map<PortAddr, TransmissionControlBlock> channels = new HashMap<>();
	
	Random random = new Random();
		
	public TCPProtocol(ProtocolDevice device) {
		this.device = device;
		this.name = device.getName() + "-TCP";
		socketFactory = new TCPSocketFactory(this);
		receiver = new SegmentReceiver(this);
		packetHandler = new TCPPacketHandler(this);
	}

	public void setWindowSize(short windowSize) {
		this.windowSize = windowSize;
	}

	/**
	 * Sent a message through the TCP protocol.
	 * If a channel is established then queue the message for sending,
	 * otherwise 
	 * @param message
	 */
	void transmitMessage(SocketMessage message) {
		// Start the TCP connection handshake
		var destIP = message.getDestIP();
		var destPort = message.getDestPort();
		var portAddr = new PortAddr(destIP, destPort);

		System.out.println("transmitMessage: " + message);
		
		var tcb = channels.get(portAddr);
		if(tcb == null) {
			tcb = new TransmissionControlBlock(this,message);
			channels.put(
					new PortAddr(destIP, destPort), 
					tcb);	
			tcb.sendSyn();
		}
		tcb.queue(message);

	}

	// Socket binding methods
	
	void bind(IPAddress ip, short port, TCPSocket tcpSocket) {
		var table = bindings.computeIfAbsent(ip, k -> new HashMap<>());
		table.put(port, tcpSocket);
	}

	void unbind(TCPSocket tcpSocket) {
		var table = bindings.get(tcpSocket.getAddress());
		if(table != null) {
			table.remove(tcpSocket.getPort());
		} else {
			Jns3Logger.logError("TCPProtocol", "Unbind failed for " + tcpSocket);
		}	
	}

	
	// Port and Adapter methods

	@Override
	public List<ProtocolHandler<IPPacket>> getInboundHandlers() {
		return List.of(packetHandler);
	}

	@Override
	public void setOutboundSender(ProtocolSender<IPPacket> sender) {
		this.sender= (PacketSender) sender; 
	}
	
	@Override
	public void register(LowerSocketAdapter<SocketMessage> adapter) {
		childProtocols.add(adapter);
		adapter.setSocketFactory(socketFactory);
	}

	@Override
	public List<LowerSocketAdapter<SocketMessage>> getChildProtocols() {
		return childProtocols;
	}

	public String getName() {
		return name;
	}

	void receive(SocketMessage msg) {
		var table = bindings.get(msg.getSrcIP());
		if(table != null) {
			var binding = table.get(msg.getSrcPort());
			if(binding != null) {
				binding.receive(msg);
			} else {
				Jns3Logger.logError("TCPProtocol", "No binding for " + msg);
			}
			return;
		}
		table = bindings.get(IPProtocol.ANY_ADDRESS);
		if(table != null) {
			var binding = table.get(msg.getDestPort());
				if(binding != null) {
					binding.receive(msg);
				} else {
					Jns3Logger.logError("TCPProtocol", "No binding for " + msg);
				}
		} else {
			Jns3Logger.logError("TCPProtocol", "No binding for " + msg);
		}
	}

	@Override
	public <R> R accept(ProtocolVisitor<R> visitor, IPPacket packet) {
		if(packet.getProtocol() != TCPProtocol.TCP_PROTOCOL) {
			return null;
		}
		var tcpSegment = TCPSegment.fromPacket(packet);
		return visitor.visit(this, tcpSegment);
	}
}
