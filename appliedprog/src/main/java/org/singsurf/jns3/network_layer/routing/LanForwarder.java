package org.singsurf.jns3.network_layer.routing;

import org.singsurf.jns3.generic_protocol.Protocol;
import org.singsurf.jns3.network_layer.IPPacket;
import org.singsurf.jns3.network_layer.IPProtocol;
import org.singsurf.jns3.network_layer.PacketHandler;
import org.singsurf.jns3.network_layer.PacketSender;

/**
 * Forwards IP packets to devices on the LAN.
 * <p>
 * Uni-cast packets to the device's own IP address are passed on to the next handler.
 * Uni-cast packets to devices matching the subnet mask are sent and no further handlers
 * are used.
 * Local multi-cast packets to the device's multi-cast address or limited multi-cast
 * address forwarded and pass to the next handler.  
 */
public class LanForwarder implements PacketHandler {

	Protocol protocol;
	PacketSender packetSender;

	LanForwarder(RoutingProtocol routingProtocol) {
		this.protocol = routingProtocol;
	}

	@Override
	public HandlerStatus handle(IPPacket packet) {
		var destIP = packet.getDestinationAddress();
		var device = protocol.getDevice();
		if(destIP.equals(device.getIPAddress())) {
			return HandlerStatus.CONTINUE;
		}
		if(device.getSubnetMask().matches(
				device.getIPAddress(), destIP)) {
			packetSender.send(packet);
			
			if(destIP.equals(device.getMulticastAddress()) 
					|| destIP.equals(IPProtocol.LIMITED_MULTICAST_ADDRESS)) {
					return HandlerStatus.CONTINUE;
			} else {
					return HandlerStatus.COMPLETED;
			}
		}
		return HandlerStatus.CONTINUE;
	}
}
