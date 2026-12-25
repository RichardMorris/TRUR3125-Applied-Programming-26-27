package org.singsurf.jns3.transport_layer;

import org.singsurf.jns3.generic_protocol.ProtocolReceiver;

/**
 * A abstract factory for creating {@link PolledSocket} instances.
 * @param <S> the type of socket created by this factory
 */
public interface SocketFactory<S extends ProtocolSocket> {
	
	/**
	 * Creates a new socket.
	 * @param name the name of the socket
	 * @return a new socket
	 */
	S createSocket(String name); 

	/**
	 * Creates a new socket with a protocol receiver.
	 * @param name the name of the socket
	 * @param receiver the protocol receiver
	 * @return a new socket
	 */
	S createSocket(String name, ProtocolReceiver<SocketMessage> receiver);
}
