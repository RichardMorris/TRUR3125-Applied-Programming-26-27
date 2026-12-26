package org.singsurf.jns3.physical_layer;

/**
 * Receives frames from multiple ports.
 */
public interface MultiPortByteReceiver {
	
	public void receiveFrame(byte[] frame, int portNumber);

}