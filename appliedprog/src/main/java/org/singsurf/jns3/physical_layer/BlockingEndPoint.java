package org.singsurf.jns3.physical_layer;

import org.singsurf.jns3.Jns3Logger;

/**
 * A PhysicalEndPoint that can be blocked depending on the state of the connection.
 */
public class BlockingEndPoint extends PhysicalEndPoint implements BlockingByteSender {
	ByteReceiver byteReceiver;
	
	public BlockingEndPoint(String name) {
		super(name);
	}

	public BlockingEndPoint(PhysicalProtocol prot) {
		super(prot.getName());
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
		if(byteReceiver != null) {
			byteReceiver.receive(frame);
		} else {
			Jns3Logger.logError(getName(), "No byte receiver set");
		}		
	}

	void setByteReceiver(ByteReceiver byteReceiver) {
		this.byteReceiver = byteReceiver;
	}
	

}
