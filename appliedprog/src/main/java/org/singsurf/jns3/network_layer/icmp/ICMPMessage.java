package org.singsurf.jns3.network_layer.icmp;

import org.singsurf.jns3.OnesComplementNumber;
import org.singsurf.jns3.generic_protocol.ProtocolContainer;
import org.singsurf.jns3.network_layer.IPAddress;
import org.singsurf.jns3.network_layer.IPPacket;
import org.singsurf.jns3.network_layer.IPProtocol;

/**
 * An The  Internet Control Message Protocol (ICMP) message
 * it is encapsulate in an `IPPackage` with protocol 0x01.
 * It has an 8-byte header:
 * <ul>
  * <li>1 byte for the type of the ICMP message.
  * <li>1 byte for the sub-type (code) of the ICMP message.
  * <li>2 byte One's complement checksum of headers and data.
  * <li>4 bytes for the 'rest' of the header, this can 
  * be split into two 2-byte fields, or used as a single 4-byte field,
  * <li> It had a data section with a maximum of 579 bytes.
 *</ul>
 *
 * See <a href="../../../../../../../Week11.md">Week 11</a>.
 */
public class ICMPMessage implements ProtocolContainer {
	public static final byte PING_REPLY_TYPE = 0;

	public static final byte DEST_UNREACHABLE_TYPE = 3;
	public static final byte HOST_UNREACHABLE_CODE = 1;
	public static final byte PORT_UNREACHABLE_CODE = 3;
	
	public static final byte PING_REQUEST_TYPE = 8;

	public static final byte TIME_EXCEEDED_TYPE = 11;
	public static final byte TTL_EXCEEDED_CODE = 0;

	public static final byte PARAMETER_PROBLEM_TYPE = 12;
	public static final byte POINTER_CODE = 0;
	public static final byte TOO_SHORT_CODE = 2;
	
	/**
	 * A pseudo-header with information from the enclosing IPPacket.
	 * It includes the source and destination IP addresses, protocol type, 
	 * length of the ICMP message, and time-to-live (TTL) value.
	 */
	public record PseudoHeader(IPAddress sourceIP, IPAddress destIP, 
			byte protocol, short length, byte ttl) {

		public PseudoHeader() {
			this(IPProtocol.ANY_ADDRESS, IPProtocol.ANY_ADDRESS, (byte) 0, (short) 0, (byte) 0);
		} }

	byte type;
	byte code;
	short checksum;
	int restOfHeader; // 4 bytes, can be used for different purposes depending on the type and code
	byte[] data; // variable length data
	PseudoHeader pseudoHeader;
	
	public ICMPMessage(byte type, byte code, int restOfHeader, byte[] data) {
		this.type = type;
		this.code = code;
		this.checksum = 0;
		this.restOfHeader = restOfHeader;
		this.data = data;
		this.checksum = 0;
		this.checksum = calculateChecksum().getComplement().getValue();
		this.pseudoHeader = new PseudoHeader(IPProtocol.ANY_ADDRESS, IPProtocol.ANY_ADDRESS, ICMPProtocol.IMCP_PROTOCOL, (short) (data.length + 8), (byte) 0);
	}

	public ICMPMessage(byte type, byte code, short id, short seqNo) {
		this(type, code, ((id & 0xFFFF) << 16) | (seqNo & 0xFFFF), new byte[0]);
	}

	private ICMPMessage(byte type, byte code, short checksum, short id, short seqNo, byte[] data, PseudoHeader psudo) {
		this.type = type;
		this.code = code;
		this.checksum = checksum;
		this.restOfHeader = ((id & 0xFFFF) << 16) | (seqNo & 0xFFFF);
		this.data = data;
		this.pseudoHeader = psudo;
	}

	public ICMPMessage(byte type, byte code, int rest) {
		this(type, code, rest, new byte[0]);
	}

	public OnesComplementNumber calculateChecksum() {
        var sum = new OnesComplementNumber(type,code);
		sum = sum.add(checksum);
		sum = sum.add((restOfHeader >> 16) & 0xFFFF);
		sum = sum.add(restOfHeader & 0xFFFF);
		for (int i = 0; i < data.length; i += 2) {
			int word = (data[i] & 0xFF) << 8;
			if (i + 1 < data.length) {
				word |= (data[i + 1] & 0xFF);
			}
			sum = sum.add(word);
		}
		return sum;
	}

    public boolean isValid() {
		return calculateChecksum().equals(OnesComplementNumber.MINUS_ZERO);
	}

	public byte getType() {
		return type;
	}
	
	public byte getCode() {
		return code;
	}
	
