package org.singsurf.jns3.generic_protocol;

/**
 * Defines methods that attempt to handle containers
 * from a (lower level) protocol. These handlers
 * are typically called by a {@link ProtocolDelegator}.
 * <p>
 * Since Week 21, an two state enum is used for the return type.
 * The invalid state is no longer used, instead the handler
 * should log an error and return COMPLETED.
 * 
 * @param <T> The container type.
 */
public interface ProtocolHandler<T extends ProtocolContainer> {
	
	/**
	 * The return type of the protocol.
	 */
	public enum HandlerStatus {
		/**
		 * Indicates the container has been handled completely
		 * and no further processing is needed.
		 */
		COMPLETED,
		/**
		 * Indicated that the handler could not handle the 
		 * container and it should be passed to subsequent handlers.
		 */
		CONTINUE;
	}

	/**
	 * Attempt to handle the message.
	 * @param type the container type.
	 * @return one of HANDLED, IGNORED or Invalid.
	 */
	public HandlerStatus handle(T type);
	
}
