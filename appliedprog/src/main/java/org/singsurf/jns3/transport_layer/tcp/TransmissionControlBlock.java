package org.singsurf.jns3.transport_layer.tcp;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Random;

import org.singsurf.jns3.Jns3Logger;
import org.singsurf.jns3.hardware.GlobalWallClock;
import org.singsurf.jns3.hardware.GlobalWallClock.TickListener;
import org.singsurf.jns3.network_layer.IPAddress;
import org.singsurf.jns3.network_layer.IPPacket;

/**
 * A hosts view of a TCP channel between ports on two devices.
 */
public class TransmissionControlBlock implements TickListener {
	enum State {
		CLOSED,  ESTABLISHED, // common states
		SYN_SENT, FIN_WAIT1, FIN_WAIT2, TIME_WAIT, // client states
		SYN_RECEIVED, CLOSE_WAIT, LAST_ACK // server states
	}
	
	IPAddress remoteIP;
	short remotePort;
	
	IPAddress localIP;
	short localPort;

	TCPProtocol tcpProtocol;
	
	/**
	 * The base our sequence numbers.
	 */
	int initialSeqNum;
	
	/**
	 * The current sequence number acknowledged by server.
	 */
	int curRelSeqNum;
	
	/**
	 * Next sequence number used for queued messages.
	 */
	int nextSeqNum=1;
	/**
	 * The base of the remote sequence numbers.
	 */
	int initialRemoteSeqNum;
	/**
	 * The current, relative, sequence number acknowledged by client.
	 */
	int curRemRelSeqNum;
	

	State state = State.CLOSED;
	
	record WaitingMessage(int synNum, byte[] content) {}
	
	Deque<WaitingMessage> messageQueue = new ArrayDeque<>();
	
	Deque<TCPSegment> outOfOrderSegments = new ArrayDeque<>();

	
	Random random = new Random();
	
	/**
	 * Constructor for a client-side view of the TCP protocol. 
	 * This is used when a client first tries to connect to an
	 * unrecognised server.
	 * Source and destination parameters are found from the message
	 * and the message is queued for delivery once the handshake is 
	 * completed. 
	 * @param tcpProtocol
	 * @param message initial message, including parameters for transfer.
	 */

	TransmissionControlBlock(TCPProtocol tcpProtocol, SocketMessage message) {
		this.tcpProtocol = tcpProtocol;
		this.initialSeqNum = random.nextInt();
		setCurrentSeqNum(initialSeqNum);
		this.nextSeqNum = initialSeqNum +1;
		this.initialRemoteSeqNum = 0;
		setCurrentRemoteSeqNum(0);
		
		this.remoteIP = message.getDestIP();
		this.remotePort = message.getDestPort();
		this.localIP = message.getSrcIP();
		this.localPort = message.getSrcPort();
		this.state = State.CLOSED;
		
		GlobalWallClock.getInstance().addTickListener(GlobalWallClock.INIT+1, this);
	}
	
	/**
	 * Constructor for a server-side view of the TCP protocol. 
	 * This is used when a server receives a SYN from a client
	 * and needs to respond with a SYN-ACK. 
	 * Source and destination parameters are found from the datagram.
	 * @param tcpProtocol
	 * @param datagram initial SYN datagram received from client.
	 */
	TransmissionControlBlock(TCPProtocol tcpProtocol, TCPSegment datagram) {
		this.tcpProtocol = tcpProtocol;
		this.initialSeqNum = random.nextInt();
		setCurrentSeqNum(initialSeqNum);
		this.nextSeqNum = initialSeqNum +1;
		this.initialRemoteSeqNum = datagram.getSequenceNumber();
		setCurrentRemoteSeqNum(initialRemoteSeqNum+1);
		
		this.remoteIP = datagram.getPseudoHeader().sourceIP();
		this.remotePort = datagram.getSourcePort();
		this.localIP = datagram.getPseudoHeader().destinationIP();
		this.localPort = datagram.getDestinationPort();
		
		this.state = State.SYN_RECEIVED;
		GlobalWallClock.getInstance().addTickListener(GlobalWallClock.INIT+1, this);
	}

	// Handshake methods

	void sendSyn() {
		var pseudoHeader = new TCPSegment.PseudoHeader(
				localIP, remoteIP, IPPacket.TCP, (short) 20);
		var snycDatagram = new TCPSegment(
				localPort, remotePort,
				initialSeqNum, initialRemoteSeqNum, 
				TCPSegment.FLAG_SYN, 
				tcpProtocol.windowSize,
				new byte[0],
				pseudoHeader);
		var packet = snycDatagram.toPacket();
		state = State.SYN_SENT;
		tcpProtocol.sender.send(packet);
	}

	void sendSynAck() {
		var pseudoHeader = new TCPSegment.PseudoHeader(
				localIP, remoteIP, IPPacket.TCP, (short) 20);
		var snycDatagram = new TCPSegment(
				localPort, remotePort,
				initialSeqNum, getCurrentRemoteSeqNum(), 
				(byte) (TCPSegment.FLAG_SYN | TCPSegment.FLAG_ACK),
				tcpProtocol.windowSize,
				new byte[0], 
				pseudoHeader);
		var packet = snycDatagram.toPacket();
		tcpProtocol.sender.send(packet);
	}

	public void receiveSynAck(TCPSegment datagram) {
		int synNo = datagram.getSequenceNumber();
		int ackNo = datagram.getAcknowledgementNumber();
		initialRemoteSeqNum = synNo;
		setCurrentRemoteSeqNum(initialRemoteSeqNum+1);
		setCurrentSeqNum(ackNo);
		sendAck();
		state = State.ESTABLISHED;
	}

