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
import org.singsurf.jns3.generic_protocol.ProtocolSocket;
import org.singsurf.jns3.generic_protocol.ProtocolVisitor;
import org.singsurf.jns3.generic_protocol.UpperSocketPort;
import org.singsurf.jns3.hardware.ProtocolDevice;
import org.singsurf.jns3.network_layer.IPAddress;
import org.singsurf.jns3.network_layer.IPPacket;
import org.singsurf.jns3.network_layer.IPProtocol;
import org.singsurf.jns3.network_layer.PacketSender;
import org.singsurf.jns3.transport_layer.AddressQuartet;
import org.singsurf.jns3.transport_layer.PolledSocket;
import org.singsurf.jns3.transport_layer.PortAddr;
import org.singsurf.jns3.transport_layer.tcp.TransmissionControlBlock.State;

public class TCPProtocol implements Protocol, LowerAdapter<IPPacket>, UpperSocketPort<SocketMessage> {
	public static final byte TCP_PROTOCOL = 0x06;

	String name;
	public ProtocolDevice device;
	short windowSize = 2048;
	int resendingTimeout = 10;

	public TCPSocketFactory socketFactory;
	List<LowerSocketAdapter<SocketMessage>> childProtocols = new ArrayList<>();
	PacketSender sender;
	Map<PortAddr, TCPSocket> bindings = new HashMap<>();
	Map<PortAddr, TCPSocket> listeners = new HashMap<>();
	TCPPacketHandler packetHandler;
	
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
	public void connect(ProtocolSocket<SocketMessage> tcpSocket) {
		var portAddr = tcpSocket.getRemotePortAddr();
		Jns3Logger.logInfo(getName(), "Binding socket " + tcpSocket);
		bindings.put(portAddr, (TCPSocket) tcpSocket);
	}
	
	public void accept(TCPSocket socket) {
		var portAddr = socket.getLocalPortAddr();
		bindings.put(portAddr, (TCPSocket) socket);
	}


	/**
	 * No action is taken for TCP sockets.
	 * 
	 * @param tcpSocket
	 */
	public void bind(ProtocolSocket<SocketMessage> tcpSocket) {
	}
	/**
	 * Opens a socket for listening.
	 * Adds the socket to the listeners table.
	 * @param tcpSocket
	 */
	public void listen(ProtocolSocket<SocketMessage> tcpSocket) {
		var portAddr = tcpSocket.getLocalPortAddr();
		listeners.put(portAddr, (TCPSocket) tcpSocket);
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
	 * If no socket is found an error is logged.
	 * 
	 * @param msg The SocketMessage to be received and dispatched.
	 */
	void receive(SocketMessage msg) {
		PolledSocket<SocketMessage> sock = findSocket(msg.getAddressQuartet().fliped());
		if(sock != null) {
			sock.receive(msg);
		} else {
			Jns3Logger.logError("TCPProtocol", "No binding for " + msg);
		}
	}

	void close(TCPSocket tcpSocket) {
		Jns3Logger.logInfo(getName(), "TCB Closing socket " + tcpSocket);
		if(tcpSocket.isHangup()) {
			unlink(tcpSocket.getAddressQuartet());
			var portAddr = tcpSocket.getRemotePortAddr();
			var tcb = getChannels().get(portAddr);
			if(tcb == null) {
				Jns3Logger.logError(getName(), "No channel found for " + tcpSocket);
				return;
			}
			Jns3Logger.logInfo(getName(), "TCB Closing state for " + tcb.state);
			tcpSocket.setState(ProtocolSocket.State.CLOSED);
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
	 * @param socket the socket to be unlinked.
	 */
	void unlink(AddressQuartet socket) {
		if(socket.localIP().equals(IPProtocol.ANY_ADDRESS)) {
			var sock = listeners.remove(socket.getLocalPortAddr());
			if(sock == null) {
				Jns3Logger.logError(getName(), "Unlisten failed for " + socket);
			}
			Jns3Logger.logInfo(getName(), "Unlinking socket " + socket);
		} else {
			var sock = bindings.remove(socket.getLocalPortAddr());
			if(sock == null) {
				Jns3Logger.logError(getName(), "Unbind failed for " + socket);
			}	
			Jns3Logger.logInfo(getName(), "Unlinking socket " + socket);
		}
	}

	/**
	 * Called by {@link TransmissionControlBlock}
	 * when a FIN message is received.
	 * Sets the socket state to CLOSING.
	 * @param quartet The AddressQuartet of the channel to be removed.
	 */
	void closing(AddressQuartet quartet) {
		var sock = findSocket(quartet);
		if(sock != null) {
			Jns3Logger.logInfo(getName(), "Closing socket for " + quartet);
			sock.hangup();
			return;
		}
		Jns3Logger.logError(getName(), "No binding for " + quartet);
		
	}

	/**
	 * Called by {@link TransmissionControlBlock} when the last ACK is received.
	 * Removes the channel from the channels map.
	 * @param quartet
	 */
	void closeChannel(AddressQuartet quartet) {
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
		var sock = findSocket(quartet);
		sock.setState(TCPSocket.State.CLOSED);
		unlink(sock.getAddressQuartet().fliped());
		closeChannel(quartet);
	}

	/**
	 * Finds the socket corresponding to the given AddressQuartet.
	 * First checks the bindings table for a socket with the remote address and port,
	 * then checks the listeners table for a socket with the local address and port.
	 * @param quartet The AddressQuartet of the socket to be found.
	 * @return The TCPSocket corresponding to the given AddressQuartet, or null if not found.
	 */
	TCPSocket findSocket(AddressQuartet msg) {
		var sock = bindings.get(msg.getRemotePortAddr());
		if(sock != null) {
			return sock;
		}
		sock = listeners.get(msg.getLocalPortAddr());
		return sock;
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

	public Map<PortAddr, TransmissionControlBlock> getChannels() {
		return channels;
	}




	@Override
	public IPAddress getIPAddress() {
		return device.getIPAddress();
	}

	@Override
	public ProtocolSocket<SocketMessage> createSocket(String string) {
		return socketFactory.createSocket(string);
	}



}
