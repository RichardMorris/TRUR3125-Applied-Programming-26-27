package org.singsurf.jns3.physical_layer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.singsurf.jns3.GlobalWallClock;
import org.singsurf.jns3.Jns3Logger;
import org.singsurf.jns3.Jns3Logger.LogLevel;
import org.singsurf.jns3.connections.DelayNConnection;
import org.singsurf.jns3.data_link_layer.EthernetFrame;
import org.singsurf.jns3.data_link_layer.EthernetProtocol;
import org.singsurf.jns3.data_link_layer.TerminalFrameLogger;
import org.singsurf.jns3.hardware.DeviceFactory;
import org.singsurf.jns3.hardware.PC;

class TestDelayNConnection {
    private PC pc1;
    private PC pc2;
	private DeviceFactory deviceFactory;

    @BeforeEach
    public void setup() {
        Jns3Logger.clearLog();
        deviceFactory = new DeviceFactory();
        pc1 = deviceFactory.createPC("PC1");
        pc2 = deviceFactory.createPC("PC2");
        pc1.getEthernetProtocol().addHandler(new TerminalFrameLogger(pc1));
        pc2.getEthernetProtocol().addHandler(new TerminalFrameLogger(pc2));
    }

	@Test
	void delay5() {
        var connection = new DelayNConnection(5,pc1.getEndPoint(), pc2.getEndPoint());
        assertNotNull(connection);
		deviceFactory.setLogLevel(EthernetProtocol.class, LogLevel.SENT);
	    var sender = pc1.getEthernetProtocol().getFrameSender();


	    for(int i=0; i<15; i++) {
	    	System.out.println("Tick "+ GlobalWallClock.getInstance().getTickCount());
	    	if(i < 10 ) {
		    	byte[] payload = ("Forward "+i).getBytes();
		    	short etherType = (short) payload.length;
		    	var frame1 = new EthernetFrame(pc2.getMACAddress(), pc1.getMACAddress(), etherType, payload);
		    	sender.send(frame1);
	    	}
	    	Jns3Logger.println();

	    	if(i<5) {
	    		assertEquals(1, Jns3Logger.getLogItems().size());
	    		assertEquals(Jns3Logger.LogLevel.SENT, Jns3Logger.getItem(0).level());
	    		assertTrue(Jns3Logger.getItem(0).message().endsWith("Forward "+i+"]"));
	    	} else if(i<10) {
	    		assertEquals(2, Jns3Logger.getLogItems().size());
	    		assertEquals("Forward "+(i-5), Jns3Logger.getItem(0).message());
	    		assertEquals(Jns3Logger.LogLevel.RECEIVED, Jns3Logger.getItem(0).level());
	    		assertEquals(Jns3Logger.LogLevel.SENT, Jns3Logger.getItem(1).level());
	    		assertTrue(Jns3Logger.getItem(1).message().endsWith("Forward "+i+"]"));
	    	}
	    	else {
	    		assertEquals(1, Jns3Logger.getLogItems().size());
	    		assertEquals("Forward "+(i-5), Jns3Logger.getItem(0).message());
	    		assertEquals(Jns3Logger.LogLevel.RECEIVED, Jns3Logger.getItem(0).level());
	    	}

	    	assertTrue(Jns3Logger.isErrorFree());
	    	Jns3Logger.clearLog();
	    	GlobalWallClock.getInstance().advanceTime();
	    }
	}

	@Test
	void delay1() {
		deviceFactory.setLogLevel(EthernetProtocol.class, LogLevel.SENT);
        var connection = new DelayNConnection(1,pc1.getEndPoint(), pc2.getEndPoint());
        assertNotNull(connection);
		
	    var sender = pc1.getEthernetProtocol().getFrameSender();
	  
	    for(int i=0; i<11; i++) {
	    	System.out.println("Tick "+ GlobalWallClock.getInstance().getTickCount());
	    	if(i < 10 ) {
		    	byte[] payload = ("Forward "+i).getBytes();
		    	short etherType = (short) payload.length;
		    	var frame1 = new EthernetFrame(pc2.getMACAddress(), pc1.getMACAddress(), etherType, payload);
		    	sender.send(frame1);
	    	}
	    	Jns3Logger.println();
	    	if(i==0) {
	    		assertEquals(1, Jns3Logger.getLogItems().size());
	    		assertTrue(Jns3Logger.getItem(0).message().endsWith("Forward 0]"));
	    		assertEquals(Jns3Logger.LogLevel.SENT, Jns3Logger.getItem(0).level());
	    	} else if(i<10) {
	    		assertEquals(2, Jns3Logger.getLogItems().size());
	    		assertEquals("Forward "+(i-1), Jns3Logger.getItem(0).message());
	    		assertEquals(Jns3Logger.LogLevel.RECEIVED, Jns3Logger.getItem(0).level());
	    		assertEquals(Jns3Logger.LogLevel.SENT, Jns3Logger.getItem(1).level());
	    		assertTrue(Jns3Logger.getItem(1).message().endsWith("Forward "+i+"]"));
	    	}
	    	else {
	    		assertEquals(1, Jns3Logger.getLogItems().size());
	    		assertEquals("Forward "+(i-1), Jns3Logger.getItem(0).message());
	    		assertEquals(Jns3Logger.LogLevel.RECEIVED, Jns3Logger.getItem(0).level());
	    	}
	    	assertTrue(Jns3Logger.isErrorFree());
	    	Jns3Logger.clearLog();
	    	GlobalWallClock.getInstance().advanceTime();
	    }

	}

}
