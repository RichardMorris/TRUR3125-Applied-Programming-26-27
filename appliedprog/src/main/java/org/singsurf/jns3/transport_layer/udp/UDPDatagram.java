package org.singsurf.jns3.transport_layer.udp;

import org.singsurf.jns3.Jns3Logger;
import org.singsurf.jns3.OnesComplementNumber;
import org.singsurf.jns3.generic_protocol.ProtocolContainer;
import org.singsurf.jns3.network_layer.IPAddress;
import org.singsurf.jns3.network_layer.IPPacket;
import org.singsurf.jns3.network_layer.IPProtocol;
import org.singsurf.jns3.transport_layer.AddressQuartet;
import org.singsurf.jns3.transport_layer.PortAddr;

/**
 * Represents a UDP datagram.
 * <p>
 * They are encapsulated in IP packets with protocol number is 0x11 (17),
 * It is connection less, unreliable, not ordered, and fast.
 * <p>
 *  A UDPDatagram header contains:
 * <ul>
 * <li>Source Port: 2 bytes
 * <li>Destination Port: 2 bytes
 * <li>Length: 2 bytes
 * <li> Checksum: 2 bytes, unused
 * </ul>
 * <p>
 * See <a href="https://en.wikipedia.org/wiki/User_Datagram_Protocol">UDP</a> in Wikipedia
 * and <a href="https://www.rfc-editor.org/info/rfc768/">RFC 768</a>.
 **/
