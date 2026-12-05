package org.singsurf.jns3.transport_layer;

import org.singsurf.jns3.network_layer.IPAddress;

public record PortAddr(IPAddress ip, short port) {}