package org.singsurf.jns3.transport_layer.tcp;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Random;

import org.singsurf.jns3.Jns3Logger;
import org.singsurf.jns3.hardware.GlobalWallClock;
import org.singsurf.jns3.hardware.GlobalWallClock.TickListener;
import org.singsurf.jns3.network_layer.IPAddress;
import org.singsurf.jns3.transport_layer.AddressQuartet;

/**
 * A hosts view of a TCP channel between ports on two devices.
 */
public class TransmissionControlBlock implements TickListener {
	public static boolean LOG_MESSAGES = false;
	public static boolean LOG_ACK = false;

	
	enum State {
		CLOSED,  ESTABLISHED, // common states
		SYN_SENT, FIN_WAIT1, FIN_WAIT2, TIME_WAIT, // client states
		SYN_RECEIVED, CLOSE_WAIT, LAST_ACK // server states
	}
	AddressQuartet quartet;
	
	TCPProtocol tcpProtocol;
	String name;
	
	/**
	 * The base our sequence numbers.
	 */
	int initialSeqNum;
	
	/**
	 * The current sequence number acknowledged by server.
	 */
	int relSeqNum;
	
	/**
	 * Next sequence number used for queued messages.
	 */
	int nextSeqNum=1;
	/**
	 * The base of the remote sequence numbers.
	 */
	int remoteInitialSeqNum=0;
	/**
	 * The current, relative, sequence number acknowledged by client.
	 */
	int remoteRelSeqNum=0;
	

	State state = State.CLOSED;
	
	record WaitingMessage(int synNum, byte[] content, boolean isCloseing) {
		WaitingMessage(int synNum, byte[] content) {
			this(synNum, content, false);
		}
	}
	
	Deque<WaitingMessage> messageQueue = new ArrayDeque<>();
	
	record SentMessage(byte[] content, int tickCount, int synNum) {
		long unsigneSynNum() {
			return Integer.toUnsignedLong(synNum);
		}
	}

	SentMessage lastSentMessage = null;
	
	Random random = new Random();
	
	/**
	 * Constructor for a server and client side views of the TCP protocol. 
	 * @param tcpProtocol
	 * @param quartet the local and remote IP addresses and ports.
	 */
	TransmissionControlBlock(TCPProtocol tcpProtocol, AddressQuartet quartet) {
		name = tcpProtocol.device.getName() + "-TCB";
		Jns3Logger.logInfo(name, "Creating TCB for " + quartet);
		this.tcpProtocol = tcpProtocol;
		setInitialSeqNum(random.nextInt());
		setRelSeqNum(0);
		this.nextSeqNum = initialSeqNum+1;
		this.quartet = quartet;		
		this.state = State.CLOSED;
		GlobalWallClock.getInstance().addTickListener(GlobalWallClock.INIT+1, this);
	}

	// Handshake methods

	void sendSyn() {
		var pseudoHeader = new TCPSegment.PseudoHeader(
				getLocalIP(), getRemoteIP(), TCPProtocol.TCP_PROTOCOL, (short) 20);
		var snycDatagram = new TCPSegment(
				getLocalPort(), getRemotePort(),
				initialSeqNum, remoteInitialSeqNum, 
				TCPSegment.FLAG_SYN, 
				tcpProtocol.windowSize,
				new byte[0],
				pseudoHeader);
		var packet = snycDatagram.toPacket();
		state = State.SYN_SENT;
		tcpProtocol.sender.send(packet);
	}

	void receiveSyn(TCPSegment datagram) {
		setRemoteInitialSeqNum(datagram.getSequenceNumber());
		setRemoteRelSeqNum(1);
		this.state = State.SYN_RECEIVED;
		sendSynAck();
	}
	

	void sendSynAck() {
		var pseudoHeader = new TCPSegment.PseudoHeader(
				getLocalIP(), getRemoteIP(), TCPProtocol.TCP_PROTOCOL, (short) 20);
		var snycDatagram = new TCPSegment(
				getLocalPort(), getRemotePort(),
				initialSeqNum, getRemoteSeqNum(), 
				(byte) (TCPSegment.FLAG_SYN | TCPSegment.FLAG_ACK),
				tcpProtocol.windowSize,
				new byte[0], 
				pseudoHeader);
		var packet = snycDatagram.toPacket();
		tcpProtocol.sender.send(packet);
	}

