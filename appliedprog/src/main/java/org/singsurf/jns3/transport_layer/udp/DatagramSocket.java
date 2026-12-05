package org.singsurf.jns3.transport_layer.udp;

import org.singsurf.jns3.Jns3Logger;
import org.singsurf.jns3.generic_protocol.ProtocolReceiver;
import org.singsurf.jns3.hardware.NamedDevice;
import org.singsurf.jns3.network_layer.IPAddress;
import org.singsurf.jns3.transport_layer.AddressQuartet;
import org.singsurf.jns3.transport_layer.PolledSocket;
import org.singsurf.jns3.transport_layer.PortAddr;

/**
 * A socket that can be used by applications
 * to send and receive UDP datagrams through the
 * {@link UDPController}. 
 * Sockets can be created by applications 
 * and bound to a port and IP address.
 */
public class DatagramSocket extends PolledSocket<UDPDatagram> implements NamedDevice {
	public UDPController udpController;	
	
	
	
	DatagramSocket(UDPProtocol protocol) {
		super(protocol);
		this.udpController = protocol.udpController;
	}

	public DatagramSocket(UDPProtocol protocol, 
			ProtocolReceiver<UDPDatagram> receiver) {
		super(protocol, receiver);
		this.udpController = protocol.udpController;
	}

	@Override 
	public String toString() {
		return "DatagramSocket ["+name+" " + getLocalAddress() + ":" + remotePort + "]";
	}

	public void send(UDPDatagram datagram) {
		if(udpController == null) {
			Jns3Logger.logError("DatagramSocket", "Socket is not bound to a controller");
		}
		if(remoteAddress == null) {
			Jns3Logger.logError("DatagramSocket", "Socket is not bound to an address");
		}
		udpController.sendDatagram(remoteAddress,remotePort,datagram);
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
	@Override
	public void bind(IPAddress ip, short boundPort) {
		remotePort = boundPort;
		remoteAddress = ip;
		udpController.bind(ip, boundPort, this);
	}

	@Override
	public void connect(IPAddress ip, short port) {
		// TODO Auto-generated method stub
		
	}

	@Override
	public AddressQuartet getAddressQuartet() {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public PortAddr getLocalPortAddr() {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public PortAddr getRemotePortAddr() {
		// TODO Auto-generated method stub
		return null;
	}
	
}
