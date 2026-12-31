package org.singsurf.jns3.generic_protocol.visitors;

import org.singsurf.jns3.Jns3Utils;
import org.singsurf.jns3.application_layer.dhcp.DHCPMessage;
import org.singsurf.jns3.application_layer.dhcp.DHCPProtocol;
import org.singsurf.jns3.application_layer.dns.DNSMessage;
import org.singsurf.jns3.application_layer.dns.DNSProtocol;
import org.singsurf.jns3.data_link_layer.EthernetFrame;
import org.singsurf.jns3.data_link_layer.EthernetProtocol;
import org.singsurf.jns3.data_link_layer.arp.ARPMessage;
import org.singsurf.jns3.data_link_layer.arp.ARPProtocol;
import org.singsurf.jns3.generic_protocol.ProtocolContainer;
import org.singsurf.jns3.generic_protocol.UpperPort;
import org.singsurf.jns3.hardware.DeviceFactory;
import org.singsurf.jns3.hardware.ProtocolDevice;
import org.singsurf.jns3.network_layer.IPPacket;
import org.singsurf.jns3.network_layer.IPProtocol;
import org.singsurf.jns3.network_layer.icmp.ICMPMessage;
import org.singsurf.jns3.network_layer.icmp.ICMPProtocol;
import org.singsurf.jns3.transport_layer.SocketMessage;
import org.singsurf.jns3.transport_layer.tcp.TCPProtocol;
import org.singsurf.jns3.transport_layer.tcp.TCPSegment;
import org.singsurf.jns3.transport_layer.udp.UDPDatagram;
import org.singsurf.jns3.transport_layer.udp.UDPProtocol;

/**
 * A visitor that generates a string representation of the protocol container and its children.
 * Each layer in the string is include on a separate line
 * indented to show the hierarchy of the protocol stack.
 * 
 * <p>
 * For fragmented packets the first fragment will contain a complete header
 * it is displayed like
 * {@snippet :
 * IPPacket[ver=4,src=192.168.114.104,dst=192.168.2.76,hlen=5,tos=0,len=572,id=1,flags=0x04,offset=0,ttl=64,proto=6,checksum=0x0134]
 *   !TCPDatagram[srcPort=80, destPort=1234, seqNum=87654321, ackNum=12345678, DO=0x50, flags=PSH-ACK, WS=2048, checksum=0xBFB0, UP=0, contents=532]
 * }
 * Subsequent fragments have a known protocol type but the header is incomplete and are displayed like
 * {@snippet :
 * IPPacket[ver=4,src=192.168.114.104,dst=192.168.2.76,hlen=5,tos=0,len=572,id=1,flags=0x04,offset=69,ttl=64,proto=6,checksum=0xFF0B]
 *   !TCPDatagram(fragment)
 * }
 * 
 * @since Week 18
 */
public class ToStringVisitor extends AbstractVisitor<String> {
	private static final String INDENT_STR = "  ";

	public ToStringVisitor(ProtocolDevice device) {
		super(device);
	}

	public ToStringVisitor() {
		super(DeviceFactory.getInstance().createPC("dummy"));
	}

	/**
	 * Main entry point for generating a string representation of a protocol container
	 * and its children.
	 * @param container the frame or packet or other type of message to generate a string representation for.
	 * @return a string representation of the container and its children
	 */
	public String toString(ProtocolContainer container) {
		return start(container);
	}
	
	String indent(String str) {
		String[] lines = str.split("\n");
		StringBuilder sb = new StringBuilder();
		for(String line: lines) {
			sb.append(INDENT_STR).append(line).append('\n');
		}
		return sb.toString();
	}
	
	/**
	 * A template method that handles the common logic of visiting a protocol container and its children.
	 * <p>
	 * @param <T> The type of the protocol container.
	 * @param prot The protocol to visit.
	 * @param container The protocol container to process.
	 * @return a string representation of the protocol container and its children, or null if no children were found.
	 */
	private <T extends ProtocolContainer> String innerVisit(UpperPort<T> prot, T container) {
		StringBuilder sb = new StringBuilder();
		sb.append(container.toHeaderString()).append('\n');
		boolean foundChild = false;
		for(var child: prot.getChildProtocols()) {
			var res = child.accept(this, container);
			if(res != null) {
				sb.append(indent(res));
				foundChild = true;
			}
		}
		if(!foundChild) {
			sb.append(INDENT_STR).append(new String(container.getContents())).append('\n');
		}
		return sb.toString();
	}
	
	@Override
	public String visit(EthernetProtocol protocol, EthernetFrame frame) {
		return innerVisit(protocol, frame);
	}

	@Override
	public String visit(IPProtocol protocol, IPPacket packet) {
		var str = innerVisit(protocol, packet);
		if(packet.isFragment()) {
			var lines = str.split("\n");
			StringBuilder sb = new StringBuilder();
			sb.append(lines[0]).append('\n');
			if(packet.getFragmentOffset() > 0) {
				var l1 = lines[1].strip().indexOf('[');
				sb.append(INDENT_STR).append("!").append(lines[1].strip().substring(0, l1)).append("(fragment)\n");
				sb.append(indent(indent(new String(packet.getContents())))).append('\n');
				//str = sb.toString();
			} else {
				sb.append(INDENT_STR).append("!").append(lines[1].strip()).append('\n');
				for(int i = 2; i < lines.length; i++) {
					sb.append(INDENT_STR).append(lines[i]).append('\n');
				}
			}
			return sb.toString();
		}
		return str;
	}

