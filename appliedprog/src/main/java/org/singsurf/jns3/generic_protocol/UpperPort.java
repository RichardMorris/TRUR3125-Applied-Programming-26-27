package org.singsurf.jns3.generic_protocol;

import java.util.List;

import org.singsurf.jns3.generic_protocol.visitors.ProtocolVisitor;

/**
 * A port on the upper side of a protocols allowing higher level
 * protocols to register their {@link ProtocolHandler} classes and query the 
 * {@link ProtocolSender} and callback {@link ProtocolReceiver}
 * @param <T> data carrier for this protocol.
 */

public interface UpperPort<T extends ProtocolContainer> {
	/**
	 * Register a {@link LowerAdapter}
	 * @param adapter
	 */
	public void register(LowerAdapter<T> adapter);

//	/**
//	 * Called after all handlers have been registered.
//	 * Adds a default handler that logs received frames.
//	 */
//	void finalise();

	/**
	 * Returns the list of child protocols for this protocol.
	 * Used by the {@link ProtocolVisitor} to recurse down the protocol tree.
	 * @return list of child protocols.
	 */
	List<LowerAdapter<T>> getChildProtocols();

}
