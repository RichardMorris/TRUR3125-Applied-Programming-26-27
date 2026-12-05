package org.singsurf.jns3.transport_layer;

import java.util.ArrayDeque;
import java.util.Queue;

import org.singsurf.jns3.Jns3Logger;
import org.singsurf.jns3.generic_protocol.ProtocolContainer;
import org.singsurf.jns3.generic_protocol.ProtocolReceiver;
import org.singsurf.jns3.generic_protocol.ProtocolSocket;
import org.singsurf.jns3.generic_protocol.SocketFactory;
import org.singsurf.jns3.generic_protocol.SocketProtocol;
import org.singsurf.jns3.network_layer.IPAddress;
import org.singsurf.jns3.network_layer.IPProtocol;
import org.singsurf.jns3.transport_layer.tcp.TCPProtocol;
import org.singsurf.jns3.transport_layer.tcp.TCPSocket;
import org.singsurf.jns3.transport_layer.udp.UDPController;

/**
 * A socket that can be used by applications to send 
 * and receive UDP/TCP datagrams.
 * <p>
 * The socket maintains an internal queue of received datagrams,
 * which can be retrieved using the {@link #poll()} method.
 * <p>
 * Sockets can be created by applications using a {@link SocketFactory}.
 * <p>
 * Sockets are identified by ip address and port number,
 * which are be set using the {@link #bind(IPAddress, short)} method.
 * @param <T>
 */
public abstract class PolledSocket<T extends ProtocolContainer> implements ProtocolSocket<T> {
	public static boolean LOG_MESSAGES = false;

	protected final String name;
	protected final Queue<T> queue = new ArrayDeque<>();
	protected final ProtocolReceiver<T> receiver;
	protected final SocketProtocol<T> protocol;
	protected short remotePort;
	protected IPAddress remoteAddress;

	protected IPAddress localAddress;

	protected short localPort;

	protected ProtocolSocket.State state = ProtocolSocket.State.CLOSED;

	/**
	 * Creates a new ProtocolSocket with the given name.
	 * @param name used for logging purposes.
	 */

	protected PolledSocket(SocketProtocol<T> protocol) {
		this.name = protocol.getName();
		this.protocol = protocol;
		this.receiver = null;
	}

	public PolledSocket(SocketProtocol<T> protocol, ProtocolReceiver<T> receiver) {
		this.name = protocol.getName();
		this.protocol = protocol;
		this.receiver = receiver;
	}

	/**
	 * Sends a datagram through the socket.
	 * 
	 * @param datagram message to send
	 */
	@Override
	public abstract void send(T datagram);

	/**
	 * Receives a datagram from the socket.
	 * If the socket has a receiver, the datagram is passed to the receiver's receive method,
	 * otherwise the datagram is added to the socket's internal queue
	 * and can be retrieved using the {@link #poll()} method.
	 * @param datagram the datagram to receive
	 */
	@Override
	public void receive(T datagram) {
		var len = Math.min(datagram.toString().length(), 200);
		if(LOG_MESSAGES)
			Jns3Logger.logInfo(name, "Received datagram " + datagram.toString().substring(0, len));
		if(receiver != null) {
			receiver.receive(datagram);
		} else {
			queue.add(datagram);
		}
	}

	/**
	 * Polls the socket for an in bound datagram. If no datagram is available, returns null.
	 * @return the next datagram in the queue, or null if no datagram is available.
	 */
	public T poll() {
		return queue.poll();
	}


	public boolean isEmpty() {
		return queue.isEmpty();
	}

	/**
	 * Closes the socket and unbinds it from the {@link UDPController}.
	 */
	@Override
	public abstract void close();

	/**
	 * Binds a server socket to a specific IP address and port number.
	 * @param remoteIP
	 * @param remotePort
	 */
	@Override
	public void bind(IPAddress remoteIP, short remotePort) {
		localPort = remotePort;
		localAddress = remoteIP;
		Jns3Logger.logInfo(name, "Socket bound " + this);
	}

