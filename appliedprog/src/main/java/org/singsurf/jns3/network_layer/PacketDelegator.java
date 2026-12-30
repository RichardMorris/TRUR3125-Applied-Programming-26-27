package org.singsurf.jns3.network_layer;

import org.singsurf.jns3.generic_protocol.Protocol;
import org.singsurf.jns3.generic_protocol.ProtocolDelegator;

/**
 * A delegator for inbound IP packets.
 */
public class PacketDelegator extends ProtocolDelegator<IPPacket> implements PacketReceiver {

	public PacketDelegator(Protocol prot) {
		super(prot);
	}
 
}
