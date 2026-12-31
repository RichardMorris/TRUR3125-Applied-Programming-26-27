package org.singsurf.jns3.transport_layer.tcp;

import org.singsurf.jns3.OnesComplementNumber;
import org.singsurf.jns3.generic_protocol.ProtocolContainer;
import org.singsurf.jns3.network_layer.IPAddress;
import org.singsurf.jns3.network_layer.IPPacket;
import org.singsurf.jns3.network_layer.IPProtocol;
import org.singsurf.jns3.transport_layer.AddressQuartet;

public class TCPSegment implements ProtocolContainer {
	public static final byte FLAG_FIN = 0x01;
	public static final byte FLAG_SYN = 0x02;
	public static final byte FLAG_RST = 0x04;
	public static final byte FLAG_PSH = 0x08;
	public static final byte FLAG_ACK = 0x10;
	public static final byte FLAG_URG = 0x20;
	public static final byte FLAG_ECE = 0x40;
	public static final byte FLAG_CWR = (byte) 0x80;
	
	short srcPort;
	short destPort;
	int sequenceNumber;
	int acknowledgementNumber;
	byte dataOffset = 0x50; // 4 bits data offset, 4 bits reserved
	byte flags; // 8 bits flags
	short windowSize;
	short checksum;
	short urgentPointer;
	
	byte[] contents;

	PseudoHeader psudoHeader;
	
	/**
	 * A pseudo header contained additional information from the enclosing packet.
	 * It is used to calculate the checksum of the UDP datagram and is not transmitted.
	 * <ul>
	 * <li>Source IP Address: 4 bytes
	 * <li>Destination IP Address: 4 bytes
	 * <li>Protocol: 1 byte
	 * <li>Zeros: 1 byte
	 * <li>UDP Length: 2 bytes
	 * </ul>
	 */
	public record PseudoHeader(
			IPAddress sourceIP, 
			IPAddress destinationIP, 
			byte protocol,
			short length) {

		public PseudoHeader() {
			this(IPProtocol.ANY_ADDRESS, IPProtocol.ANY_ADDRESS, (byte) 0, (short) 0);
		} }

	/**
	 * Constructs a TCP datagram with the specified parameters.
	 * 
	 * @param srcPort the source port number
	 * @param destPort the destination port number
	 * @param seqNum the sequence number
	 * @param ackNum the acknowledgement number
	 * @param flags the flags byte
	 * @param window the window size
	 * @param content the payload data
	 * @param psudo the pseudo header for checksum calculation
	 */

	public TCPSegment(short srcPort, short destPort, 
			int seqNum, int ackNum, byte flags, short window, byte[] content,
			PseudoHeader psudo) {
		this.srcPort = srcPort;
		this.destPort = destPort;
		this.sequenceNumber = seqNum;
		this.acknowledgementNumber = ackNum;
		// 4 bits data offset, 4 bits reserved
		this.flags = flags;
		this.windowSize = window;
		this.checksum = 0;
		this.contents = content;
		this.psudoHeader = psudo;
		this.checksum = calculateHeaderChecksum().getComplement().getValue();
	}

	
	private TCPSegment(byte[] bytes, PseudoHeader psudoHeader) {
		this.srcPort = (short) ((bytes[0] << 8) | (bytes[1] & 0xFF));
		this.destPort = (short) ((bytes[2] << 8) | (bytes[3] & 0xFF));
		this.sequenceNumber = 
				((bytes[4] & 0xFF) << 24) | ((bytes[5] & 0xFF) << 16) | ((bytes[6] & 0xFF) << 8) | (bytes[7] & 0xFF);
		this.acknowledgementNumber = 
				((bytes[8] & 0xFF) << 24) | ((bytes[9] & 0xFF) << 16) | ((bytes[10] & 0xFF) << 8) | (bytes[11] & 0xFF);
		// 4 bits data offset, 4 bits reserved
		this.flags = bytes[13];
		this.windowSize = (short) ((bytes[14] << 8) | (bytes[15] & 0xFF));
		this.checksum = (short) ((bytes[16] << 8) | (bytes[17] & 0xFF));
		this.contents = new byte[bytes.length - 20];
		System.arraycopy(bytes, 20, this.contents, 0, this.contents.length);
		this.psudoHeader = psudoHeader;
	}
	


