package org.singsurf.jns3.generic_protocol;

import org.singsurf.jns3.generic_protocol.visitors.ProtocolVisitor;
import org.singsurf.jns3.network_layer.IPPacket;
import org.singsurf.jns3.network_layer.IPProtocol;
import org.singsurf.jns3.transport_layer.ProtocolSocket;
import org.singsurf.jns3.transport_layer.SocketFactory;

/**
 * An adapter on the lower side of a protocols handling code.
 * @param <S> the type of socket used by the protocol.
 * @param <T> the type of container used by the protocol.
 */
public interface LowerSocketAdapter<S extends ProtocolSocket, T extends ProtocolContainer> {


	/**
	 * Sets the factory used to create sockets
	 * @param factory the factory to use to create sockets
	 */
	public void setSocketFactory(SocketFactory<S> factory);
	
	/**
	 * Accepts a visitor for the lower level protocol, and attempts 
	 * to convert the container to the protocols data type.
	 * If the data can be extracted the one of the visitors visit methods
	 * should be called, for the IPProtocol would call
	 * {@link ProtocolVisitor#visit(IPProtocol, IPPacket)}.
	 * via the code {@code visitor.visit(this, packet)}.
	 * If the data cannot be extracted the method should return {@code null}.
	 * @param <R> the return type of the visitor.
	 * @param visitor the visitor to accept.
	 * @param container the data carrier for the lower level protocol.
	 * @return the return value of the visitor's visit method or {@code null} if
	 * the container could not be converted to the protocols data type.
	 * @since week 18
	 */
	public default <R> R accept(ProtocolVisitor<R> visitor, T container) {
		return null;
	}

}
