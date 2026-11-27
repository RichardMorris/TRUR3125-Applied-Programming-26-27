package org.singsurf.jns3.transport_layer.tcp;

import org.singsurf.jns3.network_layer.IPAddress;

public record AddressQuartet(
		IPAddress localIP, short localPort, 
		IPAddress remoteIP, short remotePort) {
}