public class UDPDatagram implements ProtocolContainer {
	final short sourcePort;
	final short destinationPort;
	final short length;
	short checksum;
	final byte[] contents;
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
			short length) { }
	
	/**
	 * Simple constructor used by applications for creating the initial UDP datagram,
	 * with the pseudo header set to zero addresses and a zero checksum.
	 * @param sourcePort
	 * @param destinationPort
	 * @param contents
	 */
	public UDPDatagram(short sourcePort, short destinationPort, byte[] contents) {
		this.sourcePort = sourcePort;
		this.destinationPort = destinationPort;
		this.length = (short) (contents.length+ 8); // 8 bytes for the UDP header
		this.checksum = 0;
		this.contents = contents;
		this.psudoHeader = new PseudoHeader(IPProtocol.ANY_ADDRESS, IPProtocol.ANY_ADDRESS, 
				UDPProtocol.UDP_PROTOCOL, length);
//		this.checksum = calculateHeaderChecksum().getComplement().getValue();
	}

	/**
	 * Constructor with a pseudo-header
	 * @param srcPort source port
	 * @param destPort destination port
	 * @param contents payload
	 * @param psudoHeader used for calculating the checksum, not transmitted
	 */
	public UDPDatagram(short srcPort, short destPort, byte[] contents, PseudoHeader psudoHeader) {
		this.sourcePort = srcPort;
		this.destinationPort = destPort;
		this.length = (short) (contents.length+ 8); // 8 bytes for the UDP header
		this.contents = contents;
		this.psudoHeader = psudoHeader;
		this.checksum = calculateHeaderChecksum((short) 0).getComplement().getValue();
	}

	/**
	 * Uses the provided checksum
	 * @param srcPort source port
	 * @param destPort destination port
	 * @param check checksum - used rather than recalculated
	 * @param origLen original length of the datagram
	 * @param contents payload
	 * @param psudoHeader used for calculating the checksum, not transmitted
	 */
	UDPDatagram(short srcPort, short destPort, 
			short check, short origLen, 
			byte[] contents, PseudoHeader psudoHeader) {
		this.sourcePort = srcPort;
		this.destinationPort = destPort;
		this.length = origLen; // 8 bytes for the UDP header
		this.checksum = check;
		this.contents = contents;
		this.psudoHeader = psudoHeader;
	}

	
	public byte[] getContents() {
		return contents;
	}
	
	public byte[] getBytes() {
		byte[] datagram = new byte[length];
		datagram[0] = (byte) (sourcePort >> 8);
		datagram[1] = (byte) (sourcePort & 0xFF);
		datagram[2] = (byte) (destinationPort >> 8);
		datagram[3] = (byte) (destinationPort & 0xFF);
		datagram[4] = (byte) (length >> 8);
		datagram[5] = (byte) (length & 0xFF);
		datagram[6] = (byte) (checksum >> 8);
		datagram[7] = (byte) (checksum & 0xFF);
		System.arraycopy(contents, 0, datagram, 8, contents.length);
		return datagram;
	}
	


	public OnesComplementNumber calculateHeaderChecksum(short check) {
        var sum = new OnesComplementNumber((byte) 0, psudoHeader.protocol);

        sum = sum.add(psudoHeader.sourceIP.getHighWord());
        sum = sum.add(psudoHeader.sourceIP.getLowWord());
        sum = sum.add(psudoHeader.destinationIP.getHighWord());
        sum = sum.add(psudoHeader.destinationIP.getLowWord());
        sum = sum.add(psudoHeader.protocol, (byte) 0);
        sum = sum.add(psudoHeader.length); 
        sum = sum.add(sourcePort);
        sum = sum.add(destinationPort);
        sum = sum.add(length); 
        sum = sum.add(check);
        sum.add(contents);

        return sum;
    }

	@Override
	public boolean isValid() {
		return calculateHeaderChecksum(checksum).equals(OnesComplementNumber.MINUS_ZERO);
	}


	public String toString() {
		return "UDPDatagram [srcPort=" + Short.toUnsignedInt(sourcePort) 
			+ ", destPort=" + Short.toUnsignedInt(destinationPort)
			+ ", length=" + length
			+ ", checksum=" + String.format("0x%04X", checksum) 
			+ ", contents=" + new String(contents) + "]";
	}

	public String toHeaderString() {
		return "UDPDatagram[srcPort=" + Short.toUnsignedInt(sourcePort)
		+ ", destPort=" + Short.toUnsignedInt(destinationPort)
		+ ", len=" + length
		+ ", check=" + String.format("0x%04X", checksum) + "]";
	}

	// Getters
	
	public short getSourcePort() {
		return sourcePort;
	}
	
	public short getDestinationPort() {
		return destinationPort;
	}
	
	public AddressQuartet getAddressQuartet() {
		return new AddressQuartet(psudoHeader.sourceIP(), sourcePort, 
				psudoHeader.destinationIP(), destinationPort);
	}

	public PortAddr getSourcePortAddr() {
		return new PortAddr(psudoHeader.sourceIP(), sourcePort);
	}
	
	public short getLength() {
		return length;
	}
	
	public short getChecksum() {
		return checksum;
	}

	public PseudoHeader getPsudoHeader() {
		return this.psudoHeader;
	}

	private UDPDatagram cloneWithChecksum(short checksum) {
		return new UDPDatagram(sourcePort, destinationPort, checksum, length, contents, psudoHeader);
	}
	/**
	 * Converts this UDP datagram into an IP packet with the given source and destination IP addresses and TTL.
	 * The psudo header is updated with the provided source and destination IP addresses
	 * and the checksum computed.
	 *
	 * @param srcIP the source IP address
	 * @param destIP the destination IP address
	 * @param ttl the time-to-live value for the IP packet
	 * @return an IPPacket containing this UDP datagram
	 */
	public IPPacket toIPPacket(IPAddress srcIP, IPAddress destIP, int ttl) {
		this.psudoHeader = new PseudoHeader(srcIP, destIP, UDPProtocol.UDP_PROTOCOL, length);
//		this.checksum = 0;
		this.checksum = calculateHeaderChecksum((short) 0).getComplement().getValue();
		return new IPPacket(UDPProtocol.UDP_PROTOCOL, ttl, srcIP, destIP, this.getBytes());
	}
	
	public IPPacket toIPPacket2(IPAddress srcIP, IPAddress destIP, int ttl) {
//		this.psudoHeader = new PseudoHeader(srcIP, destIP, UDPProtocol.UDP_PROTOCOL, length);
//		var checksum = calculateHeaderChecksum((short) 0).getComplement().getValue();
//		var datagramWithChecksum = cloneWithChecksum(checksum);
		return new IPPacket(UDPProtocol.UDP_PROTOCOL, ttl, srcIP, destIP, getBytes());
	}

	/**
	 * Creates a UDPDatagram from the given byte array and pseudo header.
	 * Checksum and length are calculated from the datagram and pseudo header.
	 * An error is logged if the length field does not match the length of the datagram.
	 * @param datagram the byte array containing the UDP datagram
	 * @param psudo the pseudo header used for checksum calculation
	 * @return a new UDPDatagram instance
	 */
	public static UDPDatagram fromBytes(byte[] datagram, PseudoHeader psudo) {
		short sourcePort = (short) ((datagram[0] << 8) | (datagram[1] & 0xFF));
		short destinationPort = (short) ((datagram[2] << 8) | (datagram[3] & 0xFF));
		short length = (short) ((datagram[4] << 8) | (datagram[5] & 0xFF));
		if(length != datagram.length) {
			Jns3Logger.logError("UDPDatagram", "Length field in UDP datagram "+length+"does not match length of bytes" + datagram.length);
		}
//		short checksum = (short) ((datagram[6] << 8) | (datagram[7] & 0xFF));
		byte[] contents = new byte[length - 8];
		System.arraycopy(datagram, 8, contents, 0, contents.length);
		return new UDPDatagram(sourcePort, destinationPort, contents,psudo);
	}

	/**
	 * Creates a UDPDatagram from the given byte array and pseudo header.
	 * Checksum and length are taken from the datagram, not recalculated,
	 * so may produce an invalid UDPDatagram if the checksum is incorrect, 
	 * and the length field may not match the length of the datagram
	 * @param datagram the byte array containing the UDP datagram
	 * @param psudo the pseudo header used for checksum calculation
	 * @return a new UDPDatagram instance
	 * @since Week 18
	 */
	public static UDPDatagram unsafeFromBytes(byte[] datagram, PseudoHeader psudo) {
		if(datagram.length < 8) {
			byte [] errorData = new byte[8];
			System.arraycopy(datagram, 0, errorData, 0, datagram.length);
			datagram = errorData;
		}
		short sourcePort = (short) ((datagram[0] << 8) | (datagram[1] & 0xFF));
		short destinationPort = (short) ((datagram[2] << 8) | (datagram[3] & 0xFF));
		short origLen = (short) ((datagram[4] << 8) | (datagram[5] & 0xFF));
		short checksum = (short) ((datagram[6] << 8) | (datagram[7] & 0xFF));
		short length = (short) (datagram.length);
		byte[] contents = new byte[length - 8];
		System.arraycopy(datagram, 8, contents, 0, contents.length);
		return new UDPDatagram(sourcePort, destinationPort, checksum, origLen, contents, psudo);
	}

	public static boolean isExtractable(byte[] contents2) {
		return (contents2.length >= 8);
	}


}
