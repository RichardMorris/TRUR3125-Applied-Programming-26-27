package org.singsurf.jns3.hardware;

import org.singsurf.jns3.data_link_layer.MACAddress;
import org.singsurf.jns3.network_layer.IPAddress;
import org.singsurf.jns3.network_layer.IPPrefix;

/**
 * Represents domestic Internet Service Provider.
 * It has a fixed public IP address and prefix
 * It has a number of ports that can be used to connect to other devices.
 */ 
public class ISP extends RoutingDevice {
	public ISP(String name, MACAddress macAddress, IPAddress ipAddress, IPPrefix prefix, int numPorts) {
		
		super(name, macAddress, ipAddress, prefix, numPorts, 1);
		publicIP = ipAddress;
	}

	@Override
	public Terminal getTerminal() {
		return null;
	}
    
    @Override
	public boolean isLocalAddress(IPAddress ip) {
    	return ip.equals(getPublicIP());
	}

	@Override
    public String toString() {
        return "ISP\t" + getName() + "\t" + getMACAddress() 
        	+ "\t" + getIPAddress() + "\t" + getSubnetMask()
        	+ "\t" + getPublicIP() + "\t" + getPrefix();
    }

}
