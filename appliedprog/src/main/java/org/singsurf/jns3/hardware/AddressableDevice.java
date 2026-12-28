package org.singsurf.jns3.hardware;

import org.singsurf.jns3.data_link_layer.MACAddress;
import org.singsurf.jns3.network_layer.IPAddress;

/**
 * An addressable device is a device that has a name, MAC address and an IP address.
 */
public interface AddressableDevice {
	
    MACAddress getMACAddress();

    IPAddress getIPAddress();

	IPAddress getMulticastAddress();

}