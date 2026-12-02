package org.singsurf.jns3.physical_layer;

import java.util.ArrayList;
import java.util.List;

import org.singsurf.jns3.Jns3Logger;
import org.singsurf.jns3.data_link_layer.ByteToFrameConverter;
import org.singsurf.jns3.generic_protocol.visitors.ToStringVisitor;
import org.singsurf.jns3.hardware.GlobalWallClock;

/**
 * A connection that buffers all it content
 * until the next tick.
 */
public class NBufferedConnection extends PhysicalConnection implements GlobalWallClock.TickListener {
	List<ArrayList<BufferedFrame>> buffers = new ArrayList<>();
	int currentPos = 0;
	int numBuffers;
	ArrayList<BufferedFrame> currentBuffer;
	ArrayList<BufferedFrame> nextBuffer;
	ToStringVisitor visitor = new ToStringVisitor();
	ByteToFrameConverter converter = new ByteToFrameConverter();
	
	record BufferedFrame(byte[] frame, boolean reversed) {	}
		
	public NBufferedConnection(int n, PhysicalEndPoint dev1, PhysicalEndPoint dev2) {
		super(dev1, dev2);
		numBuffers = n;
		for(int i=0; i<n; i++) {
			buffers.add(new ArrayList<>());
		}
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
	protected void send(byte[] frame, boolean reversed) {
		var str = visitor.toString(converter.fromBytes(frame));
		var lines = str.split("\n");
		Jns3Logger.logInfo("NBuf","buffering "+
				(reversed ? "reversed" : "forward" )
				+" frame:");
		Jns3Logger.logInfo("NBuf",lines[1]);
		Jns3Logger.logInfo("NBuf",lines[2]);
		currentBuffer.add(new BufferedFrame(frame, reversed));
	}

	@Override
	public void onTick() {
		while (!nextBuffer.isEmpty()) {
			BufferedFrame bufferedFrame = nextBuffer.remove(0);
			var str = visitor.toString(converter.fromBytes(bufferedFrame.frame()));
			var lines = str.split("\n");
			Jns3Logger.logInfo("NBuf","releasing "+
					(bufferedFrame.reversed() ? "reversed" : "forward" )
					+" frame:");
			Jns3Logger.logInfo("NBuf",lines[1]);
			Jns3Logger.logInfo("NBuf",lines[2]);
			
			
			receive(bufferedFrame.frame(), bufferedFrame.reversed());
		}
	}

}
