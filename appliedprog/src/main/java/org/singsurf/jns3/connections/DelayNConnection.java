package org.singsurf.jns3.connections;

import java.util.ArrayList;
import java.util.List;

import org.singsurf.jns3.GlobalWallClock;
import org.singsurf.jns3.physical_layer.PhysicalEndPoint;

/**
 * A connection that delays all packets by N ticks. It uses a circular buffer of size N+1 to store the packets.
 */
public class DelayNConnection extends PhysicalConnection implements GlobalWallClock.TickListener {
	List<ArrayList<BufferedFrame>> buffers = new ArrayList<>();
	int currentPos = 0;
	int numBuffers;
	ArrayList<BufferedFrame> currentBuffer;
	ArrayList<BufferedFrame> nextBuffer;
			
	public DelayNConnection(int n, PhysicalEndPoint dev1, PhysicalEndPoint dev2) {
		super(dev1, dev2);
		numBuffers = n+1;
		for(int i=0; i<numBuffers; i++) {
			buffers.add(new ArrayList<>());
		}
		currentBuffer = buffers.get(currentPos);
		nextBuffer = buffers.get((currentPos + 1) % numBuffers);
		GlobalWallClock.getInstance().addTickListener(this);
		GlobalWallClock.getInstance().addTickListener(GlobalWallClock.INIT,
			() -> {
				currentPos = (currentPos + 1) % numBuffers;
				currentBuffer = buffers.get(currentPos);
				int prevPos = (currentPos + +1) % numBuffers;
				nextBuffer = buffers.get(prevPos);
			});
	}

	@Override
	public void send(byte[] frame, boolean reversed) {
		currentBuffer.add(new BufferedFrame(frame, reversed));
	}

	@Override
	public void onTick() {
		while (!nextBuffer.isEmpty()) {
			BufferedFrame bufferedFrame = nextBuffer.remove(0);
			receive(bufferedFrame.frame(), bufferedFrame.reversed());
		}
	}

}
