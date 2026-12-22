package org.singsurf.jns3.hardware;

import org.singsurf.jns3.data_link_layer.EthernetFrame;
import org.singsurf.jns3.physical_layer.PhysicalEndPoint;
import org.singsurf.jns3.physical_layer.PhysicalProtocol;

/**
 * Base class for devices that have multiple ports. 
 * 
 * See <a href="../../../../../../Week6.md">Week 6</a> for details on Hub's and Switches.
 */
public abstract class MultiPortDevice implements NamedDevice {
	PhysicalProtocol physicalProtocol;
    String name;
    int numPorts;
    Port[] ports;

    public MultiPortDevice(String name, int numPorts) {
        this.name = name;
        this.numPorts = numPorts;
        this.ports = new Port[numPorts];
        for (int i = 0; i < numPorts; i++) {
            this.ports[i] = new Port(this, i);
        }
    }

    public Port getPort(int portNumber) {
        if (portNumber < 0 || portNumber >= numPorts) {
            throw new IllegalArgumentException("Invalid port number: " + portNumber);
        }
        return ports[portNumber];
    }

    public PhysicalEndPoint getEndPoint(int portNumber) {
        return ports[portNumber].bep;
    }

    public String getName() {
        return name;
    }

    public void sendFrame(int portNumber, EthernetFrame frame) {
        if (ports[portNumber].isConnected()) {
                    ports[portNumber].send(frame);
        }
    }

    public abstract void receiveFrame(int portNumber, EthernetFrame frame);
}
