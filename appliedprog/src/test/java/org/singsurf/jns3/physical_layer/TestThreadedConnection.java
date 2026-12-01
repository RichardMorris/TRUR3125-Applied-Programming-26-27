package org.singsurf.jns3.physical_layer;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.singsurf.jns3.Jns3Logger;
import org.singsurf.jns3.data_link_layer.FrameFactory;
import org.singsurf.jns3.hardware.DeviceFactory;
import org.singsurf.jns3.hardware.PC;
import org.singsurf.jns3.network_layer.DefaultPacketReceiver;
import org.singsurf.jns3.network_layer.IPFragmentHandler;
import org.singsurf.jns3.network_layer.IPPacket;
import org.singsurf.jns3.network_layer.OnesComplementNumber;

@Tag("slow")
public class TestThreadedConnection {
    PC pc1;
    PC pc2;
    ConcurrentLinkedQueue<String> actions = new  ConcurrentLinkedQueue<>();

	DeviceFactory deviceFactory = new DeviceFactory();
	FrameFactory frameFactory = new FrameFactory();

    class SimpleRunnable implements Runnable {

		@Override
		public void run() {
			try {
				while(true) { 
					var item = actions.poll();
					if(item==null) {
						Thread.sleep(100);
						continue;
					}
					System.out.println("Received "+item);
					//Thread.sleep(13);
				}
			} catch (InterruptedException e) {
				Jns3Logger.logError("SimpleRunnable interrupted", e.toString());
			}
		}
    }
    
    
    
    @BeforeEach
    public void setup() {
        Jns3Logger.clearLog();
        DeviceFactory deviceFactory = new DeviceFactory();
        pc1 = deviceFactory.createPC("PC1");
        pc2 = deviceFactory.createPC("PC2");

        assertEquals(Jns3Logger.getLogItems().size(), 0);
    }



    @Test
    public void test_simple_executor_and_runnable() {
		ExecutorService executor = Executors.newFixedThreadPool(8);
		executor.execute(new SimpleRunnable());
		
		for(int i=0; i<100; ++i) {
			String message = "Message "+i;
			System.out.println("Sending "+message);
			actions.add(message);
            try {
				Thread.sleep(10);
			} catch (InterruptedException e) {
			}
		}
		try {
			Thread.sleep(100);
		} catch (InterruptedException e) {
			Jns3Logger.logError("test_simple", e.toString());
		}
		executor.shutdown();
		System.out.println(Jns3Logger.asString());
    }

	@Test
	public void a_large_number_of_packets() throws InterruptedException {
		// Arrange
		
		PC pc = deviceFactory.createPC("Receiver PC");
		var receiver = new DefaultPacketReceiver(pc.getName());
		var combiner = new IPFragmentHandler(pc,receiver);
		pc.clearFrameHandlers(); // Need set our own frame handlers to protect against later changes.
		pc.addFrameHandler(pc.getArpController());
		pc.addFrameHandler(combiner);

		
		PC pc2 = deviceFactory.createPC("Sender PC");
				
		var leg1 = new ThreadedConnection(
				pc2.getEndPoint(),
				pc.getEndPoint());
		
		assertNotNull(leg1);

		System.out.println("Sending GARP request");
		pc.sendGARPRequest();

		System.out.println("Sleeping");
		Thread.sleep(100);
		System.out.println(Jns3Logger.asString());
		Jns3Logger.clearLog();
		
		
		
		var itt = OnesComplementNumber.completeIterator(-255,255,1);
		int count = 0;
		long startTime = System.currentTimeMillis();
		int sentTotal = 0;
		int receivedTotal = 0;
		
		while(itt.hasNext()) {
			var num = itt.next();

			var str = num.toString() + "\n";
			// Act
			var packet = pc2.createIPPacket(
					IPPacket.TCP,
					pc.getIPAddress(), 
					str.getBytes());
			pc2.sendPacket(packet);

			if(++count % 100 == 0 || !itt.hasNext()) {
				try {
					Thread.sleep(100);
					long elapsed = System.currentTimeMillis() - startTime;
					System.out.println("Time elapsed: "+elapsed+" ms");
					
					System.out.println("Sent\t"+(count-sentTotal)+" packets,\ttotal "+count);
					System.out.println("Recv\t"+(receiver.size()-receivedTotal)+" packets\ttotal "+receiver.size());
					sentTotal = count;
					receivedTotal = receiver.size();
				} catch (InterruptedException e) {
					System.out.println(e);
				}
			}
		}

		System.out.println("All Packets Sent\ttotal "+count);
		
		while(receiver.size() < count) {
			Thread.sleep(100);
			long elapsed = System.currentTimeMillis() - startTime;
			System.out.println("Time elapsed: "+elapsed +" ms");
			
			System.out.println("Recv\t"+(receiver.size()-receivedTotal)+" packets\ttotal "+receiver.size());
			receivedTotal = receiver.size();
		}
		assertEquals(count, receiver.size());
        assertTrue(Jns3Logger.isErrorFree());

	}

    
}