	public short getChecksum() {
		return checksum;
	}
	
	public int getRestOfHeader() {
		return restOfHeader;
	}
	
	private short getRestLow() {
		return (short) (restOfHeader & 0xFFFF);
	}
	
	private short getRestHigh() {
		return (short) ((restOfHeader >> 16) & 0xFFFF);
	}
	
	public short getIdentifier() {
		return getRestHigh();
	}

	public short getSequenceNumber() {
		return getRestLow();
	}

	
	public byte[] getContents() {
		return data;
	}
	
	public byte[] getBytes() {
		byte[] bytes = new byte[8 + data.length];
		bytes[0] = type;
		bytes[1] = code;
		bytes[2] = (byte) (checksum >> 8);
		bytes[3] = (byte) (checksum & 0xFF);
		bytes[4] = (byte) ((restOfHeader >> 24) & 0xFF);
		bytes[5] = (byte) ((restOfHeader >> 16) & 0xFF);
		bytes[6] = (byte) ((restOfHeader >> 8) & 0xFF);
		bytes[7] = (byte) (restOfHeader & 0xFF);
		System.arraycopy(data, 0, bytes, 8, data.length);
		return bytes;
	}
	
	public IPPacket dataAsIPHeader() {
		if(data.length < 20) {
			throw new IllegalArgumentException("Data too short to be an IP header");
		}
		return IPPacket.fromBytes(data);
	}
	@Override
	public String toString() {
		String dataStr = data != null
				? String.format("%d bytes", data.length) 
				: "null";
		if(type == TIME_EXCEEDED_TYPE || type == PARAMETER_PROBLEM_TYPE || type == DEST_UNREACHABLE_TYPE) {
			if(data.length >= 20) {
				dataStr = dataAsIPHeader().toHeaderString();
			} else {
				var dataAsHex = new StringBuilder();
				dataAsHex.append(String.format("%d bytes [", data.length));
				for (int i = 0; i < data.length; i++) {
					dataAsHex.append(String.format("%02X", data[i]));
					if (i < data.length - 1) {
						dataAsHex.append(" ");
					}
				}
				dataAsHex.append("]");
				dataStr = dataAsHex.toString();
			}
			// Data contains the original IP header and the first 8 bytes of the original payload
//			dataStr = dataAsIPHeader().toHeaderString();
		}

		return String.format("ICMP[%d, %d, 0x%04X, 0x%08X, %s]", 
				type & 0xFF, code & 0xFF, checksum, restOfHeader, dataStr);
	}

	public String typeDescription() {
		switch(type) {
		case PING_REPLY_TYPE: return "Ping Reply";
		case DEST_UNREACHABLE_TYPE: return "Destination Unreachable";
		case PING_REQUEST_TYPE: return "Ping Request";
		case TIME_EXCEEDED_TYPE: return "Time Exceeded";
		case PARAMETER_PROBLEM_TYPE: return "Parameter Problem";
		default: return "Unknown Type";
		}
	}
	
	public String codeDescription() {
		switch(type) {
		case PING_REPLY_TYPE: return "Echo Reply";
		case DEST_UNREACHABLE_TYPE: 
			switch(code) {
			case HOST_UNREACHABLE_CODE: return "Host Unreachable";
			case PORT_UNREACHABLE_CODE: return "Port Unreachable";
			default: return "Unknown Code";
			}
		case PING_REQUEST_TYPE: return "Echo Request";
		case TIME_EXCEEDED_TYPE:
			switch(code) {
			case TTL_EXCEEDED_CODE: return "TTL Exceeded";
			default: return "Unknown Code";
			}
		case PARAMETER_PROBLEM_TYPE:
			switch(code) {
			case POINTER_CODE: return "Pointer indicates the error";
			case TOO_SHORT_CODE: return "Too Short";
			default: return "Unknown Code";
			}
		default: return "Unknown Code";
		}
	}
	
	@Override
	public String toHeaderString() {
		return String.format("ICMP[type=%d (%s), code=%d (%s), checksum=0x%04X, rest=0x%08X, len=%d]", 
				type & 0xFF, typeDescription(),
				code & 0xFF, codeDescription(),
				checksum, restOfHeader, data.length);
	}

	public boolean isPingRequest() {
		return type == PING_REQUEST_TYPE;
	}

	public boolean isPingReply() {
		return type == PING_REPLY_TYPE;
	}

	public boolean isTTLExpired() {
		return type == TIME_EXCEEDED_TYPE && code == 0;
	}

	public boolean isParemeterProblem() {
		return type == PARAMETER_PROBLEM_TYPE;
	}

