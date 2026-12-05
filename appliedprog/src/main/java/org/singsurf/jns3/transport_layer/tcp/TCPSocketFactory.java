package org.singsurf.jns3.transport_layer.tcp;

import org.singsurf.jns3.generic_protocol.ProtocolReceiver;
import org.singsurf.jns3.generic_protocol.SocketFactory;
import org.singsurf.jns3.transport_layer.PolledSocket;

public class TCPSocketFactory implements SocketFactory<SocketMessage> {
	TCPProtocol tcpProtocol;

	TCPSocketFactory(TCPProtocol protocol) {
		this.tcpProtocol = protocol;
	}

	@Override
	public TCPSocket createSocket(String name) {
		return new TCPSocket(tcpProtocol);
	}

	@Override
	public PolledSocket<SocketMessage> createSocket(String name, ProtocolReceiver<SocketMessage> receiver) {
		return new TCPSocket(name, tcpProtocol, receiver);
	}

}
