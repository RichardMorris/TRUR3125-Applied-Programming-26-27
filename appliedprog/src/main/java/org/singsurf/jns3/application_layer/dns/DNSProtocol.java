package org.singsurf.jns3.application_layer.dns;

import org.singsurf.jns3.generic_protocol.LowerSocketAdapter;
import org.singsurf.jns3.generic_protocol.Protocol;
import org.singsurf.jns3.generic_protocol.ProtocolVisitor;
import org.singsurf.jns3.generic_protocol.SocketFactory;
import org.singsurf.jns3.hardware.ProtocolDevice;
import org.singsurf.jns3.transport_layer.udp.UDPDatagram;

public class DNSProtocol implements LowerSocketAdapter<UDPDatagram>, Protocol {
	public static final short DNS_PORT = 53;
	
	String name;
	ProtocolDevice device;
	
	public DNSProtocol(ProtocolDevice device) {
		this.device = device;
		this.name = device.getName() + "-DNS";
	}
	
	@Override
	public void setSocketFactory(SocketFactory<UDPDatagram> factory) {
		// TODO Auto-generated method stub
		
	}

	@Override
	public <R> R accept(ProtocolVisitor<R> visitor, UDPDatagram container) {
		if(container.getDestinationPort() != DNS_PORT && container.getSourcePort() != DNS_PORT) {
			return null;
		}
		var dnsMessage = DNSMessage.fromBytes(device,container.getContents());
		return visitor.visit(this, dnsMessage);
	}

	@Override
	public String getName() {
		return name;
	}
}
