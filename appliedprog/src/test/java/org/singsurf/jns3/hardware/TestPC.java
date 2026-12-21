package org.singsurf.jns3.hardware;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.singsurf.jns3.Jns3Logger;
import org.singsurf.jns3.Jns3Logger.LogItem;
import org.singsurf.jns3.data_link_layer.DefaultFrameHandler;
import org.singsurf.jns3.data_link_layer.EthernetFrame;
import org.singsurf.jns3.data_link_layer.MACAddress;
import org.singsurf.jns3.network_layer.IPProtocol;

class TestPC {
    DeviceFactory deviceFactory = new DeviceFactory();
    @Test 
    public void createPC() {
        PC pc = deviceFactory.createPC("TestPC");
        pc.getEthernetProtocol().addHandler(new DefaultFrameHandler(pc));
        assertNotNull(pc);
        assertArrayEquals(
        	IPProtocol.ANY_ADDRESS.getBytes(), 
        	pc.getSubnetMask().getBytes());
    }

    @Test 
    public void receiveFrame() {
        PC pc = deviceFactory.createPC("TestPC");
        pc.getEthernetProtocol().addHandler(new DefaultFrameHandler(pc));
        MACAddress destination = pc.getMACAddress();
        MACAddress source = deviceFactory.createMACAddress();
		byte[] payload = "Hello, PC!".getBytes();
		short etherType = (short) payload.length;

        var frame = new EthernetFrame(destination, source, etherType, payload);

        Jns3Logger.clearLog();
        pc.getEthernetProtocol().getFrameReceiver().receive(frame);
        List<LogItem> logs = Jns3Logger.getLogItems();
        assertEquals(1, logs.size());
        
        assertEquals(new Jns3Logger.LogItem("TestPC", 
        		Jns3Logger.LogLevel.RECEIVED,
        		"Hello, PC!"), 
        	logs.get(0));
    }

    @Test 
    public void receiveFrameWithWrongDestination() {
        PC pc = deviceFactory.createPC("TestPC");
        pc.getEthernetProtocol().addHandler(new DefaultFrameHandler(pc));
        MACAddress destination = deviceFactory.createMACAddress();
        MACAddress source = pc.getMACAddress();
		byte[] payload = "Hello, PC!".getBytes();
		short etherType = (short) payload.length;

        var frame = new EthernetFrame(destination, source, etherType, payload);

        Jns3Logger.clearLog();
        pc.getEthernetProtocol().getFrameReceiver().receive(frame);
        List<LogItem> logs = Jns3Logger.getLogItems();
        System.out.println(logs);
        assertEquals(1, logs.size());
        
        assertEquals( 
        		"Dropped: Hello, PC!", 
        	logs.get(0).message());
    }

}