	public boolean isUnreachable() {
		return type == DEST_UNREACHABLE_TYPE;
	}
	
	public static boolean isICMPMessage(IPPacket packet) {
		return packet.getProtocol() == 1;
	}

	/**
	 * Attempt to parse an ICMP message from an IP packet. 
	 * If the packet if the data is too short, or if the checksum is invalid, 
	 * an error message will be returned instead.
	 * @param packet packet containing the ICMP message
	 * @return the parsed ICMP message, or an error message if the packet is invalid
	 * @throws IllegalArgumentException if the packet is not an ICMP packet
	 */
	public static ICMPMessage parsePacket(IPPacket packet) {
		if(packet.getProtocol() != 1 ) {
			throw new IllegalArgumentException("Not an ICMP packet");
		}
		var data = packet.getContents();
		if(data.length < 8) {
			byte[] errorData = new byte[28];
			System.arraycopy(packet.getBytes(), 0, errorData, 0, Math.min(packet.getBytes().length, 28));
			return new ICMPMessage(ICMPMessage.PARAMETER_PROBLEM_TYPE, ICMPMessage.TOO_SHORT_CODE, 0, errorData);
		}
		byte type = data[0];
		byte code = data[1];
		short checksum = (short) ((data[2] & 0xFF) << 8 | ((data[3] & 0xFF)) );
		short restLow = (short) ((data[4] & 0xFF) << 8 | ((data[5] & 0xFF)));
		short restHigh = (short) ((data[6] & 0xFF)  << 8 | ((data[7] & 0xFF)));
		byte[] icmpData = new byte[data.length - 8];
		System.arraycopy(data, 8, icmpData, 0, icmpData.length);
		var psudo = new PseudoHeader(
				packet.getSourceAddress(), 
				packet.getDestinationAddress(), ICMPProtocol.IMCP_PROTOCOL, 
				(short) packet.getTotalLength(), packet.getTimeToLive());
		
		var res = new ICMPMessage(type, code, checksum, restLow, restHigh, icmpData, psudo);
		if(!res.calculateChecksum().equals(OnesComplementNumber.MINUS_ZERO)) {
			return new ICMPMessage(ICMPMessage.PARAMETER_PROBLEM_TYPE, ICMPMessage.POINTER_CODE, 0, packet.getContents());
		}
		return res;
	}


	/**
	 * Create an ICMP message of the specified type and code, containing as much of the original IP packet as possible without exceeding 576 bytes in total length.
	 * 
	 * See: <a href="https://www.rfc-editor.org/info/rfc1812/#section-4.3.2.3">rfc 1812</a>
	 * "Therefore, the ICMP
   	 * datagram SHOULD contain as much of the original datagram as possible
   	 * without the length of the ICMP datagram exceeding 576 bytes."
   	 * @param type the ICMP message type
   	 * @param code the ICMP message code
   	 * @param packet the original IP packet that caused the ICMP message to be generated
   	 * @return the generated ICMP message
	 */
	static ICMPMessage createMessage(byte type, byte code, int rest, IPPacket packet) {
		var data = packet.getBytes();
		if (data.length < 28) {
			byte[] errorData = new byte[28];
			System.arraycopy(data, 0, errorData, 0, data.length);
			data = errorData;
		}
		int maxDataLength = 576 - 8; // 576 bytes total, minus 8 bytes for the ICMP header
		if(data.length > maxDataLength) {
			byte[] truncatedData = new byte[maxDataLength];
			System.arraycopy(data, 0, truncatedData, 0, maxDataLength);
			data = truncatedData;
		}
		return new ICMPMessage(type, code, rest, data);
	}

	public PseudoHeader getPsudoHeader() {
		return pseudoHeader;
	}


	public static ICMPMessage unsafeFromBytes(byte[] contents) {
		byte[] data = contents;
		if(contents.length < 8) {
			byte[] errorData = new byte[8];
			System.arraycopy(contents, 0, errorData, 0, contents.length);
			data = errorData;
		}
		byte type = data[0];
		byte code = data[1];
		short checksum = (short) ((data[2] & 0xFF) << 8 | ((data[3] & 0xFF)) );
		short restLow = (short) ((data[4] & 0xFF) << 8 | ((data[5] & 0xFF)));
		short restHigh = (short) ((data[6] & 0xFF)  << 8 | ((data[7] & 0xFF)));
		byte[] icmpData = new byte[data.length - 8];
		System.arraycopy(data, 8, icmpData, 0, icmpData.length);
		var res = new ICMPMessage(type, code, checksum, restLow, restHigh, icmpData, new PseudoHeader());
		return res;
	}

}
