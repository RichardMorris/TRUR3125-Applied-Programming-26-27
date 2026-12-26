package org.singsurf.jns3.connections;

import java.util.ArrayList;
import java.util.List;

import org.singsurf.jns3.GlobalWallClock;
import org.singsurf.jns3.Jns3Logger;
import org.singsurf.jns3.data_link_layer.ByteToFrameConverter;
import org.singsurf.jns3.generic_protocol.visitors.ToStringVisitor;
import org.singsurf.jns3.physical_layer.PhysicalEndPoint;

/**
 * A connection that delays all packets by N ticks. It uses a circular buffer of size N+1 to store the packets.
 */
public class DelayNConnection extends PhysicalConnection implements GlobalWallClock.TickListener {
	static final boolean LOG_MESSAGES = false;
	List<ArrayList<BufferedFrame>> buffers = new ArrayList<>();
	int currentPos = 0;
	int numBuffers;
	ArrayList<BufferedFrame> currentBuffer;
	ArrayList<BufferedFrame> nextBuffer;
	ToStringVisitor visitor = new ToStringVisitor();
	ByteToFrameConverter converter = new ByteToFrameConverter();
	
	record BufferedFrame(byte[] frame, boolean reversed) {	}
		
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
		if(LOG_MESSAGES) {
			var str = visitor.toString(converter.fromBytes(frame));
			var lines = str.split("\n");
			Jns3Logger.logInfo("NBuf","buffering "+
					(reversed ? "reversed" : "forward" )
					+" frame:");
			Jns3Logger.logInfo("NBuf",lines[1]);
			if(lines.length>2)
				Jns3Logger.logInfo("NBuf",lines[2]);
		}
		currentBuffer.add(new BufferedFrame(frame, reversed));
	}

	@Override
	public void onTick() {
		while (!nextBuffer.isEmpty()) {
			BufferedFrame bufferedFrame = nextBuffer.remove(0);
			if(LOG_MESSAGES) {
				var str = visitor.toString(converter.fromBytes(bufferedFrame.frame()));
				var lines = str.split("\n");
				Jns3Logger.logInfo("NBuf","releasing "+
						(bufferedFrame.reversed() ? "reversed" : "forward" )
						+" frame:");
				Jns3Logger.logInfo("NBuf",lines[1]);
				if(lines.length>2)
					Jns3Logger.logInfo("NBuf",lines[2]);
			}
			receive(bufferedFrame.frame(), bufferedFrame.reversed());
		}
	}

}
