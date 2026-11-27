package org.singsurf.jns3.network_layer.icmp;

import org.singsurf.jns3.Jns3Logger;
import org.singsurf.jns3.generic_protocol.HandlerStatus;
import org.singsurf.jns3.hardware.AddressableDevice;
import org.singsurf.jns3.network_layer.IPPacket;
import org.singsurf.jns3.network_layer.PacketSender;

/**
 * Replies to ping/traceroute requests. Displays a message
 * on the terminal.
 */
public class PingRequestHandler implements ICMPMessageHandler {
	String name;
	AddressableDevice device;
	PacketSender sender;
	
	public PingRequestHandler(AddressableDevice addr, PacketSender sender) {
		this.name = addr.getName();
		this.device = addr;
		this.sender = sender;
	}


	public PingRequestHandler(AddressableDevice addr) {
		this.name = addr.getName();
		this.device = addr;
	}

	

	public void setSender(PacketSender sender) {
		this.sender = sender;
	}


	private void handle2(ICMPMessage message) {
		var sourceAddress = message.getPsudoHeader().sourceIP();
		var destinationAddress = message.getPsudoHeader().destIP();
		if(destinationAddress.equals(device.getIPAddress())) {
			Jns3Logger.logRec(name, 
					"Received ping request from " + sourceAddress 
					+ " " + message.toString()
					+ " TTL: " + message.getPsudoHeader().ttl() + " ticks");

			// Create an ICMP Echo Reply message
			ICMPMessage replyMessage = new ICMPMessage(ICMPMessage.PING_REPLY_TYPE, (byte) 0, 
					(short) message.getIdentifier(),  (short) message.getSequenceNumber());
			IPPacket replyPacket = new IPPacket(
					ICMPProtocol.IMCP_PROTOCOL, 64, 
					device.getIPAddress(), sourceAddress,
					replyMessage.getBytes());
			sender.send(replyPacket);
		} else {
			Jns3Logger.logError(name, "Received ping request not for this host: " + message);
		}
		
	}

	@Override
	public HandlerStatus handle(ICMPMessage message) {
		if (message.getType() != 8) {
			return HandlerStatus.CONTINUE;
		}
		handle2(message);
			// Forward the packet to the next hop

		return HandlerStatus.COMPLETED;
	}


}
