package org.singsurf.jns3.data_link_layer;

import org.singsurf.jns3.generic_protocol.Protocol;
import org.singsurf.jns3.generic_protocol.ProtocolDelegator;

class FrameDelegator extends ProtocolDelegator<EthernetFrame> implements FrameReceiver {
	public FrameDelegator(Protocol prot) {
		super(prot);
	}
}