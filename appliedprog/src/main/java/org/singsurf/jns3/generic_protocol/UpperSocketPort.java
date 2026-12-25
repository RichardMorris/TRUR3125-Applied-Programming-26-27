package org.singsurf.jns3.generic_protocol;

import java.util.List;

import org.singsurf.jns3.generic_protocol.visitors.ProtocolVisitor;
import org.singsurf.jns3.transport_layer.ProtocolSocket;
import org.singsurf.jns3.transport_layer.SocketFactory;

/**
 * A port on the upper side of a protocols using sockets
 * allowing application and higher level protocols to register
 * <p>
 * Sockets are created by a {@link SocketFactory} and registered with the port.
 * 
 * @param <S> the type of socket used by the protocol.
 * @param <T> data carrier for this protocol.
 */

public interface UpperSocketPort<S extends ProtocolSocket, T extends ProtocolContainer> {
	/**
	 * Register a {@link LowerAdapter}
	 * @param adapter
	 */
	public void register(LowerSocketAdapter<S,T> adapter);
	
	/**
	 * Returns the list of child protocols for this protocol.
	 * Used by the {@link ProtocolVisitor} to recurse down the protocol tree.
	 * @return list of child protocols.
	 */
	List<LowerSocketAdapter<S,T>> getChildProtocols();
}
