package org.singsurf.jns3.transport_layer;

import org.singsurf.jns3.generic_protocol.ProtocolReceiver;

/**
 * A abstract factory for creating {@link PolledSocket} instances.
 * @param <T> data carrier for the protocol.
 */
public interface SocketFactory<S extends ProtocolSocket> {
	
	S createSocket(String name); 

	S createSocket(String name, ProtocolReceiver<SocketMessage> receiver);
}
