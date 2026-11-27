package org.singsurf.jns3.transport_layer.tcp;

import java.util.Random;

import org.singsurf.jns3.Jns3Logger;
import org.singsurf.jns3.generic_protocol.ProtocolReceiver;
import org.singsurf.jns3.transport_layer.tcp.TCPProtocol.PortAddr;

public class SegmentReceiver implements ProtocolReceiver<TCPSegment> {
	TCPProtocol tcpProtocol;
	Random random = new Random();

	public SegmentReceiver(TCPProtocol tcpProtocol) {
		this.tcpProtocol = tcpProtocol;
	}

	@Override
	public void receive(TCPSegment datagram) {
		if(datagram.isSYN()) {
			if(datagram.isACK()) {
				receiveSynAck(datagram);
			} else {
				receiveSyn(datagram);
			}
		} else if(datagram.isPSH()) {
			if(!datagram.isACK()) {
				Jns3Logger.logError(tcpProtocol.getName(), "PSH segment without ACK");
			} else {
				receivePsh(datagram);
			}
		} else if(datagram.getFlags() ==  TCPSegment.FLAG_ACK) {
			receiveAck(datagram);
		} else {
			Jns3Logger.logError(tcpProtocol.getName(), "Unknown TCP segment type: " + datagram);
		}
	}

	private void receiveSyn(TCPSegment datagram) {
		var portAddr = new PortAddr(
				datagram.getPseudoHeader().sourceIP(), 
				datagram.getSourcePort());
		
		var ent = tcpProtocol.channels.get(portAddr);
		if(ent != null) {
			Jns3Logger.logError(tcpProtocol.getName(), "Dupe SYN received for " + portAddr);
			return;
		}

		var tcb = new TransmissionControlBlock(tcpProtocol, datagram.getFlippedAddressQuartet());
		tcpProtocol.channels.put(portAddr, tcb);
		tcb.receiveSyn(datagram);
	}

	private void receiveAck(TCPSegment datagram) {
		var portAddr = new PortAddr(
				datagram.getPseudoHeader().sourceIP(), 
				datagram.getSourcePort());
		
		var sv = tcpProtocol.channels.get(portAddr);
		if(sv == null) {
			Jns3Logger.logError(tcpProtocol.getName(), "No client view found for SYN-ACK from " + portAddr);
			return;
		}
		sv.receiveAck(datagram);
	}

	void receivePsh(TCPSegment datagram) {
		var portAddr = new PortAddr(
				datagram.getPseudoHeader().sourceIP(), 
				datagram.getSourcePort());
		
		var sv = tcpProtocol.channels.get(portAddr);
		if(sv == null) {
			Jns3Logger.logError(tcpProtocol.getName(), "No client view found for SYN-ACK from " + portAddr);
			return;
		}
		sv.receivePsh(datagram);
	}

	private void receiveSynAck(TCPSegment segment) {
		var portAddr = new PortAddr(
				segment.getPseudoHeader().sourceIP(), 
				segment.getSourcePort());
		var cv = tcpProtocol.channels.get(portAddr);
		if(cv == null) {
			Jns3Logger.logError(tcpProtocol.getName(), "No client view found for SYN-ACK from " + portAddr);
			return;
		}
		cv.receiveSynAck(segment);
	}

}
