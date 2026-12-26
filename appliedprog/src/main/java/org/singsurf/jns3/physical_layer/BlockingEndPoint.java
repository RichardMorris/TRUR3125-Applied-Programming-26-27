package org.singsurf.jns3.physical_layer;

import org.singsurf.jns3.Jns3Logger;
import org.singsurf.jns3.connections.BlockingConnection;

/**
 * A PhysicalEndPoint that can be blocked depending on the state of the connection.
 */
public class BlockingEndPoint extends PhysicalEndPoint implements BlockingByteSender {
	MultiPortByteReceiver receiver;
	int portNumber;
	
	public BlockingEndPoint(PhysicalProtocol prot, int index) {
		super(prot.getName());
		this.portNumber = index;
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
            Jns3Logger.logError(getName(), "Sending frame while blocked");
		} else {
			getConnection().send(frame, getReversed());
	    }
	}

	@Override
	public void receive(byte[] frame) {
		if(receiver != null) {
			receiver.receiveFrame(frame, portNumber);
		} else {
			Jns3Logger.logError(getName(), "No byte receiver set");
		}		
	}

	public void setByteReceiver(MultiPortByteReceiver receiver) {
		this.receiver = receiver;
	}
	

}
