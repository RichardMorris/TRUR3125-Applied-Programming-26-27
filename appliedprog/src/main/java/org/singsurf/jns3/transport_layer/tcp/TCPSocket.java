package org.singsurf.jns3.transport_layer.tcp;

import org.singsurf.jns3.generic_protocol.ProtocolReceiver;
import org.singsurf.jns3.hardware.NamedDevice;
import org.singsurf.jns3.network_layer.IPAddress;
import org.singsurf.jns3.network_layer.IPProtocol;
import org.singsurf.jns3.transport_layer.PolledSocket;
import org.singsurf.jns3.transport_layer.SocketMessage;

/**
 * A socket that can be used by applications
 * to send and receive TCP datagrams through the
 * {@link TCPProtocol}. 
 * Sockets can be created by applications 
 * and bound to a port and IP address.
 */
public class TCPSocket extends PolledSocket<SocketMessage> implements NamedDevice {
	public TCPProtocol tcpProtocol;
	protected State state = State.CLOSED;

	enum State {CLOSED, OPEN, HANGUP}


	TCPSocket(TCPProtocol protocol) {
		super(protocol);
		this.tcpProtocol = protocol;
		tcpProtocol.logInfo("Created socket " + this);
	}

	TCPSocket(String name, TCPProtocol protocol, ProtocolReceiver<SocketMessage> receiver) {
		super(protocol, receiver);
		this.tcpProtocol = protocol;
	}

	@Override 
	public String toString() {
		return "TCPSocket["+tcpProtocol.getName()+" "+state 
				+" "+ localAddress + " : " +  Short.toUnsignedInt(localPort)
				+", "+ getRemoteAddress() + " : " +  Short.toUnsignedInt(remotePort) + "]";
	}

	/**
	 * Not implemented for TCP sockets. Use {@link #send(String)} instead.
	 * @param message the message to send
	 */
	public void send(SocketMessage message) {
		tcpProtocol.logError("send(SocketMessage) Not implented fot TCP");
	}

	public void send(String message) {
		if(tcpProtocol == null) {
			tcpProtocol.logError("Socket is not bound to a controller");
		}
		if(remoteAddress == null) {
			tcpProtocol.logError("Socket is not bound to an address");
		}
		var msg = new SocketMessage(localAddress, localPort, remoteAddress, remotePort, message.getBytes());
		tcpProtocol.logSend(msg.toHeaderString());
		tcpProtocol.send(msg);
	}

	public void send(byte[] message) {
		if(tcpProtocol == null) {
			tcpProtocol.logError("Socket is not bound to a controller");
		}
		if(remoteAddress == null) {
			tcpProtocol.logError("Socket is not bound to an address");
		}
		var msg = new SocketMessage(localAddress, localPort, remoteAddress, remotePort, message);
		tcpProtocol.logSend(msg.toHeaderString());
		tcpProtocol.send(msg);
	}
	
	public String pollString() {
		var msg = poll();
		if(msg == null) {
			return null;
		}
		tcpProtocol.logRec(msg.toHeaderString());
		return new String(msg.getContents());
	}

	public byte[] pollBytes() {
		var msg = poll();
		if(msg == null) {
			return null;
		}
		tcpProtocol.logRec(msg.toHeaderString());
		return msg.getContents();
	}

	/**
	 * Closes the socket and unbinds it from the {@link TCPProtocol}.
	 */
	@Override
	public void close() {
		tcpProtocol.close(this);
	}

	public void hangup() {
		state = State.HANGUP;
	}

	/**
	 * Puts a server socket into listening mode.
	 * The remote IP address is set to the wildcard address, 0.0.0.0
	 * and the remote port is set to the local port number.
	 * And the socket is added to the TCPProtocol's bindings table 
	 * via the {@link TCPProtocol#connect(TCPSocket)} method.
	 */
	public void listen() {
		remotePort = 0;
		remoteAddress = IPProtocol.ANY_ADDRESS;
		tcpProtocol.listen(this);
		state = State.OPEN;
		tcpProtocol.logInfo("Socket listen " + this);
	}

	/**
	 * Accepts an incoming connection on a listening socket.
	 * Creates a new socket for the connection, opens it, and returns the socket.
	 * @param srcIP
	 * @param srcPort
	 * @return the new socket for the connection
	 */
	public TCPSocket accept(IPAddress srcIP, short srcPort) {
		var socket = tcpProtocol.socketFactory.createSocket(tcpProtocol.getName()+"-ACCEPT");
		socket.localAddress = localAddress;
		socket.localPort = localPort;
		socket.remoteAddress = srcIP;
		socket.remotePort = srcPort;
		tcpProtocol.accept(socket);
		socket.setState(State.OPEN);
		tcpProtocol.logInfo("Socket accepted " + socket);
		return socket;
	}

	/**
	 * Binds a server socket to a specific IP address and port number.
	 * @param localIP
	 * @param localPort
	 */
	@Override
	public void bind(IPAddress localIP, short localPort) {
		this.localPort = localPort;
		localAddress = localIP;
		tcpProtocol.bind(this);
		tcpProtocol.logInfo("Socket bound " + this);
	}

	
	/**
	 * Connects the socket to a remote IP address and port number.
	 * A new private port is allocated for the local end of the connection
	 * via the {@link TCPProtocol#getNewPrivatePort()} method,
	 * and the local IP address is set to the device's IP address.
	 * The socket is opened via the {@link TCPProtocol#connect(TCPSocket)} method,
	 * which adds the socket to the TCPProtocol's bindings table.
	 *
	 * @param remoteAddress The IP address of the remote host to connect to.
	 * @param remotePort The port number of the remote host to connect to.
	 */
	public void connect(IPAddress remoteAddress, short remotePort) {
		localPort = tcpProtocol.getNewPrivatePort();
		localAddress = tcpProtocol.getDevice().getIPAddress();
		this.remotePort = remotePort;
		this.remoteAddress = remoteAddress;
		tcpProtocol.connect(this);
		state = State.OPEN;
		tcpProtocol.logInfo("Socket connected " + this);
	}

	public boolean isClosed() {
		return state == State.CLOSED;
	}

	public boolean isHangup() {
		return state == State.HANGUP;
	}

	public State getState() {
		return state;
	}

	public void setState(State closed) {
		this.state = closed;
	}

}