	@Override
	public String visit(ARPProtocol protocol, ARPMessage msg) {
		return msg.toString() + '\n';
	}

	@Override
	public String visit(ICMPProtocol protocol, ICMPMessage msg) {
		StringBuilder sb = new StringBuilder();
		sb.append(msg.toHeaderString()).append('\n');
		if(msg.getType() == ICMPMessage.TIME_EXCEEDED_TYPE 
			|| msg.getType() == ICMPMessage.PARAMETER_PROBLEM_TYPE 
			|| msg.getType() == ICMPMessage.DEST_UNREACHABLE_TYPE) {
			// Data contains the original IP header and the first 8 bytes of the original payload
			if(msg.getContents().length < 28) {
				var dump = Jns3Utils.odxc(msg.getContents());
				sb.append(indent(dump)).append('\n');
			} else {
				var ipHeader = msg.dataAsIPHeader();
				var contents = ipHeader.getContents();
				sb.append(INDENT_STR).append(ipHeader.toHeaderString()).append('\n');
				byte[] innerContents;
				if(ipHeader.getProtocol() == TCPProtocol.TCP_PROTOCOL) {
					var tcpSegment = TCPSegment.unsafeFromBytes(contents);
					sb.append(INDENT_STR).append(INDENT_STR).append(tcpSegment.toHeaderString()).append('\n');
					innerContents = tcpSegment.getContents();
				} else if(ipHeader.getProtocol() == UDPProtocol.UDP_PROTOCOL) {
					var udpDatagram = UDPDatagram.unsafeFromBytes(contents, null); 
					sb.append(INDENT_STR).append(INDENT_STR).append(udpDatagram.toHeaderString()).append('\n');
					innerContents = udpDatagram.getContents();
				} else if(ipHeader.getProtocol() == ICMPProtocol.IMCP_PROTOCOL) {
					var icmpMsg = ICMPMessage.unsafeFromBytes(contents);
					sb.append(INDENT_STR).append(INDENT_STR).append(icmpMsg.toHeaderString()).append('\n');
					innerContents = icmpMsg.getContents();
				} else {
					innerContents = contents;
				}
				if(innerContents.length > 0) {
					var dump = Jns3Utils.odxc(innerContents);
					if(innerContents == contents) {
						sb.append(indent(indent(dump))).append('\n');
					} else {
						sb.append(indent(indent(indent(dump)))).append('\n');
					}
				}				
			}
		} else if(msg.getContents().length > 0) {
			sb.append(INDENT_STR).append(new String(msg.getContents())).append('\n');
		}
		return sb.toString();
	}

	@Override
	public String visit(UDPProtocol protocol, UDPDatagram datagram) {
		StringBuilder sb = new StringBuilder();
		sb.append(datagram.toHeaderString()).append('\n');
		if(datagram.getContents().length == 0) {
			return sb.toString();
		}
		for(var child: protocol.getChildProtocols()) {
			var res = child.accept(this, datagram);
			if(res != null) {
				sb.append(indent(res));
				return sb.toString();
			}
		}
		if(datagram.getContents().length > 0) {
			sb.append(INDENT_STR).append(new String(datagram.getContents())).append('\n');
		}
		return sb.toString();
	}

	@Override
	public String visit(DHCPProtocol protocol, DHCPMessage msg) {
		StringBuilder sb = new StringBuilder();
		sb.append(msg.toHeaderString()).append('\n');
		var options = msg.getOptions();
		for(var option: options) {
			sb.append(INDENT_STR).append(option).append('\n');
		}
		return sb.toString();
	}

	@Override
	public String visit(TCPProtocol protocol, TCPSegment segment) {
		StringBuilder sb = new StringBuilder();
		sb.append(segment.toHeaderString()).append('\n');
		if(segment.getContents().length == 0) {
			return sb.toString();
		}
		SocketMessage msg = new SocketMessage(
				segment.getPseudoHeader().sourceIP(), segment.getSourcePort(), 
				segment.getPseudoHeader().destinationIP(), segment.getDestinationPort(), 
				segment.getContents());
		for(var child: protocol.getChildProtocols()) {
			var res = child.accept(this, msg);
			if(res != null) {
				sb.append(indent(res));
				return sb.toString();
			}
		}
		if(segment.getContents().length > 0) {
			sb.append(indent(new String(segment.getContents()))).append('\n');
		}
		return sb.toString();
	}

	@Override
	public String visit(DNSProtocol dnsProtocol, DNSMessage dnsMessage) {
		StringBuilder sb = new StringBuilder();
		var lines = dnsMessage.toString().split("\n");
		sb.append(lines[0]).append('\n');
		for(int i = 1; i < lines.length; i++) {
			sb.append(INDENT_STR).append(lines[i].trim()).append('\n');
		}
		return sb.toString();
	}
}
