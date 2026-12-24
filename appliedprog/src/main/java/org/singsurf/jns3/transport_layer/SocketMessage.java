package org.singsurf.jns3.transport_layer;

import org.singsurf.jns3.Jns3Logger;
import org.singsurf.jns3.generic_protocol.ProtocolContainer;
import org.singsurf.jns3.network_layer.IPAddress;

/**
 * A message that can be sent or received through a TCPSocket.
 */
public class SocketMessage implements ProtocolContainer {
	IPAddress srcIP;
	IPAddress destIP;
	short srcPort;
	short destPort;
	byte[] contents;

	public SocketMessage(IPAddress srcIP, short srcPort, IPAddress destIP, short destPort, byte[] contents) {
		super();
		this.srcIP = srcIP;
		this.destIP = destIP;
		this.srcPort = srcPort;
		this.destPort = destPort;
		this.contents = contents;
	}

	public SocketMessage(AddressQuartet quartet, byte[] payload) {

		this.srcIP = quartet.localIP();
		this.destIP = quartet.remoteIP();
		this.srcPort = quartet.localPort();
		this.destPort = quartet.remotePort();
		this.contents = payload;
	}

	/**
	 * Not implemented
	 */
	@Override
	public byte[] getBytes() {
		Jns3Logger.logError("SocketMessage", "getBytes should not be called");
		return null;
	}

	@Override
	public byte[] getContents() {
		return contents;
	}

	@Override
	public boolean isValid() {
		return true;
	}

	@Override
	public String toHeaderString() {
		return String.format("SocketMessage[%s:%d->%s:%d]",
				srcIP,Short.toUnsignedInt(srcPort),
				destIP,Short.toUnsignedInt(destPort));
	}

	@Override
	public String toString() {
		var str = new String(contents);
		if(str.length()>15) {
			str = str.substring(0, 15);
		}
		return toHeaderString() + " "+ str.replace("\n", "\\n").replace("\r", "\\r");
	}

	public IPAddress getSrcIP() {
		return srcIP;
	}

	public IPAddress getDestIP() {
		return destIP;
	}

	public short getSrcPort() {
		return srcPort;
	}

	public short getDestPort() {
		return destPort;
	}

	public AddressQuartet getAddressQuartet() {
		return new AddressQuartet(srcIP, srcPort, destIP, destPort);
	}

	public PortAddr getSrcPortAddr() {
		return new PortAddr(srcIP, srcPort);
	}

	public PortAddr getDestPortAddr() {
		return new PortAddr(destIP, destPort);
	}
	
}
