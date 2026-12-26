package org.singsurf.jns3.connections;

import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import org.singsurf.jns3.Jns3Logger;
import org.singsurf.jns3.physical_layer.PhysicalEndPoint;

/**
 * Uses threads to only allow one frame per millisecond to be sent in either direction.
 * It uses two {@link ConcurrentLinkedQueue} to store the frames to be sent in each direction.
 * The {@link #send(byte[], boolean)} method adds the frame to the appropriate queue and returns immediately.
 * Two {@link Runnable} classes are used to poll the queues once per millisecond,
 * if a frame is available then {@link #receive(byte[], boolean)} is called to send the frame to the other end point.
 * An {@link ExecutorService} is used to run the two {@link Runnable} classes in separate threads.
 */
public class ThreadedConnection extends PhysicalConnection {
	ConcurrentLinkedQueue<byte[]> forwardQueue = new ConcurrentLinkedQueue<>();
	ConcurrentLinkedQueue<byte[]> reverseQueue = new ConcurrentLinkedQueue<>();

	class ForwardRunnable implements Runnable {
		
		@Override
		public void run() {
			try {
				while(true) { 
					var item = forwardQueue.poll();
					if(item!=null) {
						receive(item, false);
					}
					Thread.sleep(1);
				}
			} catch (InterruptedException e) {
				Jns3Logger.logError("ForwardRunnable interrupted", e.toString());
			}
		}
	}
	
	class ReverseRunnable implements Runnable {
		
		@Override
		public void run() {
			try {
				while(true) { 
					var item = reverseQueue.poll();
					if(item!=null) {
						receive(item, true);
					}
					Thread.sleep(1);
				}
			} catch (InterruptedException e) {
				Jns3Logger.logError("ReverseRunnable interrupted", e.toString());
			}

		}
	}
	
    public ThreadedConnection(PhysicalEndPoint dev1, PhysicalEndPoint dev2) {
        super(dev1, dev2);
		Executor executor = Executors.newFixedThreadPool(8);
		executor.execute(new ForwardRunnable());
		executor.execute(new ReverseRunnable());
    }

    @Override
    public void send(byte[] frame, boolean reversed) {
    	if(reversed) {
			reverseQueue.add(frame);
		} else {
			forwardQueue.add(frame);
		}
    }
}