	@Override
	public byte[] getBytes() {
		byte[] datagram = new byte[contents.length + 20];
		datagram[0] = (byte) (srcPort >> 8);
		datagram[1] = (byte) (srcPort & 0xFF);
		datagram[2] = (byte) (destPort >> 8);
		datagram[3] = (byte) (destPort & 0xFF);
		datagram[4] = (byte) (sequenceNumber >> 24);
		datagram[5] = (byte) ((sequenceNumber >> 16) & 0xFF);
		datagram[6] = (byte) ((sequenceNumber >> 8) & 0xFF);
		datagram[7] = (byte) (sequenceNumber & 0xFF);
		datagram[8] = (byte) (acknowledgementNumber >> 24);
		datagram[9] = (byte) ((acknowledgementNumber >> 16) & 0xFF);
		datagram[10] = (byte) ((acknowledgementNumber >> 8) & 0xFF);
		datagram[11] = (byte) (acknowledgementNumber & 0xFF);
		datagram[12] = dataOffset;
		datagram[13] = flags;
		datagram[14] = (byte) (windowSize >> 8);
		datagram[15] = (byte) (windowSize & 0xFF);
		datagram[16] = (byte) (checksum >> 8);
		datagram[17] = (byte) (checksum & 0xFF);
		datagram[18] = (byte) (urgentPointer >> 8);
		datagram[19] = (byte) (urgentPointer & 0xFF);
		System.arraycopy(contents, 0, datagram, 20, contents.length);
		return datagram;
	}

	@Override
	public byte[] getContents() {
		return contents;
	}

	@Override
	public boolean isValid() {
		return calculateHeaderChecksum().equals(OnesComplementNumber.MINUS_ZERO);
	}
	
	public OnesComplementNumber calculateHeaderChecksum() {
        var sum = new OnesComplementNumber((byte) 0, psudoHeader.protocol);

        sum = sum.add(psudoHeader.sourceIP.getHighWord());
        sum = sum.add(psudoHeader.sourceIP.getLowWord());
        sum = sum.add(psudoHeader.destinationIP.getHighWord());
        sum = sum.add(psudoHeader.destinationIP.getLowWord());
        sum = sum.add(psudoHeader.protocol, (byte) 0);
        sum = sum.add(psudoHeader.length); 
        sum = sum.add(srcPort);
        sum = sum.add(destPort);
        sum = sum.add(sequenceNumber >> 16);
        sum = sum.add(sequenceNumber & 0xFFFF);
        sum = sum.add(acknowledgementNumber >> 16);
        sum = sum.add(acknowledgementNumber & 0xFFFF);
        sum = sum.add(dataOffset << 8 | flags);
        sum = sum.add(windowSize);
        sum = sum.add(checksum);
        sum = sum.add(urgentPointer);
        sum.add(contents);

        return sum;
    }


	public String flagsToString() {
		StringBuilder sb = new StringBuilder();
		if((flags & FLAG_FIN) != 0) sb.append("FIN ");
		if((flags & FLAG_SYN) != 0) sb.append("SYN ");
		if((flags & FLAG_RST) != 0) sb.append("RST ");
		if((flags & FLAG_PSH) != 0) sb.append("PSH ");
		if((flags & FLAG_ACK) != 0) sb.append("ACK ");
		if((flags & FLAG_URG) != 0) sb.append("URG ");
		if((flags & FLAG_ECE) != 0) sb.append("ECE ");
		if((flags & FLAG_CWR) != 0) sb.append("CWR ");
		if(sb.length() == 0) sb.append("NONE");
		return sb.toString().trim().replace(' ','-');
	}
	
	@Override
	public String toString() {
		return "TCPSegment[srcPort=" + Short.toUnsignedInt(srcPort) 
				+ ", destPort=" + Short.toUnsignedInt(destPort)
				+ ", seqNum=" + Integer.toUnsignedString(sequenceNumber) 
				+ ", ackNum=" + Integer.toUnsignedString(acknowledgementNumber)
				+ ", DO=" + String.format("0x%02X", dataOffset) 
				+ ", flags=" + flagsToString() 
				+ ", WS=" + windowSize 
				+ ", checksum=" + String.format("0x%04X", checksum)
				+ ", UP=" + urgentPointer 
				+ ", contents=" + contents.length + "]";
	}
	@Override
	public String toHeaderString() {
		return toString();
	}

	
	// Getters
	
