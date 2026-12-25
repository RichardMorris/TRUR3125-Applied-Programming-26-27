package org.singsurf.jns3.transport_layer;

import org.singsurf.jns3.network_layer.IPAddress;

/**
 * A protocol socket interface for sending and receiving datagrams.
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

	IPAddress getLocalAddress();
	
	short getLocalPort();

	IPAddress getRemoteAddress();
	
	short getRemotePort();
	
	PortAddr getLocalPortAddr();

	PortAddr getRemotePortAddr();

	AddressQuartet getAddressQuartet();

}