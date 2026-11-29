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
import org.singsurf.jns3.generic_protocol.ProtocolSender;
import org.singsurf.jns3.generic_protocol.ProtocolVisitor;
import org.singsurf.jns3.generic_protocol.UpperSocketPort;
import org.singsurf.jns3.hardware.ProtocolDevice;
import org.singsurf.jns3.network_layer.IPAddress;
import org.singsurf.jns3.network_layer.IPPacket;
import org.singsurf.jns3.network_layer.IPProtocol;
import org.singsurf.jns3.network_layer.PacketSender;
import org.singsurf.jns3.transport_layer.tcp.TransmissionControlBlock.State;

public class TCPProtocol implements Protocol, LowerAdapter<IPPacket>, UpperSocketPort<SocketMessage> {
	public static final byte TCP_PROTOCOL = 0x06;

	String name;
	ProtocolDevice device;
	short windowSize = 2048;

	TCPSocketFactory socketFactory;
	List<LowerSocketAdapter<SocketMessage>> childProtocols = new ArrayList<>();
	PacketSender sender;
	Map<PortAddr, TCPSocket> bindings = new HashMap<>();
	Map<PortAddr, TCPSocket> listeners = new HashMap<>();
	//Map<IPAddress,Map<Short, TCPSocket>> bindings = new HashMap<>();
	TCPPacketHandler packetHandler;
	
	public record PortAddr(IPAddress ip, short port) {}
	
	Map<PortAddr, TransmissionControlBlock> channels = new HashMap<>();
	
	Random random = new Random();

	List<Short> usedPrivatePorts = new ArrayList<>();
		
	public TCPProtocol(ProtocolDevice device) {
		this.device = device;
		this.name = device.getName() + "-TCP";
		socketFactory = new TCPSocketFactory(this);
		packetHandler = new TCPPacketHandler(this);
	}

	/**
	 * Opens the socket, adding it to the bindings table.
	 * @param tcpSocket
	 */
	void open(TCPSocket tcpSocket) {
		var portAddr = tcpSocket.getRemotePortAddr();
		bindings.put(portAddr, tcpSocket);
	}
	
	/**
	 * Opens a socket for listening.
	 * Adds the socket to the listeners table.
	 * @param tcpSocket
	 */
	void listen(TCPSocket tcpSocket) {
		var portAddr = tcpSocket.getLocalPortAddr();
		listeners.put(portAddr, tcpSocket);
	}


	/**
	 * Sent a message through the TCP protocol.
	 * Called by {@link TCPSocket#send(SocketMessage)}.
	 * If a channel is established then queue the message for sending,
	 * otherwise create a new {@link TransmissionControlBlock}
	 * and send a SYN message to establish a channel and then queue the message for sending.
	 * @param message
	 */
	void send(SocketMessage message) {
		var destIP = message.getDestIP();
		var destPort = message.getDestPort();
		var portAddr = new PortAddr(destIP, destPort);

		System.out.println("transmitMessage: " + message);
		
		var tcb = getChannels().get(portAddr);
		if(tcb == null) {
			tcb = new TransmissionControlBlock(this,message.getAddressQuartet());
			getChannels().put(
					new PortAddr(destIP, destPort), 
					tcb);	
			tcb.sendSyn();
		}
		tcb.queue(message);
	}

