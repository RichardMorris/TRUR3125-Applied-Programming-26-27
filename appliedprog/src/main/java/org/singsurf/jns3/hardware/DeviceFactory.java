package org.singsurf.jns3.hardware;

import java.util.ArrayList;
import java.util.List;

import org.singsurf.jns3.Jns3Logger;
import org.singsurf.jns3.application_layer.dhcp.DHCPProtocol;
import org.singsurf.jns3.application_layer.dns.DNSProtocol;
import org.singsurf.jns3.data_link_layer.EthernetProtocol;
import org.singsurf.jns3.data_link_layer.MACAddress;
import org.singsurf.jns3.data_link_layer.arp.ARPProtocol;
import org.singsurf.jns3.generic_protocol.Protocol;
import org.singsurf.jns3.network_layer.IPAddress;
import org.singsurf.jns3.network_layer.IPPrefix;
import org.singsurf.jns3.network_layer.IPProtocol;
import org.singsurf.jns3.network_layer.SubnetMask;
import org.singsurf.jns3.network_layer.icmp.ICMPProtocol;
import org.singsurf.jns3.network_layer.routing.RoutingProtocol;
import org.singsurf.jns3.physical_layer.PhysicalProtocol;
import org.singsurf.jns3.transport_layer.tcp.TCPProtocol;
import org.singsurf.jns3.transport_layer.udp.UDPProtocol;

/**
 * A factory for creating network devices such as PCs, switches, and hubs.
 * Also manages the creation of unique MAC and IP addresses for devices.
 */
public class DeviceFactory {
	static DeviceFactory instance = new DeviceFactory();
    List<MACAddress> macAddresses = new ArrayList<>();
    List<IPAddress> ipAddresses = new ArrayList<>();
    List<ProtocolDevice> devices = new ArrayList<>();

    public DeviceFactory() {
        macAddresses.add(MACAddress.BROADCAST_MAC);
        ipAddresses.add(IPProtocol.LIMITED_MULTICAST_ADDRESS);
    }

    public MACAddress createMACAddress() {
        int[] bytes = new int[6];
        MACAddress mac = null;
        do {
            for (int i = 0; i < 6; i++) {
                bytes[i] = (int) (Math.random() * 256);
            }
            mac = new MACAddress(bytes);
        } while (macAddresses.contains(mac));
        macAddresses.add(mac);
        return mac;
    }

    /**
     * Creates a new local IP address in the 192.168.x.x range.
     * @return A new local IP address
     */
    public IPAddress createLocalIPAddress() {
        int[] bytes = new int[4];
        IPAddress ip = null;
        bytes[0] = 192;
        bytes[1] = 168;
        do {
            bytes[2] = (int) (Math.random() * 256);
            bytes[3] = (int) (1+Math.random() * 254);
            ip = new IPAddress(bytes);
        } while (ipAddresses.contains(ip));
        ipAddresses.add(ip);
        return ip;
    }

    private IPPrefix createPublicPrefix() {
        int[] bytes = new int[4];
        IPAddress ip = null;
        bytes[0] = 81;
        bytes[3] = 0;
        do {
            bytes[1] = (int) (Math.random() * 256);
            bytes[2] = (int) (Math.random() * 256);
            ip = new IPAddress(bytes);
        } while (ipAddresses.contains(ip));
        ipAddresses.add(ip);
        return new IPPrefix(ip, 24);
	}

    byte nextSequentialIP = 2;
    
    /**
	 * Creates a new sequential local IP address in the 192.168.1.x range, starting 
	 * from 2.
	 * First call should be reserved for the router, subsequent calls for PCs.
	 * @return A new sequential local IP address
	 */
    public IPAddress createSequentialLocalIPAddress() {
        int[] bytes = new int[4];
        bytes[0] = 192;
        bytes[1] = 168;
        bytes[2] = 1;
        bytes[3] = nextSequentialIP;
        var ip = new IPAddress(bytes);
        ipAddresses.add(ip);
        ++nextSequentialIP;
        return ip;
    }
    
	public void resetSequentialLocalIPAddress() {
		nextSequentialIP = 2;		
	}

    byte nextSequentialMAC = 0;
    
