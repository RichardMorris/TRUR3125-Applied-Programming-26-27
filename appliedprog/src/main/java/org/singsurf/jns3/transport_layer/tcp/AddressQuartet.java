package org.singsurf.jns3.transport_layer.tcp;

import org.singsurf.jns3.network_layer.IPAddress;
import org.singsurf.jns3.transport_layer.tcp.TCPProtocol.PortAddr;
public record AddressQuartet(
		IPAddress localIP, short localPort, 
		IPAddress remoteIP, short remotePort) {

	public PortAddr getLocalPortAddr() {
		return new PortAddr(localIP, localPort);
	}
	
	public PortAddr getRemotePortAddr() {
		return new PortAddr(remoteIP, remotePort);
	}

	@Override
	public String toString() {
		return "[" + localIP + " : " + Short.toUnsignedInt(localPort) + ", " 
				+ remoteIP + " : " + Short.toUnsignedInt(remotePort) + "]";
	}

	public AddressQuartet fliped() {
		return new AddressQuartet(remoteIP, remotePort, localIP, localPort);
	}
	
	
}
