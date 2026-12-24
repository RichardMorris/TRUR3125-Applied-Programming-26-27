package org.singsurf.jns3.generic_protocol;

import org.singsurf.jns3.network_layer.IPAddress;
import org.singsurf.jns3.transport_layer.PortAddr;
import org.singsurf.jns3.transport_layer.SocketMessage;

/**
 * A generic protocol socket interface for sending and receiving datagrams.
 * 
 * @param <T> The type of datagram that this socket can send and receive.
 */
public interface ProtocolSocket {

	/**
	 * Sends a datagram through the socket.
	 * 
	 * @param datagram message to send
	 */
	void send(SocketMessage datagram);

	/**
	 * Receives a datagram from the socket.
	 * @param datagram the datagram to receive
	 */
	void receive(SocketMessage datagram);

	/**
	 * Binds the socket to a specific local IP address and port number.
	 * @param address
	 * @param port
	 */
	void bind(IPAddress address, short port);

	/**
	 * Connects the socket to a remote IP address and port number.
	 * @param ip
	 * @param port
	 */
	void connect(IPAddress ip, short port);

	/**
	 * Closes the socket and unbinds it from its controller.
	 */
	void close();

	String getName();

	short getLocalPort();

	IPAddress getLocalAddress();

//	void setLocalAddress(IPAddress localAddress);
	
//	void setLocalPort(short localPort);
	
	IPAddress getRemoteAddress();

//	void setRemoteAddress(IPAddress remoteAddress);
	
	short getRemotePort();
	
//	void setRemotePort(short remotePort);

	PortAddr getRemotePortAddr();

	PortAddr getLocalPortAddr();

}