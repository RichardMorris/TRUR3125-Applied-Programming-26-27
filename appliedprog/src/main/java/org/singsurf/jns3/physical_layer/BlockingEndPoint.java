package org.singsurf.jns3.physical_layer;

import org.singsurf.jns3.connections.BlockingConnection;
import org.singsurf.jns3.generic_protocol.Protocol;

/**
 * A PhysicalEndPoint that can be blocked depending on the state of the connection.
 */
public class BlockingEndPoint extends PhysicalEndPoint implements BlockingByteSender {
	MultiPortByteReceiver receiver;
	int portNumber;
	Protocol protocol;
	
	public BlockingEndPoint(PhysicalProtocol prot, int index) {
		this.portNumber = index;
		this.protocol = prot;
	}

	public boolean blocked() {
	    if (!isConnected()) {
	    	return true;
	    }
    	if (getConnection() instanceof BlockingConnection bc) {
			return bc.blocked(getReversed());
		}
    	return false;
	}
	
	@Override
	public void send(byte[] frame) {
		if(blocked()) {
            protocol.logError("Sending frame while blocked");
		} else {
			getConnection().send(frame, getReversed());
	    }
	}

	@Override
	public void receive(byte[] frame) {
		if(receiver != null) {
			receiver.receiveFrame(frame, portNumber);
		} else {
			protocol.logError("No byte receiver set");
		}		
	}

	public void setByteReceiver(MultiPortByteReceiver receiver) {
		this.receiver = receiver;
	}

	@Override
	public String getName() {
		return protocol.getName() + "::" + portNumber;
	}
	

}
