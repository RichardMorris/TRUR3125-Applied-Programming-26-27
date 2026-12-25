package org.singsurf.jns3.network_layer.icmp;

/**
 *  Default handler that logs the message.
 */
public class ICMPMessageLogger implements ICMPMessageHandler {
	ICMPProtocol protocol;
	
	public ICMPMessageLogger(ICMPProtocol prot) {
		this.protocol = prot;
	}
	
	@Override
	public HandlerStatus handle(ICMPMessage message) {
		protocol.logRec(message.toHeaderString());
		return HandlerStatus.COMPLETED;
	}

}
