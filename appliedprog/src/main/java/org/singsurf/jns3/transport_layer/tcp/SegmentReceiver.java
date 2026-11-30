package org.singsurf.jns3.transport_layer.tcp;

import java.util.Random;

import org.singsurf.jns3.Jns3Logger;
import org.singsurf.jns3.generic_protocol.ProtocolReceiver;
import org.singsurf.jns3.transport_layer.tcp.TCPProtocol.PortAddr;

/**
 * Receives TCP segments from the {@link TCPProtocol} and dispatches them to the appropriate
 * {@link TransmissionControlBlock} for processing.
 */
public class SegmentReceiver implements ProtocolReceiver<TCPSegment> {
	TCPProtocol tcpProtocol;
	Random random = new Random();

	public SegmentReceiver(TCPProtocol tcpProtocol) {
		this.tcpProtocol = tcpProtocol;
	}

	@Override
	public void receive(TCPSegment datagram) {
		Jns3Logger.logRec(tcpProtocol.getName(), "Received: " + datagram.toHeaderString());
		var portAddr = new PortAddr(
				datagram.getPseudoHeader().sourceIP(), 
				datagram.getSourcePort());

		if(datagram.isSYN()) {
			if(datagram.isACK()) {
				receiveSynAck(datagram, portAddr);
			} else {
				receiveSyn(datagram, portAddr);
			}
		} else if(datagram.isPSH()) {
			if(!datagram.isACK()) {
				Jns3Logger.logError(tcpProtocol.getName(), "PSH segment without ACK");
			} else {
				receivePsh(datagram, portAddr);
			}
		} else if(datagram.isFIN()) {
			if(!datagram.isACK()) {
				receiveFin(datagram, portAddr);
			} else {
				receiveFinAck(datagram, portAddr);
			}
		} else if(datagram.isACK()) {
			receiveAck(datagram, portAddr);
		} else if(datagram.getFlags() ==  TCPSegment.FLAG_ACK) {
			receiveAck(datagram, portAddr);
		} else {
			Jns3Logger.logError(tcpProtocol.getName(), "Unknown TCP segment type: " + datagram);
		}
	}

	private void receiveFinAck(TCPSegment datagram, PortAddr portAddr) {
		var tcb = tcpProtocol.channels.get(portAddr);
		if(tcb == null) {
			Jns3Logger.logError(tcpProtocol.getName(), "No transmission control block found for SYN-ACK from " + portAddr);
			return;
		}
		tcb.receiveFinAck(datagram);
	}

	private void receiveFin(TCPSegment datagram, PortAddr portAddr) {
		var tcb = tcpProtocol.channels.get(portAddr);
		if(tcb == null) {
			Jns3Logger.logError(tcpProtocol.getName(), "No transmission control block found for SYN-ACK from " + portAddr);
			return;
		}
		tcb.receiveFin(datagram);
	}

	private void receiveSyn(TCPSegment datagram, PortAddr portAddr) {		
		var ent = tcpProtocol.channels.get(portAddr);
		if(ent != null) {
			Jns3Logger.logError(tcpProtocol.getName(), "Dupe SYN received for " + portAddr);
			return;
		}

		var tcb = new TransmissionControlBlock(tcpProtocol, datagram.getFlippedAddressQuartet());
		tcpProtocol.channels.put(portAddr, tcb);
		tcb.receiveSyn(datagram);
	}

	private void receiveAck(TCPSegment datagram, PortAddr portAddr) {
		var sv = tcpProtocol.channels.get(portAddr);
		if(sv == null) {
			Jns3Logger.logError(tcpProtocol.getName(), "No transmission control block found for SYN-ACK from " + portAddr);
			return;
		}
		sv.receiveAck(datagram);
	}

	void receivePsh(TCPSegment datagram, PortAddr portAddr) {
		var sv = tcpProtocol.channels.get(portAddr);
		if(sv == null) {
			Jns3Logger.logError(tcpProtocol.getName(), "No transmission control block found for SYN-ACK from " + portAddr);
			return;
		}
		sv.receivePsh(datagram);
	}

	private void receiveSynAck(TCPSegment segment, PortAddr portAddr) {
		var cv = tcpProtocol.channels.get(portAddr);
		if(cv == null) {
			Jns3Logger.logError(tcpProtocol.getName(), "No transmission control block found for SYN-ACK from " + portAddr);
			return;
		}
		cv.receiveSynAck(segment);
	}

}
