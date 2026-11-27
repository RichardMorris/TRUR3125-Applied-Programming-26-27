package org.singsurf.jns3.transport_layer.tcp;

import org.singsurf.jns3.generic_protocol.HandlerStatus;
import org.singsurf.jns3.generic_protocol.ProtocolHandler;
import org.singsurf.jns3.network_layer.IPPacket;

public class TCPPacketHandler implements ProtocolHandler<IPPacket> {
	SegmentReceiver segmentReceiver;
	public TCPPacketHandler(TCPProtocol tcpProtocol) {
		super();
		this.segmentReceiver = new SegmentReceiver(tcpProtocol);
	}

	@Override
	public HandlerStatus handle(IPPacket type) {
		if(type.getProtocol() != TCPProtocol.TCP_PROTOCOL) {
			return HandlerStatus.CONTINUE;
		}
		var segment = TCPSegment.fromPacket(type);
		segmentReceiver.receive(segment);
		return HandlerStatus.COMPLETED;
	}
}