    public MACAddress createSequentialMACAddress() {
		int[] bytes = new int[6];
		bytes[0] = 0x11;
		bytes[1] = 0x22;
		bytes[2] = 0x33;
		bytes[3] = 0x44;
		bytes[4] = 0x55;
		bytes[5] = nextSequentialMAC;
		var mac = new MACAddress(bytes);
		macAddresses.add(mac);
		++nextSequentialMAC;
		return mac;
	}

    public PC createPC(String name) {
        MACAddress mac = createMACAddress();
        IPAddress ip = createLocalIPAddress();
        return createPC(name, ip, mac);
    }
    
	public PC createPC(String name, IPAddress ip) {
        MACAddress mac = createMACAddress();
        return createPC(name, ip, mac);
	}

        
    public PC createPC(String name, IPAddress ip, MACAddress mac) {
        // boot logic for the PC
        var pc = new PC(name, mac, ip);
        devices.add(pc);

        var physicalProtocol = new PhysicalProtocol(pc);

        EthernetProtocol ethernetProtocol = new EthernetProtocol(pc);
        physicalProtocol.register(ethernetProtocol);
        
        ARPProtocol arpProtocol = new ARPProtocol(pc,false);
        ethernetProtocol.register(arpProtocol);

        IPProtocol ipProtocol = new IPProtocol(pc,false);
        ethernetProtocol.register(ipProtocol);

        ICMPProtocol icmpProtocol = new ICMPProtocol(pc);
        ipProtocol.register(icmpProtocol);
        		
        UDPProtocol udpProtocol = new UDPProtocol(pc);
        ipProtocol.register(udpProtocol);

        DHCPProtocol dhcpProtocol = new DHCPProtocol(pc, false);
		udpProtocol.register(dhcpProtocol);
        
        DNSProtocol dnsProtocol = new DNSProtocol(pc, DNSProtocol.Type.CLIENT);
        udpProtocol.register(dnsProtocol);

        TCPProtocol tcpProtocol = new TCPProtocol(pc);
        ipProtocol.register(tcpProtocol);

		pc.setMulticastAddress(new IPAddress("192.168.1.255"));
		pc.setSubnetMask(new SubnetMask(IPProtocol.ANY_ADDRESS));
        return pc;
    }

    public HomeRouter createHomeRouter(String name) {
    	var prefix = DeviceFactory.getInstance().createPublicPrefix();
    	return createHomeRouter(name, prefix);
    }
    	
    public HomeRouter createHomeRouter(String name, IPPrefix prefix) {
		HomeRouter router = new HomeRouter(name, 
				DeviceFactory.getInstance().createMACAddress(),
				new IPAddress("192.168.1.1"),
				prefix);
        devices.add(router);
    	router.setDnsServer(router.getIPAddress());

		var phys = new PhysicalProtocol(router);
		
		var eth = new EthernetProtocol(router);
		phys.register(eth);
		
		var arpProtocol= new ARPProtocol(router,true);
		eth.register(arpProtocol);
		
		var ipProtocol = new IPProtocol(router,true);
		eth.register(ipProtocol);

		var routingProtocol = new RoutingProtocol(router);
		ipProtocol.register(routingProtocol);
		
		var imcp = new ICMPProtocol(router);
		ipProtocol.register(imcp);
		
		var udp = new UDPProtocol(router);
		ipProtocol.register(udp);
		
		var dhcp = new DHCPProtocol(router,true);
		udp.register(dhcp);

        DNSProtocol dnsProtocol = new DNSProtocol(router, DNSProtocol.Type.SERVER);
        udp.register(dnsProtocol);

		router.setSubnetMask(new SubnetMask("255.255.255.0"));
		router.setMulticastAddress(router.getSubnetMask().calcBroadcastAddress(router.getIPAddress()));

		return router;
    }

