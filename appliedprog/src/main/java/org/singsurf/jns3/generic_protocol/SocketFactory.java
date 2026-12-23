package org.singsurf.jns3.generic_protocol;

import org.singsurf.jns3.transport_layer.PolledSocket;

/**
 * A abstract factory for creating {@link PolledSocket} instances.
 * @param <T> data carrier for the protocol.
 */
public interface SocketFactory<S extends ProtocolSocket<T>, T extends ProtocolContainer> {
	
	S createSocket(String name); 

	S createSocket(String name, ProtocolReceiver<T> receiver);
}
