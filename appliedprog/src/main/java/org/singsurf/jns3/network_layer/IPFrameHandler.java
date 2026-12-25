package org.singsurf.jns3.network_layer;

import org.singsurf.jns3.data_link_layer.EthernetFrame;
import org.singsurf.jns3.data_link_layer.FrameHandler;
import org.singsurf.jns3.generic_protocol.ProtocolReceiver;

/**
 * Handles Ethernet frames that contain IP packets and passes them to a ProtocolReceiver.
 */
public class IPFrameHandler implements FrameHandler {
	public static boolean logMessages = false;
	ProtocolReceiver<IPPacket> receiver;
	IPProtocol ipProtocol;

	public IPFrameHandler(ProtocolReceiver<IPPacket> receiver, IPProtocol ipProtocol) {
		this.receiver = receiver;
		this.ipProtocol = ipProtocol;
	}

	@Override
	public HandlerStatus handle(EthernetFrame frame) {
		if(frame.getEtherType() != IPProtocol.ETHERTYPE) {
			return HandlerStatus.CONTINUE;
		}
		var payload = frame.getContents();
		if(payload.length < 20) {
			ipProtocol.logError("IP packet too short: " + payload.length);
			return HandlerStatus.COMPLETED;
		}
		if(payload[0]  != IPPacket.IPV4_ID) {
			var byteStr = String.format("%02X", payload[0]);
			ipProtocol.logError("Frame with IP EtherType but wrong version/headerlength: " + byteStr);
			return HandlerStatus.COMPLETED;
		}
		var packet = IPPacketExtractor.getInstance().extract(frame);
		if(logMessages) {
			if(logMessages) {
				ipProtocol.logRec( 
						frame.getSource().toString() +" -> " 
						+ frame.getDestination().toString() + " " + packet.toShortString());
			}
		}
		receiver.receive(packet);
		return HandlerStatus.COMPLETED;
	}
}
