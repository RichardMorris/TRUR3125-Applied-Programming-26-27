package org.singsurf.jns3.application_layer;

import java.util.ArrayList;
import java.util.List;

import org.singsurf.jns3.generic_protocol.LowerSocketAdapter;
import org.singsurf.jns3.generic_protocol.ProtocolSocket;
import org.singsurf.jns3.generic_protocol.SocketFactory;
import org.singsurf.jns3.hardware.GlobalWallClock;
import org.singsurf.jns3.hardware.GlobalWallClock.TickListener;
import org.singsurf.jns3.hardware.PC;
import org.singsurf.jns3.hardware.ProtocolDevice;
import org.singsurf.jns3.hardware.Terminal;
import org.singsurf.jns3.network_layer.IPAddress;
import org.singsurf.jns3.network_layer.IPProtocol;
import org.singsurf.jns3.transport_layer.udp.DatagramSocket;
import org.singsurf.jns3.transport_layer.udp.UDPDatagram;
import org.singsurf.jns3.transport_layer.udp.UDPProtocol;
import org.singsurf.jns3.transport_layer.udp.UDPSocketFactory;

/**
 * A simple chat application that allows a PC to send and receive messages 
 * over public and private channels.
 * Out going messages and incoming messages are echoed to the PC's terminal.
 * 
 * See <a href="../../../../../../Week12.md">Week 12</a>.
 */
public class ChatApplication implements TickListener, LowerSocketAdapter<UDPDatagram> {
	public static final short PUBLIC_PORT = 42;
	public static final short PRIVATE_PORT = 41;

	ProtocolDevice pc;
	Terminal terminal;
	boolean isPrivate = false;
	private List<DatagramSocket> sockets = new ArrayList<>();
	public static boolean showPrompts = true;
	
	UDPSocketFactory socketFactory;
	
	/**
	 * Start the application in public mode.
	 * @param pc Host PC
	 */
	public ChatApplication(PC pc) {
		this.pc = pc;
		var udpProtocol = pc.getUDPProtocol();
		udpProtocol.register(this);
		this.terminal = pc.getTerminal();
		var socket = socketFactory.createSocket(pc.getName() + "-Chat");
//		var multicastAddress = pc.g.getMulticastAddress();
		socket.bind(IPProtocol.ANY_ADDRESS, PUBLIC_PORT);
		sockets.add(socket);
		GlobalWallClock.getInstance().addTickListener(this);
	}

	/** Start the application, in private mode to a given IP address.
	 * 
	 * @param pc Host PC
	 * @param ipAddress IP address to chat with.
	 */
	public ChatApplication(PC pc, IPAddress ipAddress) {
		this(pc);
		isPrivate = true;
		var socket = socketFactory.createSocket(pc.getName() + "-Chat");
		socket.bind(pc.getIPAddress(), PRIVATE_PORT);
		socket.connect(ipAddress, PRIVATE_PORT);
		sockets.add(socket);
	}

	/**
	 * Add a given host to a private chat.
	 * @param ipAddress 
	 */
	public void addHost(IPAddress ipAddress) {
		var socket = socketFactory.createSocket(pc.getName() + "-Chat");
//		socket.bind(ipAddress, PRIVATE_PORT);
		socket.bind(pc.getIPAddress(), PRIVATE_PORT);
		socket.connect(ipAddress, PRIVATE_PORT);
		sockets.add(socket);
	}

	/**
	 * Remove a host from a private chat.
	 * @param ipAddress
	 */
	public void removeHost(IPAddress ipAddress) {
		for(DatagramSocket socket : sockets) {
			if(socket.getLocalPort() == PRIVATE_PORT && socket.getLocalAddress().equals(ipAddress)) {
				sockets.remove(socket);
				socket.close();
			}
		}		
	}

	/**
	 * Sends a message, echoing it on the terminal.
	 * @param string
	 */
	public void say(String string) {
		say(string, true);
		
	}

	/**
	 * Sends a message without echoing it on the terminal.
	 * @param string
	 */
	public void wisper(String string) {
		say(string, false);
		
	}

	/**
	 * Sends a public message in a private chat.
	 * @param message
	 */
	public void sayPublic(String message) {
		terminal.display(pc.getName() + " says: " + message);
		ProtocolSocket<UDPDatagram> socket = sockets.get(0);
		var pseudo = new UDPDatagram.PseudoHeader(
				pc.getIPAddress(), pc.getMulticastAddress(), UDPProtocol.UDP_PROTOCOL , (short) 0);
//				pc.getIPAddress(), IPProtocol.LIMITED_MULTICAST_ADDRESS, UDPProtocol.UDP_PROTOCOL , (short) 0);
		var datagram = new UDPDatagram(PUBLIC_PORT, PUBLIC_PORT, message.getBytes(),pseudo);
		socket.send(datagram);
	}

	private void say(String message, boolean echo) {
		if(!isPrivate) {
			sayPublic(message);
			return;
		}
		if(echo)
			terminal.display(pc.getName() + " says: " + message);
		for(ProtocolSocket<UDPDatagram> socket : sockets) {
			if(socket.getLocalPort() == PRIVATE_PORT) {
//				Jns3Logger.logInfo("ChatApplication", "Sending private message to " + socket);
				socket.send(new UDPDatagram(PRIVATE_PORT, PRIVATE_PORT, message.getBytes()));
			}
		}
	}

	/**
	 * On every clock tick the system polls for incoming
	 * messages and sends them on the terminal.
	 */
	@Override
	public void onTick() {
		UDPDatagram datagram;
		for(var socket : sockets) {
			while((datagram = socket.poll()) != null) {
				var source = datagram.getPsudoHeader().sourceIP();
				String message = new String(datagram.getContents());
				if(showPrompts)
					terminal.display(pc.getName() + ": " +  source + " says: " + message);
				else
					terminal.display(message);
			}
		}
	}

	@Override
	public void setSocketFactory(SocketFactory<UDPDatagram> factory) {
		this.socketFactory = (UDPSocketFactory) factory;
	}
	
}