    public ISP createISP(String name, IPAddress ipAddress, IPPrefix prefix) {
    	ISP isp = new ISP(name, 
				DeviceFactory.getInstance().createMACAddress(),
				ipAddress, prefix, 10);
        devices.add(isp);
    	isp.setDnsServer(isp.getIPAddress());

		var phys = new PhysicalProtocol(isp);
		
		var eth = new EthernetProtocol(isp);
		phys.register(eth);
		
		@SuppressWarnings("unused")
		var arpProtocol= new ARPProtocol(isp,true);
//		eth.register(arpProtocol);
		
		var ipProtocol = new IPProtocol(isp,true);
		eth.register(ipProtocol);

		var routingProtocol = new RoutingProtocol(isp);
		ipProtocol.register(routingProtocol);
		
		var imcp = new ICMPProtocol(isp);
		ipProtocol.register(imcp);
		
		var udp = new UDPProtocol(isp);
		ipProtocol.register(udp);
		
		var dhcp = new DHCPProtocol(isp,true);
		udp.register(dhcp);

        var dns = new DNSProtocol(isp, DNSProtocol.Type.RESOLVER);
        udp.register(dns);

		isp.setSubnetMask(new SubnetMask("255.255.255.0"));
//		isp.setMulticastAddress(isp.getSubnetMask().calcBroadcastAddress(isp.getIPAddress()));

		return isp;
    }

	public NameServer createNameServer(String name, IPAddress ip) {
        // boot logic for the PC
    	var mac = DeviceFactory.getInstance().createMACAddress();
        var ns = new NameServer(name, mac, ip);
        devices.add(ns);

        var physicalProtocol = new PhysicalProtocol(ns);

        EthernetProtocol ethernetProtocol = new EthernetProtocol(ns);
        physicalProtocol.register(ethernetProtocol);
        
        @SuppressWarnings("unused")
		ARPProtocol arpProtocol = new ARPProtocol(ns,false);
//        ethernetProtocol.register(arpProtocol);

        IPProtocol ipProtocol = new IPProtocol(ns,false);
        ethernetProtocol.register(ipProtocol);

		ICMPProtocol icmpProtocol = new ICMPProtocol(ns);
        ipProtocol.register(icmpProtocol);
        		
        UDPProtocol udpProtocol = new UDPProtocol(ns);
        ipProtocol.register(udpProtocol);
        
        DNSProtocol dnsProtocol = new DNSProtocol(ns, DNSProtocol.Type.NAME_SERVER);
        udpProtocol.register(dnsProtocol);

        TCPProtocol tcpProtocol = new TCPProtocol(ns);
        ipProtocol.register(tcpProtocol);

//		pc.setMulticastAddress(new IPAddress("192.168.1.255"));
		ns.setSubnetMask(new SubnetMask(IPProtocol.ANY_ADDRESS));
        return ns;
    }

    public TheInternet createTheInternet(String name) {

    	TheInternet internet = new TheInternet(name, 
				DeviceFactory.getInstance().createMACAddress(),
				new IPAddress("195.66.226.16"),10);
        devices.add(internet);

		var phys = new PhysicalProtocol(internet);
		
		var eth = new EthernetProtocol(internet);
		phys.register(eth);
		
		@SuppressWarnings("unused")
		var arpProtocol= new ARPProtocol(internet,true);
//		eth.register(arpProtocol);
		
		var ipProtocol = new IPProtocol(internet,true);
		eth.register(ipProtocol);

		var routingProtocol = new RoutingProtocol(internet);
		ipProtocol.register(routingProtocol);

		var imcp = new ICMPProtocol(internet);
		ipProtocol.register(imcp);
		
		var udp = new UDPProtocol(internet);
		ipProtocol.register(udp);
		
//		internet.setMulticastAddress(new IPAddress("192.168.1.255"));
		internet.setSubnetMask(new SubnetMask("0.0.0.0"));

		return internet;
    }

	public Switch createSwitch(String name, int numPorts) {
        var sw = new Switch(name, numPorts);
        return sw;
    }

    public Hub createHub(String name, int numPorts) {
        var hub = new Hub(name, numPorts);
        return hub;
    }

	public static DeviceFactory getInstance() {
		return instance;
	}

	public <T extends Protocol> void setLogLevel(Class<T> cl, Jns3Logger.LogLevel level) {
		for(var d: devices) {
			d.setLogLevel(cl, level);
		}	
	}

	public List<ProtocolDevice> getDevices() {
		return devices;
	}

	
}
