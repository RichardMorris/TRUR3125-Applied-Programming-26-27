package org.singsurf.jns3.network_layer;

import java.util.List;

import org.singsurf.jns3.hardware.PC;

public class IPVisibilityHelper {

	public IPVisibilityHelper() {
	}

	public List<IPPacket> getFragments(PC pc1, IPPacket packet) {
		return pc1.getIPProtocol().packetSender.packetFragmentor.getFragments(packet);
	}

}
