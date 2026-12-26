package org.singsurf.jns3.data_link_layer;

import org.singsurf.jns3.hardware.PC;

public class EthernetVisibilityHelper {

	public EthernetVisibilityHelper() {
		// TODO Auto-generated constructor stub
	}

	public ByteToFrameConverter getEthernetFrameConverter(PC pc1) {
		return pc1.getEthernetProtocol().converter;
	}

}
