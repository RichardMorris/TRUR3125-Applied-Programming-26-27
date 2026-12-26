package org.singsurf.jns3.connections;

import org.singsurf.jns3.GlobalWallClock;
import org.singsurf.jns3.GlobalWallClock.TickListener;
import org.singsurf.jns3.physical_layer.PhysicalEndPoint;

/**
 * A TickedYRouter is a device that has three ports: one leg port and two branch ports (left and right).
 * It receives frames on the leg port and forwards them to the left or right branch ports in a round-robin fashion,
 * depending on the Global Wall Clocks tick count.
 * It also receives frames on the left and right branch ports and forwards them to the leg port.
 * For a 3-5 TickedYRouter, on the first three tick it forwards frames to the left port.
 * On the next 5 ticks frames are sent to the right port.
 */
public class TickedLossyConnection extends PhysicalConnection implements TickListener {
	public static final int LEG_PORT = 0;
	public static final int LEFT_PORT = 1;
	public static final int RIGHT_PORT = 2;
	
	final int numLeft;
	final int numRight;
	final int numCycle;
	int currentCycle = 0;
	
    public TickedLossyConnection(int numKeep, int numDropped,PhysicalEndPoint dev1, PhysicalEndPoint dev2) {
        super(dev1, dev2);
        this.numLeft = numKeep;
        this.numRight = numDropped;
		this.numCycle = numLeft + numRight;
		GlobalWallClock.getInstance().addTickListener(GlobalWallClock.INIT, this);
	}

	@Override
	public void onTick() {
		currentCycle++;
	}

	@Override
	public void send(byte[] frame, boolean reversed) {
	
		int index = currentCycle % numCycle;
		if (index < numLeft) {
			receive(frame, reversed);
		}
	}

}
