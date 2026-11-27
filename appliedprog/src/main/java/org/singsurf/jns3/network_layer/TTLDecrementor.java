package org.singsurf.jns3.network_layer;

import org.singsurf.jns3.Jns3Logger;
import org.singsurf.jns3.generic_protocol.ProtocolDelegator;
import org.singsurf.jns3.network_layer.icmp.ICMPMessage;
import org.singsurf.jns3.network_layer.icmp.ICMPProtocol;

/**
 * Decrements the TTL of received IP packets 
 * and handles expired packets by sending an ICMP error message.
 */
public class TTLDecrementor implements PacketReceiver {
	IPProtocol protocol;
	ProtocolDelegator<IPPacket> delegator;

	public TTLDecrementor(IPProtocol device, ProtocolDelegator<IPPacket> delegator) {
		this.protocol = device;
		this.delegator = delegator;
	}


	@Override
	public void receive(IPPacket packet) {
		packet.decrementTTL();
		if(packet.getTimeToLive() > 0) {
			delegator.receive(packet);
			return;
		}
		var errorMsg = ICMPMessage.createTTLExpired(packet);
		var errorPacket = new IPPacket(
			ICMPProtocol.IMCP_PROTOCOL, 64,
			protocol.device.getIPAddress(), packet.getSourceAddress(), 
			errorMsg.getBytes());
		Jns3Logger.logInfo(protocol.getName(), "Expired TTL "+packet);
		protocol.getPacketSender().send(errorPacket);
	}

}
