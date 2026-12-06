package org.singsurf.jns3.transport_layer.udp;

import org.singsurf.jns3.Jns3Logger;
import org.singsurf.jns3.generic_protocol.ProtocolReceiver;
import org.singsurf.jns3.generic_protocol.ProtocolSocket;
import org.singsurf.jns3.hardware.NamedDevice;
import org.singsurf.jns3.network_layer.IPAddress;
import org.singsurf.jns3.transport_layer.PolledSocket;
import org.singsurf.jns3.transport_layer.tcp.TCPProtocol;
import org.singsurf.jns3.transport_layer.tcp.TCPSocket;

/**
 * A socket that can be used by applications
 * to send and receive UDP datagrams through the
 * {@link UDPController}. 
 * Sockets can be created by applications 
 * and bound to a port and IP address.
 */
public class DatagramSocket extends PolledSocket<UDPDatagram> implements NamedDevice {
	UDPController udpController;	
	UDPProtocol protocol;
	
	DatagramSocket(UDPProtocol protocol) {
		super(protocol.getName());
		this.protocol = protocol;
		this.udpController = ((UDPProtocol)protocol).udpController;
	}

	public DatagramSocket(UDPProtocol protocol, 
			ProtocolReceiver<UDPDatagram> receiver) {
		super(protocol.getName(), receiver);
		this.protocol = protocol;
		this.udpController = ((UDPProtocol)protocol).udpController;
	}


	public void send(UDPDatagram datagram) {
		if(udpController == null) {
			Jns3Logger.logError("DatagramSocket", "Socket is not bound to a controller");
		}
		udpController.sendDatagram(datagram,this);
	}

	/**
	 * Closes the socket and unbinds it from the {@link UDPController}.
	 */
	@Override
	public void close() {
		udpController.unbind(this);
	}

	/**
	 * Binds a server socket to a specific IP address and port number.
	 * @param localIP
	 * @param remotePort
	 */
	@Override
	public void bind(IPAddress localIP, short localPort) {
		this.localPort = localPort;
		localAddress = localIP;
		protocol.bind(this);
		if(LOG_MESSAGES)
			Jns3Logger.logInfo(name, "Socket bound " + this);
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
		localPort = localPort == -1 ? protocol.getNewPrivatePort() : localPort;
		localAddress = localAddress == null ? protocol.device.getIPAddress() : localAddress;
		this.remotePort = remotePort;
		this.remoteAddress = remoteAddress;
		protocol.connect(this);
		state = ProtocolSocket.State.OPEN;
		if(LOG_MESSAGES)
			Jns3Logger.logInfo(name, "Socket connected " + this);
	}

	
	@Override
	public String toString() {
		return "DatagramSocket["+name+" " + getLocalAddress() + ":" + Short.toUnsignedInt(getLocalPort())
				+ ", " + getRemoteAddress() + ":" + Short.toUnsignedInt(getRemotePort()) + "]";
	}
	
}
