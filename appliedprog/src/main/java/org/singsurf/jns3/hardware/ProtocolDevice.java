package org.singsurf.jns3.hardware;

import java.util.ArrayList;
import java.util.List;

import org.singsurf.jns3.Jns3Logger;
import org.singsurf.jns3.Jns3Logger.LogLevel;
import org.singsurf.jns3.application_layer.dhcp.DHCPProtocol;
import org.singsurf.jns3.application_layer.dns.DNSProtocol;
import org.singsurf.jns3.data_link_layer.EthernetProtocol;
import org.singsurf.jns3.data_link_layer.MACAddress;
import org.singsurf.jns3.data_link_layer.arp.ARPProtocol;
import org.singsurf.jns3.generic_protocol.Protocol;
import org.singsurf.jns3.network_layer.IPAddress;
import org.singsurf.jns3.network_layer.IPProtocol;
import org.singsurf.jns3.network_layer.SubnetMask;
import org.singsurf.jns3.network_layer.icmp.ICMPProtocol;
import org.singsurf.jns3.network_layer.routing.RoutingProtocol;
import org.singsurf.jns3.physical_layer.PhysicalProtocol;
import org.singsurf.jns3.transport_layer.tcp.TCPProtocol;
import org.singsurf.jns3.transport_layer.udp.UDPProtocol;

/**
 * Abstract class representing a network device that 
 * has a protocol stack and can be addressed using MAC and IP addresses.
 */
public abstract class ProtocolDevice implements AddressableDevice {
	
	String name;
	MACAddress macAddress;
	IPAddress ipAddress;
	IPAddress multiCastIP;
	SubnetMask subnetMask;
	IPAddress defaultGateway;
	IPAddress dnsServer;
	int numInternalPorts;
	int numExternalPorts;
	
	List<Protocol> protocols = new ArrayList<>();
	PhysicalProtocol physicalProtocol;
	EthernetProtocol ethernetProtocol;
	ARPProtocol arpProtocol;
	IPProtocol ipProtocol;
	RoutingProtocol routingProtocol;
	ICMPProtocol icmpProtocol;
	UDPProtocol udpProtocol;
	DHCPProtocol dhcpProtocol;
	TCPProtocol tcpProtocol;
	DNSProtocol dnsProtocol;

	protected ProtocolDevice(String name, 
			MACAddress macAddress, IPAddress ipAddress,
			int numPorts) {
		this.name = name;
		this.macAddress = macAddress;
		this.ipAddress = ipAddress;
		this.numInternalPorts = numPorts;
		this.numExternalPorts = 0;
	}

	protected ProtocolDevice(String name, 
			MACAddress macAddress, IPAddress ipAddress,
			int numInternalPorts, int numExternalPorts) {
		this.name = name;
		this.macAddress = macAddress;
		this.ipAddress = ipAddress;
		this.numInternalPorts = numInternalPorts;
		this.numExternalPorts = numExternalPorts;
	}

	public void addProtocol(Protocol prot) {
		protocols.add(prot);
		switch(prot) {
		case PhysicalProtocol pp -> physicalProtocol = pp;
		case EthernetProtocol ep -> ethernetProtocol = ep;
		case ARPProtocol ap -> arpProtocol = ap;
		case IPProtocol ipp -> ipProtocol = ipp;
		case RoutingProtocol rp -> routingProtocol = rp;
		case ICMPProtocol icmpp -> icmpProtocol = icmpp;
		case UDPProtocol udpp -> udpProtocol = udpp;
		case DHCPProtocol dhcpp -> dhcpProtocol = dhcpp;
		case TCPProtocol tcpp -> tcpProtocol = tcpp;
		case DNSProtocol dnsp -> dnsProtocol = dnsp;
		default -> {}
		}
	}

	public <T extends Protocol> T getProtocol(Class<T> cl) {
		for(Protocol p: protocols) {
			if(cl.isInstance(p)) {
				return cl.cast(p);
			}
		}
		Jns3Logger.logError(name, "Protocol " + cl.getSimpleName() + " not found in device " + name);
		return null;
	}

	public <T extends Protocol> T getProtocolUnchecked(Class<T> cl) {
		for(Protocol p: protocols) {
			if(cl.isInstance(p)) {
				return cl.cast(p);
			}
		}
		return null;
	}

	public <T extends Protocol> void setLogLevel(Class<T> cl, LogLevel level) {
		Protocol p = getProtocolUnchecked(cl);
		if(p != null) {
			p.setLogLevel(level);
		}
	}


	public PhysicalProtocol getPhysicalProtocol() {
		return physicalProtocol;
	}

	public EthernetProtocol getEthernetProtocol() {
		return ethernetProtocol;
	}

	public ARPProtocol getArpProtocol() {
		return arpProtocol;
	}

	public IPProtocol getIPProtocol() {
		return ipProtocol;
	}

	public RoutingProtocol getRoutingProtocol() {
		return routingProtocol;
	}

	public ICMPProtocol getICMPProtocol() {
		return icmpProtocol;
	}

	public UDPProtocol getUDPProtocol() {
		return udpProtocol;
	}

	public DHCPProtocol getDHCPProtocol() {
		return dhcpProtocol;
	}

	public TCPProtocol getTCPProtocol() {
		return tcpProtocol;
	}

	public DNSProtocol getDNSProtocol() {
		return dnsProtocol;
	}
	
	public String getName() {
	    return name;
	}

	@Override
	public MACAddress getMACAddress() {
	    return macAddress;
	}

	@Override
	public IPAddress getIPAddress() {
	    return ipAddress;
	}

	public IPAddress getMulticastAddress() {
		return multiCastIP;
	}

	public void setMulticastAddress(IPAddress ip) {
		multiCastIP = ip;
		var ap = getArpProtocol();
		ap.put(multiCastIP, MACAddress.BROADCAST_MAC);
	}

	public void setIPAddress(IPAddress ip) {
		ipAddress = ip;
	}

	public abstract Terminal getTerminal();

	public SubnetMask getSubnetMask() {
		return subnetMask;
	}

	public void setSubnetMask(SubnetMask subnetMask) {
		this.subnetMask = subnetMask;		
	}

	public IPAddress getDefaultGateway() {
		return defaultGateway;
	}

	public void setDefaultGateway(IPAddress defaultGateway) {
		this.defaultGateway = defaultGateway;
	}

	/**
	 * Checks if the given IP address is local to this device.
	 * An IP address is considered local if it matches the device's IP address,
	 * falls within the device's subnet, or is a multicast or zero address.
	 * @param ip The IP address to check.
	 * @return true if the IP address is local, false otherwise.
	 */
	public boolean isLocalAddress(IPAddress ip) {
		return subnetMask.matches(getIPAddress(), ip)
				|| ip.equals(getIPAddress())
				|| ip.equals(getMulticastAddress())
				|| ip.equals(IPProtocol.LIMITED_MULTICAST_ADDRESS)
				|| ip.equals(IPProtocol.ANY_ADDRESS);
	}

	public int getNumInternalPorts() {
		return numInternalPorts;
	}
	
	public int getNumExternalPorts() {
		return numExternalPorts;
	}

	public int getNumPorts() {
		return numInternalPorts + numExternalPorts;
	}

	public IPAddress getDnsServer() {
		return dnsServer;
	}

	public void setDnsServer(IPAddress dnsServer) {
		this.dnsServer = dnsServer;
	}

	
}