	/**
	 * Connects the socket to a remote IP address and port number.
	 * A new private port is allocated for the local end of the connection
	 * via the {@link TCPProtocol#getNewPrivatePort()} method,
	 * and the local IP address is set to the device's IP address.
	 * The socket is opened via the {@link TCPProtocol#open(TCPSocket)} method,
	 * which adds the socket to the TCPProtocol's bindings table.
	 *
	 * @param remoteAddress The IP address of the remote host to connect to.
	 * @param remotePort The port number of the remote host to connect to.
	 */
	public void connect(IPAddress remoteAddress, short remotePort) {
		var privatePort = protocol.getNewPrivatePort();
		localPort = privatePort;
		localAddress = protocol.getIPAddress();
		this.remotePort = remotePort;
		this.remoteAddress = remoteAddress;
		protocol.open(this);
		state = ProtocolSocket.State.OPEN;
		Jns3Logger.logInfo(name, "Socket connected " + this);
	}

	/**
	 * Binds a server socket to a specific IP address and port number.
	 * @param remoteIP
	 * @param remotePort
	 */
	public void bind(IPAddress remoteIP, short remotePort, ProtocolSocket<T> tcpSocket) {
		localPort = remotePort;
		localAddress = remoteIP;
		Jns3Logger.logInfo(name, "Socket bound " + this);
	}

	/**
	 * Puts a server socket into listening mode.
	 * The remote IP address is set to the wildcard address, 0.0.0.0
	 * and the remote port is set to the local port number.
	 * And the socket is added to the TCPProtocol's bindings table 
	 * via the {@link TCPProtocol#open(TCPSocket)} method.
	 */
	public void listen(ProtocolSocket<T> tcpSocket) {
		remotePort = 0;
		remoteAddress = IPProtocol.ANY_ADDRESS;
		protocol.listen(tcpSocket);
		state = ProtocolSocket.State.OPEN;
		Jns3Logger.logInfo(name, "Socket listen " + this);
	}

	/**
	 * Accepts an incoming connection on a listening socket.
	 * Creates a new socket for the connection, opens it, and returns the socket.
	 * @param srcIP
	 * @param srcPort
	 * @return the new socket for the connection
	 */
	public ProtocolSocket<T> accept(IPAddress srcIP, short srcPort) {
		var socket =  protocol.createSocket(name+"-ACCEPT");
		socket.setLocalAddress(localAddress);
		socket.setLocalPort(localPort);
		socket.setRemoteAddress(srcIP);
		socket.setRemotePort(srcPort);
		protocol.open(socket);
		socket.setState(ProtocolSocket.State.OPEN);
		Jns3Logger.logInfo(name, "Socket accepted " + socket);
		return socket;
	}


	@Override
	public String getName() {
		return name;
	}

	@Override
	public short getLocalPort() {
		return remotePort;
	}

	public void setLocalPort(short localPort) {
		this.localPort = localPort;
	}

	@Override
	public IPAddress getLocalAddress() {
		return remoteAddress;
	}

	public void setLocalAddress(IPAddress localAddress) {
		this.localAddress = localAddress;
	}


	@Override
	public void setRemoteAddress(IPAddress remoteAddress) {
		this.remoteAddress = remoteAddress;		
	}

	@Override
	public void setRemotePort(short remotePort) {
		this.remotePort = remotePort;
	}


	public PortAddr getRemotePortAddr() {
		return new PortAddr(remoteAddress, remotePort);
	}

	public PortAddr getLocalPortAddr() {
		return new PortAddr(localAddress, localPort);
	}

	public AddressQuartet getAddressQuartet() {
		return new AddressQuartet(localAddress, localPort, remoteAddress, remotePort);
	}

	public boolean isClosed() {
		return state == ProtocolSocket.State.CLOSED;
	}

	public boolean isHangup() {
		return state == ProtocolSocket.State.HANGUP;
	}

	public State getState() {
		return state;
	}

	public void setState(State state) {
		this.state = state;
	}


	


}
