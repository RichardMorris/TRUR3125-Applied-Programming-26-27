package org.singsurf.jns3.transport_layer.udp;

import org.singsurf.jns3.Jns3Logger;
import org.singsurf.jns3.generic_protocol.ProtocolReceiver;
import org.singsurf.jns3.generic_protocol.UpperSocketPort;
import org.singsurf.jns3.hardware.NamedDevice;
import org.singsurf.jns3.transport_layer.PolledSocket;

/**
 * A socket that can be used by applications
 * to send and receive UDP datagrams through the
 * {@link UDPController}. 
 * Sockets can be created by applications 
 * and bound to a port and IP address.
 */
public class DatagramSocket extends PolledSocket<UDPDatagram> implements NamedDevice {
	public UDPController udpController;	
	
	DatagramSocket(UpperSocketPort<UDPDatagram> protocol) {
		super(protocol);
		this.udpController = ((UDPProtocol)protocol).udpController;
	}

	public DatagramSocket(UpperSocketPort<UDPDatagram> protocol, 
			ProtocolReceiver<UDPDatagram> receiver) {
		super(protocol, receiver);
		this.udpController = ((UDPProtocol)protocol).udpController;
	}


	public void send(UDPDatagram datagram) {
		if(udpController == null) {
			Jns3Logger.logError("DatagramSocket", "Socket is not bound to a controller");
		}
//		if(remoteAddress == null) {
//			Jns3Logger.logError("DatagramSocket", "Socket is not bound to an address");
//		}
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
	 * Binds the socket to a specific IP address and port number.
	 * @param ip
	 * @param boundPort
	 */
//	@Override
//	public void bind(IPAddress ip, short boundPort) {
//		remotePort = boundPort;
//		remoteAddress = ip;
//		udpController.bind(ip, boundPort, this);
//	}
//
//	@Override
//	public void connect(IPAddress ip, short port) {
//		// TODO Auto-generated method stub
//		
//	}

	@Override
	public String toString() {
		return "DatagramSocket["+name+" " + getLocalAddress() + ":" + Short.toUnsignedInt(getLocalPort())
				+ ", " + getRemoteAddress() + ":" + Short.toUnsignedInt(getRemotePort()) + "]";
	}
	
}
