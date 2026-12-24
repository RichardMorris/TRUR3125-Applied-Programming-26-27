package org.singsurf.jns3.transport_layer.udp;

import org.singsurf.jns3.generic_protocol.ProtocolReceiver;
import org.singsurf.jns3.generic_protocol.SocketFactory;
import org.singsurf.jns3.transport_layer.SocketMessage;

/**
 * A factory for creating {@link UDPSocket} instances.
 */
public class UDPSocketFactory implements SocketFactory<UDPSocket> {
	UDPController udpController;
	UDPProtocol udpProtocol;
	
	UDPSocketFactory(UDPProtocol udpProtocol) {
		super();
		this.udpProtocol = udpProtocol;
		this.udpController = udpProtocol.udpController;
	}

	@Override
	public UDPSocket createSocket(String name) {
		return new UDPSocket(udpProtocol);
	}

	@Override
	public UDPSocket createSocket(String name, ProtocolReceiver<SocketMessage> receiver) {
		return new UDPSocket(udpProtocol, receiver);
	}

}
