package org.singsurf.jns3.connections;

import org.singsurf.jns3.GlobalWallClock;
import org.singsurf.jns3.GlobalWallClock.TickListener;
import org.singsurf.jns3.physical_layer.PhysicalEndPoint;

/**
 * A lossy connection that either keeps or drops frames based on the current tick count.
 */
public class TickedLossyConnection extends PhysicalConnection implements TickListener {	
	final int numKeep;
	final int numDrop;
	final int numCycle;
	int currentCycle = 0;
	
    public TickedLossyConnection(int numKeep, int numDropped, 
    		PhysicalEndPoint dev1, PhysicalEndPoint dev2) {
        super(dev1, dev2);
        this.numKeep = numKeep;
        this.numDrop = numDropped;
		this.numCycle = numKeep + numDrop;
		GlobalWallClock.getInstance().addTickListener(GlobalWallClock.INIT, this);
	}

	@Override
	public void onTick() {
		currentCycle++;
	}

	@Override
	public void send(byte[] frame, boolean reversed) {
	
		int index = currentCycle % numCycle;
		if (index < numKeep) {
			receive(frame, reversed);
		}
	}

}
