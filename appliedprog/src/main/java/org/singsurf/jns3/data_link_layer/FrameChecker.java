package org.singsurf.jns3.data_link_layer;

import org.singsurf.jns3.generic_protocol.Protocol;
import org.singsurf.jns3.generic_protocol.visitors.ValidityChecker;

/**
 * A FrameHandler that checks the validity of Ethernet frames,
 * error are logged for invalid frames.
 */
public class FrameChecker implements FrameHandler{
	public static boolean USE_VALIDITY_CHECKER = true;
	Protocol protocol;

	ValidityChecker checker;
    public FrameChecker(Protocol prot) {
    	this.protocol = prot;
        this.checker = new ValidityChecker(prot.getDevice());
    }
    /**
     * Checks if the given Ethernet frame has a valid frame check sequence (CRC).
     * @param frame The Ethernet frame to be checked.
     * @return Invalid if the frame has an invalid CRC, IGNORED otherwise, as processing should continue.
     */
	@Override
	public HandlerStatus handle(EthernetFrame frame) {
        long crc = frame.getFrameCheck();
        long crc2 = frame.calcFrameCheck();
        if(crc != crc2) {
        	protocol.logError("Detected invalid CRC in frame: " + frame.toHeaderString());
        	return HandlerStatus.COMPLETED;
        }
		var srcMac = frame.getSource();
		if(srcMac.equals(MACAddress.BROADCAST_MAC)) {
			
			protocol.logError("Received frame with broadcast source MAC address");
        	return HandlerStatus.COMPLETED;
		}
		if(srcMac.equals(MACAddress.ZERO_MAC)) {
			protocol.logError("Received frame with zero source MAC address");
        	return HandlerStatus.COMPLETED;
		}
		if(USE_VALIDITY_CHECKER && !checker.check(frame, ValidityChecker.Level.NETWORK)) {
			protocol.logError("Checker failed");
        	return HandlerStatus.COMPLETED;
		}
		
		
		return HandlerStatus.CONTINUE;
	}

}
