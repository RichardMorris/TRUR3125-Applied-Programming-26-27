package org.singsurf.jns3.transport_layer.dhcp;

import org.singsurf.jns3.generic_protocol.HandlerStatus;
import org.singsurf.jns3.generic_protocol.ProtocolHandler;
import org.singsurf.jns3.network_layer.IPProtocol;
import org.singsurf.jns3.network_layer.routing.RoutingProtocol;
import org.singsurf.jns3.transport_layer.SocketMessage;

/**
 * Handles incoming DHCP Request messages and sends DHCP Acknowledgment (ACK) messages 
 * in response.
 * It also updates the ARP table 
 * and allocates the public IP address to the device through the {@link RoutingProtocol}.
 */
public class RequestHandler implements ProtocolHandler<DHCPMessage> {
	DHCPProtocol dhcpProtocol;

	public RequestHandler(DHCPProtocol dhcpProtocol) {
		this.dhcpProtocol = dhcpProtocol;
	}
	
	@Override
	public HandlerStatus handle(DHCPMessage message) {
		if(message.op != DHCPMessage.DHCP_OP_DISCOVER 
				|| message.siaddr.equals(IPProtocol.ANY_ADDRESS)) {
			return HandlerStatus.CONTINUE;
		}
		var device = dhcpProtocol.getDevice();
		if(!device.getIPAddress().equals(message.getSiaddr())) {
			dhcpProtocol.logInfo("Requested IP address " + message.getSiaddr() + " does not match device IP address " + device.getIPAddress());
			return HandlerStatus.COMPLETED;
		}
		
		dhcpProtocol.logInfo("Received DHCP request message");

		DHCPMessage reply = DHCPMessage.createAckMessage(
				device.getMACAddress(), message, device.getSubnetMask(), device.getDnsServer());

//		UDPDatagram datagram = new UDPDatagram(
//				DHCPProtocol.DHCP_SERVER_PORT, 
//				DHCPProtocol.DHCP_CLIENT_PORT,  
//				reply.getBytes());
		var sockMsg = new SocketMessage(
				IPProtocol.ANY_ADDRESS, 
				DHCPProtocol.DHCP_SERVER_PORT, 
				IPProtocol.ANY_ADDRESS, 
				DHCPProtocol.DHCP_CLIENT_PORT, 
				reply.getBytes());
		
		// Send to socket that was created for this XID in the DiscoverHandler
		var sock = dhcpProtocol.offerSockets.get(message.getXid());
		if(sock == null) {
			dhcpProtocol.logError("No socket found for DHCP request with XID " + message.getXid());
			return HandlerStatus.COMPLETED;
		}
		dhcpProtocol.logInfo("Sending DCHP Acknowledge YIADDR "+ message.getYiaddr().toString());

		sock.send(sockMsg);
		sock.close();
		dhcpProtocol.offerSockets.remove(message.getXid());
		
		// Update ARP table with the mapping of the offered IP address to the client's MAC address
		device.getArpProtocol().remove(message.getCiaddr());
		
		device.getArpProtocol().put(message.yiaddr, message.getMacAddress());
		var routingProtocol = device.getRoutingProtocol();
		routingProtocol.allocatePublicIP(message.yiaddr);
		return HandlerStatus.COMPLETED;
	}

}