	void receiveSynAck(TCPSegment datagram) {
		setRelSeqNum(1);
		int synNo = datagram.getSequenceNumber();
		int ackNo = datagram.getAcknowledgementNumber();
		if(ackNo != getCurrentSeqNum()) {
			Jns3Logger.logError(name, "Out of order ACK received from " + getRemoteIP() + ":" + getRemotePort());
			return;
		}
		remoteInitialSeqNum = synNo;
		setCurrentRemoteSeqNum(remoteInitialSeqNum+1);
		setCurrentSeqNum(ackNo);
		sendAck();
		state = State.ESTABLISHED;
	}

	void sendAck() {
		var pseudoHeader = new TCPSegment.PseudoHeader(
				getLocalIP(), getRemoteIP(), TCPProtocol.TCP_PROTOCOL, (short) 20);
		var snycDatagram = new TCPSegment(
				getLocalPort(), getRemotePort(),
				getCurrentSeqNum(), getRemoteSeqNum(), 
				TCPSegment.FLAG_ACK, 
				tcpProtocol.windowSize,
				new byte[0], 
				pseudoHeader);
		var packet = snycDatagram.toPacket();
		tcpProtocol.sender.send(packet);
	}

	void receiveAck(TCPSegment datagram) {
		if(state == State.SYN_RECEIVED) {
			state = State.ESTABLISHED;
		}
		if(state == State.LAST_ACK) {
			state = State.CLOSED;
			tcpProtocol.closeChannel(getAddressQuartet());
		}
		setCurrentRemoteSeqNum(datagram.getSequenceNumber());
		
		var ackNo = datagram.getAcknowledgementNumber();
		if(lastSentMessage != null) {
			var relAckNo = getRelSeqNum(ackNo);
			var lastMsgRelNo = getRelSeqNum(lastSentMessage.synNum()+lastSentMessage.content().length);
			if(relAckNo < lastMsgRelNo) {
				if(LOG_ACK)
					Jns3Logger.logInfo(name, "Partial ACK received for " + lastSentMessage.unsigneSynNum() + " to " + (lastSentMessage.synNum()+lastSentMessage.content().length));
			} else if(relAckNo > lastMsgRelNo) {
				Jns3Logger.logError(name, "Out of order ACK received for " + lastSentMessage.unsigneSynNum() + " to " + (lastSentMessage.synNum()+lastSentMessage.content().length));
			} else {
				if(LOG_ACK)
					Jns3Logger.logInfo(name, "Full ACK received for " + lastSentMessage.unsigneSynNum() + " to " + Integer.toUnsignedString(lastSentMessage.synNum()+lastSentMessage.content().length));
				lastSentMessage = null;
			}
		}
		setCurrentSeqNum(ackNo);
	}

	void sendPsh(byte[] contents) {
		var pseudoHeader = new TCPSegment.PseudoHeader(
				getLocalIP(), getRemoteIP(), TCPProtocol.TCP_PROTOCOL, (short) 20);
		var snycDatagram = new TCPSegment(
				getLocalPort(), getRemotePort(),
				getCurrentSeqNum(), getRemoteSeqNum(), 
				(byte) (TCPSegment.FLAG_ACK | TCPSegment.FLAG_PSH), 
				tcpProtocol.windowSize,
				contents, 
				pseudoHeader);
		var packet = snycDatagram.toPacket();
		tcpProtocol.sender.send(packet);
	}
	
	void receivePsh(TCPSegment datagram) {
		var seqNo = datagram.getSequenceNumber();
		var ackNo = datagram.getAcknowledgementNumber();
		
		if(ackNo != getCurrentSeqNum()) {
			// out of order ack
			Jns3Logger.logError(name, "Out of order ACK received from "  + datagram.toHeaderString());
			return;
		}
		if(seqNo == getRemoteSeqNum()) {
			var contents = datagram.getContents();
			addCurrentRemoteSeqNum(contents.length);			
			sendAck();
			
			tcpProtocol.receive(new SocketMessage(
					getRemoteIP(), getRemotePort(), 
					getLocalIP(), getLocalPort(), 
					contents));
		} else {
			Jns3Logger.logWarn(name, "Out of order segment received " + datagram.toHeaderString());
		}
	}