	/**
	 * Called by {@link TransmissionControlBlock#receivePsh(TCPSegment)}
	 * dispatches a received message to the appropriate socket.
	 * First checks the bindings table for 
	 * sender port and address.
	 * If no socket is found, checks the listeners table for
	 * the destination port and address.
	 * If a socket is found, calls its receive method with the message.
	 * If no socket is found an error is logged.
	 * 
	 * @param msg The SocketMessage to be received and dispatched.
	 */
	void receive(SocketMessage msg) {
		var sock = bindings.get(msg.getSrcPortAddr());
		if(sock != null) {
			sock.receive(msg);
			return;
		}
		sock = listeners.get(msg.getDestPortAddr());
		if(sock != null) {
			sock.receive(msg);
			return;
		}
		Jns3Logger.logError("TCPProtocol", "No binding for " + msg);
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

	@Override
	public <R> R accept(ProtocolVisitor<R> visitor, IPPacket packet) {
		if(packet.getProtocol() != TCPProtocol.TCP_PROTOCOL) {
			return null;
		}
		var tcpSegment = TCPSegment.fromPacket(packet);
		return visitor.visit(this, tcpSegment);
	}

	public void setWindowSize(short windowSize) {
		this.windowSize = windowSize;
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

	public void releasePrivatePort(short port) {
		usedPrivatePorts.remove((Short) port);
	}

	public Map<PortAddr, TransmissionControlBlock> getChannels() {
		return channels;
	}

	void close(TCPSocket tcpSocket) {
		Jns3Logger.logInfo(getName(), "TCB Closing socket " + tcpSocket);
		if(tcpSocket.isClosing()) {
			unlink(tcpSocket);
			var portAddr = tcpSocket.getRemotePortAddr();
			var tcb = getChannels().get(portAddr);
			if(tcb == null) {
				Jns3Logger.logError(getName(), "No channel found for " + tcpSocket);
				return;
			}
			Jns3Logger.logInfo(getName(), "TCB Closing state for " + tcb.state);
			tcpSocket.state = TCPSocket.State.CLOSED;
			if(tcb.state == State.CLOSE_WAIT) {
				tcb.sendFinAck();
			} else if(tcb.state == State.TIME_WAIT) {
				tcb.sendAck();
			} else {
				Jns3Logger.logError(getName(), "TCB Closing socket in unexpected state " + tcb.state);
			}
			
			return;
		}
				
		var portAddr = tcpSocket.getRemotePortAddr();
		var tcb = getChannels().get(portAddr);
		if(tcb == null) {
			Jns3Logger.logError(getName(), "No channel found for " + tcpSocket);
			return;
		}
		tcb.close();
	}

	/**
	 * Unlinks the socket from the bindings or listeners table.
	 * @param tcpSocket
	 */
	void unlink(TCPSocket tcpSocket) {
		var portAddr = tcpSocket.getLocalPortAddr();
		if(portAddr.ip().equals(IPProtocol.ANY_ADDRESS)) {
			portAddr = tcpSocket.getLocalPortAddr();
			var sock = listeners.remove(portAddr);
			if(sock != null) {
				Jns3Logger.logError(getName(), "Unlisten failed for " + tcpSocket);
			}
			Jns3Logger.logInfo(getName(), "Unlinking socket " + tcpSocket);
		} else {
			var sock = bindings.remove(portAddr);
			if(sock != null) {
				Jns3Logger.logError(getName(), "Unbind failed for " + tcpSocket);
			}	
			Jns3Logger.logInfo(getName(), "Unlinking socket " + tcpSocket);
		}
	}

	/**
	 * Called by {@link TransmissionControlBlock}
	 * when a FIN message is received.
	 * Sets the socket state to CLOSING.
	 * @param quartet The AddressQuartet of the channel to be removed.
	 */
	void closing(AddressQuartet quartet) {
		var sock = bindings.get(quartet.getRemotePortAddr());
		if(sock != null) {
			Jns3Logger.logInfo(getName(), "Closing socket for " + quartet);
			sock.closing();
			return;
		}
		sock = listeners.get(quartet.getLocalPortAddr());
		if(sock != null) {
			Jns3Logger.logInfo(getName(), "Closing socket for " + quartet);
			sock.closing();
			return;
		}
		Jns3Logger.logError(getName(), "No binding for " + quartet);
		
	}

	/**
	 * Called by {@link TransmissionControlBlock} when the last ACK is received.
	 * Removes the channel from the channels map.
	 * @param quartet
	 */
	void lastAck(AddressQuartet quartet) {
		var portAddr = quartet.getRemotePortAddr();
		var tcb = getChannels().get(portAddr);
		if(tcb == null) {
			Jns3Logger.logError(getName(), "lastAck: No channel found for " + quartet);
			return;
		}
		channels.remove(portAddr);
		Jns3Logger.logInfo(getName(), "Channel closed for " + quartet);
	}

	/**
	 * Called by {@link TransmissionControlBlock} when the connection is finished.
	 * Removes the channel from the channels map and unlinks the socket.
	 * @param quartet
	 */
	public void finished(AddressQuartet quartet) {
		var portAddr = quartet.getRemotePortAddr();
		var sock = bindings.get(quartet.getRemotePortAddr());
		if(sock != null) {
			sock.state = TCPSocket.State.CLOSED;
			unlink(sock);
			Jns3Logger.logInfo(getName(), "Closing socket for " + quartet);	
		} else {
			sock = listeners.get(quartet.getLocalPortAddr());
			if(sock != null) {
				sock.state = TCPSocket.State.CLOSED;
				unlink(sock);
				Jns3Logger.logInfo(getName(), "Closing socket for " + quartet);
			} else {
				Jns3Logger.logError(getName(), "No binding for " + quartet);
			}
		}
		
		var tcb = getChannels().get(portAddr);
		if(tcb == null) {
			Jns3Logger.logError(getName(), "lastAck: No channel found for " + quartet);
			return;
		}
		channels.remove(portAddr);
		Jns3Logger.logInfo(getName(), "Channel closed for " + quartet);
	}


}
