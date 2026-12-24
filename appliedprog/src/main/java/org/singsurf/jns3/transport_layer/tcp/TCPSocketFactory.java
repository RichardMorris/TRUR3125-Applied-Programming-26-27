package org.singsurf.jns3.transport_layer.tcp;

import org.singsurf.jns3.generic_protocol.ProtocolReceiver;
import org.singsurf.jns3.generic_protocol.SocketFactory;
import org.singsurf.jns3.transport_layer.SocketMessage;

public class TCPSocketFactory implements SocketFactory<TCPSocket> {
	TCPProtocol tcpProtocol;

	TCPSocketFactory(TCPProtocol protocol) {
		this.tcpProtocol = protocol;
	}

	@Override
	public TCPSocket createSocket(String name) {
		return new TCPSocket(tcpProtocol);
	}

	@Override
	public TCPSocket createSocket(String name, ProtocolReceiver<SocketMessage> receiver) {
		return new TCPSocket(name, tcpProtocol, receiver);
	}

}