	void sendFin() {
		var pseudoHeader = new TCPSegment.PseudoHeader(
				getLocalIP(), getRemoteIP(), TCPProtocol.TCP_PROTOCOL, (short) 20);
		var snycDatagram = new TCPSegment(
				getLocalPort(), getRemotePort(),
				getCurrentSeqNum(), getRemoteSeqNum(), 
				TCPSegment.FLAG_FIN, 
				tcpProtocol.windowSize,
				new byte[0], 
				pseudoHeader);
		var packet = snycDatagram.toPacket();
		tcpProtocol.sender.send(packet);
	}
	
	void receiveFin(TCPSegment datagram) {
		var seqNo = datagram.getSequenceNumber();
		var ackNo = datagram.getAcknowledgementNumber();
		
		if(ackNo != getCurrentSeqNum()) {
			// out of order ack
			Jns3Logger.logError(name, "Out of order ACK for FIN received from " + getRemoteIP() + ":" + getRemotePort());
			return;
		}
		if(seqNo == getRemoteSeqNum()) {
			state = State.CLOSE_WAIT;
			tcpProtocol.closing(getAddressQuartet().fliped());
		} else {
			Jns3Logger.logError(name, "Out of order FIN received from " + getRemoteIP() + ":" + getRemotePort());
		}
	}

	void sendFinAck() {
		var pseudoHeader = new TCPSegment.PseudoHeader(
				getLocalIP(), getRemoteIP(), TCPProtocol.TCP_PROTOCOL, (short) 20);
		var snycDatagram = new TCPSegment(
				getLocalPort(), getRemotePort(),
				getCurrentSeqNum(), getRemoteSeqNum(), 
				(byte) (TCPSegment.FLAG_FIN | TCPSegment.FLAG_ACK),
				tcpProtocol.windowSize,
				new byte[0], 
				pseudoHeader);
		var packet = snycDatagram.toPacket();
		state = State.LAST_ACK;
		tcpProtocol.sender.send(packet);
	}

	void receiveFinAck(TCPSegment datagram) {
		var seqNo = datagram.getSequenceNumber();
		var ackNo = datagram.getAcknowledgementNumber();
		
		if(ackNo != getCurrentSeqNum()) {
			// out of order ack
			Jns3Logger.logError(name, "Out of order ACK for FIN received from " + getRemoteIP() + ":" + getRemotePort());
			return;
		}
		if(seqNo == getRemoteSeqNum()) {
			state = State.TIME_WAIT;
			sendAck();
			tcpProtocol.finished(getAddressQuartet());
		} else {
			Jns3Logger.logError(name, "Out of order FIN received from " + getRemoteIP() + ":" + getRemotePort());
		}

	}


	/**
	 * Queues a message for sending. 
	 * The message will be sent during {@link #onTick()} 
	 * when the channel is in the Established state,
	 * and all previous messages have been acknowledged.
	 * @param msg The message to be sent.
	 */
	void queue(SocketMessage msg) {
		messageQueue.add(new WaitingMessage(nextSeqNum,msg.contents));
		nextSeqNum += msg.getContents().length;
	}

	/**
	 * Start the closing handshake for this channel.
	 */
	public void close() {
		messageQueue.add(new WaitingMessage(nextSeqNum,new byte[0], true));
		nextSeqNum += 1;
	}

	/**
	 * Called on each tick of the global wall clock.
	 * If the channel is in the Established state, it will check for 
	 * the next queued messages and process them using {@link #processWaitingMessage(WaitingMessage)}.
	 */
	@Override
	public void onTick() {
		if(state == State.ESTABLISHED) {
			if(lastSentMessage != null) {
				var currentTick = GlobalWallClock.getInstance().getTickCount();
				if(currentTick - lastSentMessage.tickCount() > tcpProtocol.resendingTimeout) {
					Jns3Logger.logInfo(name, "Resending message due to timeout");

					var itemRel = getRelSeqNum(lastSentMessage.synNum());
					var curRel = getCurrentRelSeqNum();
					if(itemRel < curRel) {
						Jns3Logger.logError(name, 
								"SeqNumber is 'before' current");
					} else if(itemRel > curRel) {
						Jns3Logger.logInfo(name, "Previous message not completed");
					} else {
						var content = lastSentMessage.content();
						var synNum = lastSentMessage.synNum();
						var time = GlobalWallClock.getInstance().getTickCount();
						lastSentMessage = new SentMessage(content, time, synNum);
						sendPsh(lastSentMessage.content());
					}
					return;
				}
			}
			
			
			
			var item = messageQueue.poll();			
			if(item != null) {
				processWaitingMessage(item);
			}
		}
	}

