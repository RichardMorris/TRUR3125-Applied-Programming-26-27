package org.singsurf.jns3.data_link_layer;

import java.util.ArrayDeque;
import java.util.Queue;

import org.singsurf.jns3.GlobalWallClock;
import org.singsurf.jns3.GlobalWallClock.TickListener;
import org.singsurf.jns3.physical_layer.BlockingByteSender;
import org.singsurf.jns3.physical_layer.BlockingEndPoint;

/**
 * Sends frames to multiple ports.
 * De-multiplexes frames based on destination MAC address.
 * Buffers frames for each port to avoid blocking the sending thread.
 */
public class MultiBufferFrameSender implements FrameSender, TickListener {
	EthernetProtocol ethernetProtocol;
	
	private static class BufferedSender {
		Queue<EthernetFrame> queue = new ArrayDeque<>();
		BlockingByteSender sender;
	}
	BufferedSender buffers[];

	MultiBufferFrameSender(EthernetProtocol routerEthernetProtocol) {
		this.ethernetProtocol = routerEthernetProtocol;
		var numPorts = ethernetProtocol.getDevice().getNumPorts();
		buffers = new BufferedSender[numPorts];
		for(int i = 0; i < numPorts; i++) {
			buffers[i] = new BufferedSender();
		}
		GlobalWallClock.getInstance().addTickListener(GlobalWallClock.RELEASE, this);
	}
	
	@Override
	public void send(EthernetFrame frame) {
		ethernetProtocol.logSend(frame.toString());

		if(ethernetProtocol.getDevice().getNumPorts() == 1) {
			var fq = buffers[0];
			if(fq.sender.blocked()) {
				fq.queue.add(frame);
			} else {
				var bytes = frame.getBytes();
				fq.sender.send(bytes);
			}
			return;
		}
		var destMac = frame.getDestination();
		var srcMac = frame.getSource();
		var indicies = ethernetProtocol.getPortsForMacAddress(destMac,srcMac);
		
		if(indicies.size() == 0) {
			ethernetProtocol.logError("Destination MAC address " + destMac + " not found in any port mapping");
		}
		for(int i : indicies) {
			var fq = buffers[i];
			if(fq.sender.blocked()) {
				fq.queue.add(frame);
			} else {
				var bytes = frame.getBytes();
				fq.sender.send(bytes);
			}
		}
	}

	public void setByteSenders(BlockingEndPoint[] bep) {
		for(int i = 0; i < ethernetProtocol.getDevice().getNumPorts(); i++) {
			buffers[i].sender = bep[i];
		}
	}

	@Override
	public void onTick() {
		for(int i = 0; i < ethernetProtocol.getDevice().getNumPorts(); i++) {
			var fq = buffers[i];
			while(!fq.queue.isEmpty()) {
				if(!fq.sender.blocked()) {
					send(fq.queue.remove());
				} else {
					break;
				}
			}
		}
		
		// TODO Auto-generated method stub
		
	}	
}