package org.singsurf.jns3.transport_layer.dhcp;

import org.singsurf.jns3.generic_protocol.HandlerStatus;
import org.singsurf.jns3.generic_protocol.ProtocolHandler;
import org.singsurf.jns3.network_layer.IPAddress;
import org.singsurf.jns3.network_layer.IPProtocol;
import org.singsurf.jns3.network_layer.routing.RoutingProtocol;
import org.singsurf.jns3.transport_layer.SocketMessage;

/**
 * Handles incoming DHCP Discover messages and sends DHCP Offer messages in response.
 * Local IP addresses are found from the {@link RoutingProtocol}.
 */
public class DiscoverHandler implements ProtocolHandler<DHCPMessage> {
	DHCPProtocol dhcpProtocol;

	public DiscoverHandler(DHCPProtocol dhcpProtocol) {
		this.dhcpProtocol = dhcpProtocol;
	}
	
	@Override
	public HandlerStatus handle(DHCPMessage message) {
		if(message.op != DHCPMessage.DHCP_OP_DISCOVER
				|| !message.siaddr.equals(IPProtocol.ANY_ADDRESS)) {
			return HandlerStatus.CONTINUE;
		}
		dhcpProtocol.logInfo("Received DHCP Discover message");
		IPAddress currentIP=message.getOption(DHCPMessage.OPT_REQ_IP).getDataAsIPAddress();
		if(currentIP == null) {
			dhcpProtocol.logError("No requested IP address in DHCP Discover message");
			return HandlerStatus.COMPLETED;
		}
		var device = dhcpProtocol.getDevice();
		var routingProtocol = device.getRoutingProtocol();
		var offerIP = routingProtocol.allocateLocalIP();
				
		DHCPMessage reply = DHCPMessage.createOfferMessage(
				device.getMACAddress(), 
				device.getIPAddress(), 
				offerIP,
				message,
				device.getSubnetMask(),
				device.getDnsServer());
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
		
		device.getArpProtocol().put(currentIP, message.getMacAddress());

		var sock = dhcpProtocol.factory.createSocket("DHCP Offer Socket");
		sock.bind(device.getIPAddress(), DHCPProtocol.DHCP_SERVER_PORT);
		sock.connect(IPProtocol.LIMITED_MULTICAST_ADDRESS, DHCPProtocol.DHCP_CLIENT_PORT);
		
		dhcpProtocol.offerSockets.put(message.getXid(), sock);
		
		dhcpProtocol.logInfo("Sending DHCP Offer message yiaddr " + reply.yiaddr);
		sock.send(sockMsg);
		return HandlerStatus.COMPLETED;
	}

}
