package org.singsurf.jns3.generic_protocol;

import java.util.ArrayList;
import java.util.List;

/**
 * Delegates processing of a message to handlers
 * provided either by this protocol, or those provided
 * by a higher level protocol.
 * 
 * @param <T> container type for this protocol
 */
public class ProtocolDelegator<T extends ProtocolContainer> implements ProtocolReceiver<T> {
	List<ProtocolHandler<T>> handlers = new ArrayList<>();
	Protocol protocol;

	public ProtocolDelegator(Protocol prot) {
		this.protocol = prot;
	}
	
	@Override
	public void receive(T message) {
		for (var handler : handlers) {			
			var state = handler.handle(message);
			switch(state) {
			case HandlerStatus.Handled h -> { return; }
			case HandlerStatus.Ignored i -> { break; }
			case HandlerStatus.Invalid i -> {
				protocol.logError("Invalid message: " + i.reason());
				return;
				}
			default -> throw new IllegalArgumentException("Unexpected value: " + state);
			}
		}
		protocol.logError("No handler found for message: " + message);		
	}
	
	public void addHandler(ProtocolHandler<T> handler) {
		if(handler == null) {
			throw new IllegalArgumentException("Handler cannot be null");
		}
		var b = handlers.add(handler);
		if(!b) {
			protocol.logError("Failed to add handler: " + handler);
		}
	}
		
	public List<ProtocolHandler<T>> getHandlers() {
		return handlers;
	}
}