	public void sendAck() {
		var pseudoHeader = new TCPSegment.PseudoHeader(
				localIP, remoteIP, IPPacket.TCP, (short) 20);
		var snycDatagram = new TCPSegment(
				localPort, remotePort,
				getCurrentSeqNum(), getCurrentRemoteSeqNum(), 
				TCPSegment.FLAG_ACK, 
				tcpProtocol.windowSize,
				new byte[0], 
				pseudoHeader);
		var packet = snycDatagram.toPacket();
		tcpProtocol.sender.send(packet);
	}

	public void receiveAck(TCPSegment datagram) {
		if(state == State.SYN_RECEIVED) {
			state = State.ESTABLISHED;
		}
		setCurrentRemoteSeqNum(datagram.getSequenceNumber());
		setCurrentSeqNum(datagram.getAcknowledgementNumber());
	}

	void sendPsh(byte[] contents) {
		var pseudoHeader = new TCPSegment.PseudoHeader(
				localIP, remoteIP, IPPacket.TCP, (short) 20);
		var snycDatagram = new TCPSegment(
				localPort, remotePort,
				getCurrentSeqNum(), getCurrentRemoteSeqNum(), 
				(byte) (TCPSegment.FLAG_ACK | TCPSegment.FLAG_PSH), 
				tcpProtocol.windowSize,
				contents, 
				pseudoHeader);
		var packet = snycDatagram.toPacket();
		tcpProtocol.sender.send(packet);
	}
	
	public void receivePsh(TCPSegment datagram) {
		var seqNo = datagram.getSequenceNumber();
		var ackNo = datagram.getAcknowledgementNumber();
		
		if(ackNo != getCurrentSeqNum()) {
			// out of order ack
			Jns3Logger.logError(tcpProtocol.getName(), "Out of order ACK received from " + remoteIP + ":" + remotePort);
			return;
		}
		if(seqNo == getCurrentRemoteSeqNum()) {
			var contents = datagram.getContents();
			addCurrentRemoteSeqNum(contents.length);			
			sendAck();
			
			tcpProtocol.receive(new SocketMessage(remoteIP, 
					remotePort, localIP, localPort, contents));
		} else {
			// out of order segment
			outOfOrderSegments.add(datagram);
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

	@Override
	public void onTick() {
		if(state == State.ESTABLISHED) {
			var item = messageQueue.poll();			
			if(item != null) {
				var content = item.content();
				var length = content.length;
				var msgRelNo = getRelSeqNum(item.synNum());
				var curRelNo = getCurrentRelSeqNum();
				Jns3Logger.logInfo(tcpProtocol.getName(), 
						"sending segment "+msgRelNo+" cur "+curRelNo);
				if(item.synNum() == getCurrentSeqNum()) {
					if(length > tcpProtocol.windowSize) {
						byte[] head = new byte[tcpProtocol.windowSize];
						byte[] tail = new byte[length-tcpProtocol.windowSize];
						System.arraycopy(content, 0, head, 0, tcpProtocol.windowSize);
						System.arraycopy(content, tcpProtocol.windowSize, tail, 0, length-tcpProtocol.windowSize);
						content = head;
						var tailMsg = new WaitingMessage(item.synNum()+tcpProtocol.windowSize, tail);
						messageQueue.offerFirst(tailMsg);
					}
					Jns3Logger.logSend(tcpProtocol.getName(), "Sending message to " + remoteIP + ":" + remotePort);
					sendPsh(content);
				} else if(getRelSeqNum(item.synNum()) < getCurrentRelSeqNum()) {
					Jns3Logger.logError(tcpProtocol.getName(), 
							"SeqNumber is 'before' current");
				} else {
					Jns3Logger.logInfo(tcpProtocol.getName(), "Previous message not completed");
					var good = messageQueue.offerFirst(item); 
					if(!good) {
						Jns3Logger.logError(tcpProtocol.getName(), "Failed to requeue message");
					}
				}
			}
		}
	}


	public int getInitialSeqNum() {
		return initialSeqNum;
	}

	public int getCurrentSeqNum() {
		return curRelSeqNum+initialSeqNum;
	}

	public int getCurrentRelSeqNum() {
		return curRelSeqNum;
	}

	public int getRelSeqNum(int seqNum) {
		return seqNum-initialSeqNum;
	}

	public void setCurrentSeqNum(int csn) {
		this.curRelSeqNum = csn - initialSeqNum;
	}

	public int getInitialRemoteSeqNum() {
		return initialRemoteSeqNum;
	}

	public int getCurrentRemoteSeqNum() {
		return curRemRelSeqNum+initialRemoteSeqNum;
	}

	public void setCurrentRemoteSeqNum(int seqNum) {
		curRemRelSeqNum = seqNum-initialRemoteSeqNum;
	}

	public void addCurrentRemoteSeqNum(int seqNum) {
		curRemRelSeqNum += seqNum;
	}

	public int getCurrentRemoteRelSeqNum() {
		return curRemRelSeqNum;
	}

	public IPAddress getRemoteIP() {
		return remoteIP;
	}

	public short getRemotePort() {
		return remotePort;
	}

	public IPAddress getLocalIP() {
		return localIP;
	}

	public short getLocalPort() {
		return localPort;
	}


	@Override
	public String toString() {
		return "TCPChannel [remoteIP=" + remoteIP + ", remotePort=" + remotePort + ", localIP=" + localIP
				+ ", localPort=" + localPort + ", state=" + state + "]";
	}
}