	/**
	 * Processes a waiting message from the queue.
	 * If the sequence number of the message is before the current sequence number,
	 * an error is logged.
	 * If the sequence number is after the current sequence number, then there are
	 * still previous unacknowledged message 
	 * and the message is inserted at the front of the queue.
	 * If the sequence number matches the current sequence number,
	 * the length of the message is checked against the window size.
	 * If the message is larger than the window size, it is split into two parts,
	 * and the tail part is inserted at the front of the queue.
	 * Finally, the message is sent using {@link #sendPsh(byte[])}
	 * and saved
	 * 
	 * @param item
	 */
	void processWaitingMessage(WaitingMessage item) {
		var content = item.content();
		var length = content.length;
		var itemRel = getRelSeqNum(item.synNum());
		var curRel = getCurrentRelSeqNum();

		if(itemRel < curRel) {
			Jns3Logger.logError(name, 
					"SeqNumber is 'before' current");
		} else if(itemRel > curRel) {
			Jns3Logger.logInfo(name, "Previous message not completed");
			var good = messageQueue.offerFirst(item); 
			if(!good) {
				Jns3Logger.logError(name, "Failed to requeue message");
			}
		} else {
			if(length > tcpProtocol.windowSize) {
				byte[] head = new byte[tcpProtocol.windowSize];
				byte[] tail = new byte[length-tcpProtocol.windowSize];
				System.arraycopy(content, 0, head, 0, tcpProtocol.windowSize);
				System.arraycopy(content, tcpProtocol.windowSize, tail, 0, length-tcpProtocol.windowSize);
				content = head;
				var tailMsg = new WaitingMessage(item.synNum()+tcpProtocol.windowSize, tail);
				messageQueue.offerFirst(tailMsg);
			}			
			if(item.isCloseing()) {
				sendFin();
			} else {
				lastSentMessage = new SentMessage(
						content, GlobalWallClock.getInstance().getTickCount(),
						item.synNum());
				sendPsh(content);
			}
		}
	}

	void setInitialSeqNum(int initialSeqNum) {
		this.initialSeqNum = initialSeqNum;
	}

	public int getInitialSeqNum() {
		return initialSeqNum;
	}

	public int getCurrentSeqNum() {
		return relSeqNum+initialSeqNum;
	}

	int getCurrentRelSeqNum() {
		return relSeqNum;
	}
	
	void setRelSeqNum(int seqNum) {
		this.relSeqNum = seqNum;
	}

	int getRelSeqNum(int seqNum) {
		return seqNum-initialSeqNum;
	}

	void setCurrentSeqNum(int csn) {
		this.relSeqNum = csn - initialSeqNum;
	}
	
	void setRemoteInitialSeqNum(int seqNum) {
		this.remoteInitialSeqNum = seqNum;
	}

	public int getRemoteInitialSeqNum() {
		return remoteInitialSeqNum;
	}

	public int getRemoteSeqNum() {
		return remoteRelSeqNum+remoteInitialSeqNum;
	}

	void setCurrentRemoteSeqNum(int seqNum) {
		remoteRelSeqNum = seqNum-remoteInitialSeqNum;
	}

	void setRemoteRelSeqNum(int seqNum) {
		remoteRelSeqNum = seqNum;
	}

	void addCurrentRemoteSeqNum(int seqNum) {
		remoteRelSeqNum += seqNum;
	}

	public IPAddress getRemoteIP() {
		return quartet.remoteIP();
	}

	public short getRemotePort() {
		return quartet.remotePort();
	}

	public IPAddress getLocalIP() {
		return quartet.localIP();
	}

	public short getLocalPort() {
		return quartet.localPort();
	}

	private AddressQuartet getAddressQuartet() {
		return quartet;
	}

	@Override
	public String toString() {
		return "TCPChannel [remoteIP=" + getRemoteIP() + ", "
				+ "remotePort=" + getRemotePort() + ", localIP=" + getLocalIP()
				+ ", localPort=" + getLocalPort() + ", state=" + state + "]";
	}

}