	public short getSourcePort() {
		return srcPort;
	}
	
	public short getDestinationPort() {
		return destPort;
	}
	
	public int getSequenceNumber() {
		return sequenceNumber;
	}
	
	public int getAcknowledgementNumber() {
		return acknowledgementNumber;
	}
	
	public short getChecksum() {
		return checksum;
	}

	public PseudoHeader getPseudoHeader() {
		return this.psudoHeader;
	}

	public void setSYN(boolean b) {
		if(b) {
			flags |= FLAG_SYN;
		} else {
			flags &= ~FLAG_SYN;
		}
		recalculateHeaderChecksum();
	}

	public void setACK(boolean b) {
		if(b) {
			flags |= FLAG_ACK;
		} else {
			flags &= ~FLAG_ACK;
		}
		recalculateHeaderChecksum();
	}

	public void setFIN(boolean b) {
		if(b) {
			flags |= FLAG_FIN;
		} else {
			flags &= ~FLAG_FIN;
		}
		recalculateHeaderChecksum();
	}
	
	public void setRST(boolean b) {
		if(b) {
			flags |= FLAG_RST;
		} else {
			flags &= ~FLAG_RST;
		}
		recalculateHeaderChecksum();
	}
	
	public void setPSH(boolean b) {
		if(b) {
			flags |= FLAG_PSH;
		} else {
			flags &= ~FLAG_PSH;
		}
		recalculateHeaderChecksum();
	}

	public byte getFlags() {
		return flags;
	}

	public boolean isSYN() {
		return (flags & FLAG_SYN) != 0;
	}
	
	public boolean isACK() {
		return (flags & FLAG_ACK) != 0;
	}
	
	public boolean isFIN() {
		return (flags & FLAG_FIN) != 0;
	}
	
	public boolean isRST() {
		return (flags & FLAG_RST) != 0;
	}
	
	public boolean isPSH() {
		return (flags & FLAG_PSH) != 0;
	}

	
	public short getSrcPort() {
		return srcPort;
	}


	public short getDestPort() {
		return destPort;
	}

	/**
	 * Returns the data offset in 32-bit words.
	 * The high order nibble of the data offset field.
	 * @return the data offset in 32-bit words
	 */
	public byte getDataOffset() {
		return (byte) (dataOffset >> 4);
	}


	public short getWindowSize() {
		return windowSize;
	}


	public short getUrgentPointer() {
		return urgentPointer;
	}


	private void recalculateHeaderChecksum() {
		checksum = 0;
		checksum = calculateHeaderChecksum().getComplement().getValue();
	}

	public IPPacket toPacket() {
		var packet  = new IPPacket(TCPProtocol.TCP_PROTOCOL, 64, 
				psudoHeader.sourceIP, psudoHeader.destinationIP, 
				getBytes());
		return packet;
	}
	
	public static TCPSegment fromPacket(IPPacket packet) {
		var psudo = new PseudoHeader(packet.getSourceAddress(), 
				packet.getDestinationAddress(), TCPProtocol.TCP_PROTOCOL,
				(short) packet.getContents().length);
		var bytes = packet.getContents();
		return new TCPSegment(bytes, psudo);
	}

	public AddressQuartet getFlippedAddressQuartet() {
		return new AddressQuartet(
				psudoHeader.destinationIP, destPort,
				psudoHeader.sourceIP, srcPort);
	}

	/**
	 * Creates a TCPSegment from a byte array without checking the length.
	 * If the byte array is shorter than 20 bytes, it will be padded with zeros.
	 * @param data the byte array representing the TCP segment
	 * @return a TCPSegment object
	 */
	public static TCPSegment unsafeFromBytes(byte[] data) {
		if(data.length < 20) {
			byte[] pseudoData = new byte[20];
			System.arraycopy(data, 0, pseudoData, 0, data.length);
			data = pseudoData;
		}
		return new TCPSegment(data, new PseudoHeader());
	}

}
