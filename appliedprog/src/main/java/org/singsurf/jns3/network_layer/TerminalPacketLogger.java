package org.singsurf.jns3.network_layer;

import java.util.ArrayList;
import java.util.List;

import org.singsurf.jns3.Jns3Logger;

/**
 * Terminal PacketHandler that can be used has the last handler to log messages.
 */
public class TerminalPacketLogger implements PacketHandler {
	String name;
	List<IPPacket> recivedPackets = new ArrayList<>();
	
	public TerminalPacketLogger(String name) {
		this.name = name;
	}

	public List<IPPacket> getReceivedPackets() {
		return recivedPackets;
	}
	
	public void clear() {
		recivedPackets.clear();
	}

	public int size() {
		return recivedPackets.size();
	}
	
	public IPPacket get(int index) {
		return recivedPackets.get(index);
	}

	@Override
	public HandlerStatus handle(IPPacket packet) {
		recivedPackets.add(packet);
		Jns3Logger.logRec(name, "Received packet: " + packet);
		return HandlerStatus.COMPLETED;
	}
	

}
