package org.singsurf.jns3.transport_layer.tcp;

import org.singsurf.jns3.Jns3Logger;
import org.singsurf.jns3.generic_protocol.PolledSocket;
import org.singsurf.jns3.generic_protocol.ProtocolReceiver;
import org.singsurf.jns3.hardware.NamedDevice;
import org.singsurf.jns3.hardware.ProtocolDevice;
import org.singsurf.jns3.network_layer.IPAddress;
import org.singsurf.jns3.network_layer.IPProtocol;
import org.singsurf.jns3.transport_layer.tcp.TCPProtocol.PortAddr;

/**
 * A socket that can be used by applications
 * to send and receive TCP datagrams through the
 * {@link TCPProtocol}. 
 * Sockets can be created by applications 
 * and bound to a port and IP address.
 */
public class TCPSocket extends PolledSocket<SocketMessage> implements NamedDevice {
	TCPProtocol tcpProtocol;
	IPAddress localAddress;
	short localPort;
	enum State {CLOSED, OPEN, CLOSING};
	State state = State.CLOSED;
	
	TCPSocket(String name, TCPProtocol protocol) {
		super(name);
		this.tcpProtocol = protocol;
		Jns3Logger.logInfo(name, "Created socket " + this);
	}

	TCPSocket(String name, TCPProtocol tcpProtocol2, ProtocolReceiver<SocketMessage> receiver) {
		super(name, receiver);
		this.tcpProtocol = tcpProtocol2;
	}

	/**
	 * Connects the socket to a remote IP address and port number.
	 * A new private port is allocated for the local end of the connection
	 * via the {@link ProtocolDevice#getNewPrivatePort()} method,
	 * and the local IP address is set to the device's IP address.
	 * The socket is opened via the {@link TCPProtocol#open(TCPSocket)} method,
	 * which adds the socket to the TCPProtocol's bindings table.
	 *
	 * @param remoteAddress The IP address of the remote host to connect to.
	 * @param remotePort The port number of the remote host to connect to.
	 */
	public void connect(IPAddress remoteAddress, short remotePort) {
		var privatePort = tcpProtocol.getNewPrivatePort();
		localPort = privatePort;
		localAddress = tcpProtocol.device.getIPAddress();
		port = remotePort;
		address = remoteAddress;
		tcpProtocol.open(this);
		state = State.OPEN;
		Jns3Logger.logInfo(name, "Socket connected " + this);
	}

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
	 * Puts a server socket into listening mode.
	 * The remote IP address is set to the wildcard address, 0.0.0.0
	 * and the remote port is set to the local port number.
	 * And the socket is added to the TCPProtocol's bindings table 
	 * via the {@link TCPProtocol#open(TCPSocket)} method.
	 */
	public void listen() {
		port = 0;
		address = IPProtocol.ANY_ADDRESS;
		tcpProtocol.listen(this);
		state = State.OPEN;
		Jns3Logger.logInfo(name, "Socket listen " + this);
	}

	/**
	 * Accepts an incoming connection on a listening socket.
	 * Creates a new socket for the connection, opens it, and returns the socket.
	 * @param srcIP
	 * @param srcPort
	 * @return the new socket for the connection
	 */
	public TCPSocket accept(IPAddress srcIP, short srcPort) {
		var socket =  tcpProtocol.socketFactory.createSocket(name+"-ACCEPT");
		socket.localAddress = localAddress;
		socket.localPort = localPort;
		socket.address = srcIP;
		socket.port = srcPort;
		tcpProtocol.open(socket);
		socket.state = State.OPEN;
		Jns3Logger.logInfo(name, "Socket accepted " + socket);
		return socket;
	}

	@Override 
	public String toString() {
		return "TCPSocket["+name+" "+state 
				+" "+ localAddress + " : " +  Short.toUnsignedInt(localPort)
				+", "+ getAddress() + " : " +  Short.toUnsignedInt(port) + "]";
	}

	/**
	 * Not implemented for TCP sockets. Use {@link #send(String)} instead.
	 * @param message the message to send
	 */
	public void send(SocketMessage message) {
		Jns3Logger.logError(tcpProtocol.getName(), "send(SocketMessage) Not implented fot TCP");
	}

	public void send(String message) {
		if(tcpProtocol == null) {
			Jns3Logger.logError(name, "Socket is not bound to a controller");
		}
		if(address == null) {
			Jns3Logger.logError(name, "Socket is not bound to an address");
		}
		var msg = new SocketMessage(localAddress, localPort, address, port, message.getBytes());
		Jns3Logger.logSend(name, msg.toHeaderString());
		tcpProtocol.send(msg);
	}

	public void send(byte[] message) {
		if(tcpProtocol == null) {
			Jns3Logger.logError(name, "Socket is not bound to a controller");
		}
		if(address == null) {
			Jns3Logger.logError(name, "Socket is not bound to an address");
		}
		var msg = new SocketMessage(localAddress, localPort, address, port, message);
		Jns3Logger.logSend(name, msg.toHeaderString());
		tcpProtocol.send(msg);
	}
	
	public String pollString() {
		var msg = poll();
		if(msg == null) {
			return null;
		}
		Jns3Logger.logRec(name, msg.toHeaderString());
		return new String(msg.getContents());
	}

	public byte[] pollBytes() {
		var msg = poll();
		if(msg == null) {
			return null;
		}
		Jns3Logger.logRec(name, msg.toHeaderString());
		return msg.getContents();
	}

	/**
	 * Closes the socket and unbinds it from the {@link TCPProtocol}.
	 */
	@Override
	public void close() {
		tcpProtocol.close(this);
	}

	public PortAddr getRemotePortAddr() {
		return new PortAddr(address, port);
	}

	public PortAddr getLocalPortAddr() {
		return new PortAddr(localAddress, localPort);
	}

	public void closing() {
		state = State.CLOSING;
	}

	public boolean isClosing() {
		return state == State.CLOSING;
	}

	public AddressQuartet getAddressQuartet() {
		return new AddressQuartet(localAddress, localPort, address, port);
	}

	public boolean isClosed() {
		return state == State.CLOSED;
	}
}
