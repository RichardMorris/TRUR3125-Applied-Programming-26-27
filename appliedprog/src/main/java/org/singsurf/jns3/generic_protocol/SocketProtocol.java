package org.singsurf.jns3.generic_protocol;

import org.singsurf.jns3.network_layer.IPAddress;

public interface SocketProtocol<T extends ProtocolContainer> 
	extends Protocol, UpperSocketPort<T> {

	void connect(ProtocolSocket<T> tcpSocket);

	ProtocolSocket<T> createSocket(String string);

	IPAddress getIPAddress();

	void bind(ProtocolSocket<T> polledSocket);

}
