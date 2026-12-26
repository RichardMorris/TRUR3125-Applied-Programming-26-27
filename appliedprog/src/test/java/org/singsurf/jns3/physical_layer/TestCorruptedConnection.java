package org.singsurf.jns3.physical_layer;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.singsurf.jns3.Jns3Logger;
import org.singsurf.jns3.connections.CorruptedConnection;
import org.singsurf.jns3.data_link_layer.ByteToFrameConverter;
import org.singsurf.jns3.data_link_layer.EthernetFrame;
import org.singsurf.jns3.data_link_layer.FrameHandler;
import org.singsurf.jns3.data_link_layer.EthernetVisibilityHelper;
import org.singsurf.jns3.generic_protocol.ProtocolContainer;
import org.singsurf.jns3.hardware.DeviceFactory;
import org.singsurf.jns3.hardware.PC;

class TestCorruptedConnection {
    PC pc1;
    PC pc2;
    CorruptedConnection cc;
	private EthernetVisibilityHelper helper;
	private ByteToFrameConverter converter;
	private Receiver receiver;

    @BeforeEach
    public void setup() {
        Jns3Logger.clearLog();
        DeviceFactory deviceFactory = new DeviceFactory();
        pc1 = deviceFactory.createPC("PC1");
        pc2 = deviceFactory.createPC("PC2");
        cc = new CorruptedConnection(pc1.getEndPoint(), pc2.getEndPoint());
        helper = new EthernetVisibilityHelper();
        converter = helper.getEthernetFrameConverter(pc1);

        var handlers = pc2.getEthernetProtocol().getFrameReceiver().getHandlers();
        handlers.clear();
        receiver = new Receiver();
        handlers.add(receiver);
        
        assertEquals(Jns3Logger.getLogItems().size(), 0);
    }

    static class Receiver implements FrameHandler {
		EthernetFrame lastReceivedFrame;

		@Override
		public HandlerStatus handle(EthernetFrame frame) {
            lastReceivedFrame = frame;
			return HandlerStatus.COMPLETED;
		}
    }

    @Test
    public void test_bit_twiddling() {
        byte zeros = (byte) 0;
        byte ones = (byte) 0xFF;
        for(int bit=0;bit<8;++bit) {
            byte mask = (byte) (1 << bit);
            byte toggledZeros = (byte) (zeros ^ mask);
            byte toggledOnes = (byte) (ones ^ mask);
            System.out.printf("Bit %d: toggledZeros = 0x%02X, toggledOnes = 0x%02X%n", bit, toggledZeros, toggledOnes); 
            assertNotEquals(zeros, toggledZeros);
            assertNotEquals(ones, toggledOnes);
        }
    }
    
    @Test
    public void test_modify_byte() {
        for(int i=0;i<256;++i) {
            byte b = (byte) i;
            byte mod = cc.modifyByte(b);
            assertNotEquals(b, mod);
        }
    }

    @Test
    public void test_modify_frame() {
		byte[] payload = "Hello PC2 from PC1".getBytes();
		short etherType = (short) payload.length;
		var frame = new EthernetFrame(pc2.getMACAddress(), pc1.getMACAddress(), etherType, payload);
        int payload_len = frame.getContents().length;
        byte[] bytes = frame.getBytes();

        for(int i=0;i<6;++i) {
            var frame0 = converter.fromBytes(cc.corrupt(bytes, i));
            assertNotEquals(frame, frame0);
            assertNotEquals(frame.getDestination(), frame0.getDestination());
        }
        for(int i=6;i<12;++i) {
            var frame0 = converter.fromBytes(cc.corrupt(bytes, i));
            assertNotEquals(frame, frame0);
            assertNotEquals(frame.getSource(), frame0.getSource());
        }
        for(int i=12;i<14;++i) {
            var frame0 = converter.fromBytes(cc.corrupt(bytes, i));
            assertNotEquals(frame, frame0);
            assertNotEquals(frame.getEtherType(), frame0.getEtherType());
        }
        for(int i=14; i<14+payload_len; ++i) {
            var frame0 = converter.fromBytes(cc.corrupt(bytes, i));
            assertNotEquals(frame, frame0);
            assertNotEquals(frame.getContents()[i-14], frame0.getContents()[i-14]);
            assertNotEquals(frame.getPayloadAsString(), frame0.getPayloadAsString());
        }
        for(int i=14+payload_len; i<14+payload_len+4; ++i) {
            var frame0 = converter.fromBytes(cc.corrupt(bytes, i));
            assertNotEquals(frame, frame0);
            assertNotEquals(frame.getFrameCheck(), frame0.getFrameCheck());
        }
    }

    @Test
    public void test_corrupt_CRC() {
		byte[] payload = "Hello PC2 from PC1".getBytes();
		short etherType = (short) payload.length;
		ProtocolContainer frame = new EthernetFrame(pc2.getMACAddress(), pc1.getMACAddress(), etherType, payload);
        byte[] bytes = frame.getBytes();

        for(int i=0; i<14+frame.getContents().length+4; ++i) {
            var frame0 = converter.fromBytes(cc.corrupt(bytes, i));
            assertNotEquals(frame0.getFrameCheck(), frame0.calcFrameCheck());
        }
    }

    @Test
    public void every_10th_frame_is_corrupted() {
        for(int i=1; i<=100;++i) {
			byte[] payload = ("Hello PC2 from PC1 no " + i).getBytes();
			short etherType = (short) payload.length;
			var frame = new EthernetFrame(pc2.getMACAddress(), pc1.getMACAddress(), etherType, payload);
            pc1.getEthernetProtocol().getFrameSender().send(frame);
            var frame0 = receiver.lastReceivedFrame;
            if(i % 10 == 0) {
                assertNotEquals(frame, frame0);
                assertNotEquals(frame0.getFrameCheck(), frame0.calcFrameCheck());
            } else {
                assertEquals(frame, frame0);
                assertEquals(frame0.getFrameCheck(), frame0.calcFrameCheck());
            }
        }
    }
}
