package org.singsurf.jns3.physical_layer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.singsurf.jns3.Jns3Logger;
import org.singsurf.jns3.connections.LossyConnection;
import org.singsurf.jns3.data_link_layer.EthernetFrame;
import org.singsurf.jns3.hardware.DeviceFactory;
import org.singsurf.jns3.hardware.PC;

class TestLossyConnection {
    private PC pc1;
    private PC pc2;

    @BeforeEach
    public void setup() {
        Jns3Logger.clearLog();
        DeviceFactory deviceFactory = new DeviceFactory();
        pc1 = deviceFactory.createPC("PC1");
        pc2 = deviceFactory.createPC("PC2");
        var connection = new LossyConnection(pc1.getEndPoint(), pc2.getEndPoint());
        assertNotNull(connection);
        Jns3Logger.println();
        assertEquals(Jns3Logger.getLogItems().size(), 0);
    }

    @Test
    public void drop_every_10th_frame() {
            Jns3Logger.clearLog();
            for(int i = 1; i <= 24; i++) {
				byte[] payload = ("Hello #"+i).getBytes();
				short etherType = (short) payload.length;
				var frame = new EthernetFrame(pc2.getMACAddress(), 
						pc1.getMACAddress(), etherType, payload);
                pc1.getEthernetProtocol().getFrameSender().send(frame);
            }
            var logs = Jns3Logger.getLogItems();
            assertEquals(24 - 2,logs.size()); // Every 10th frame is dropped, so 2 frames should be missing    
    }
}
