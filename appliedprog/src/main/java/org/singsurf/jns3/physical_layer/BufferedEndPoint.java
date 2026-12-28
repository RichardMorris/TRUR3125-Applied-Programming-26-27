package org.singsurf.jns3.physical_layer;

import java.util.LinkedList;
import java.util.Queue;

import org.singsurf.jns3.GlobalWallClock;
import org.singsurf.jns3.GlobalWallClock.TickListener;
import org.singsurf.jns3.Jns3Logger;
import org.singsurf.jns3.connections.BlockingConnection;

/**
 * An endpoint that can be used with blocking connections.
 * It the connection is blocked it stores the frames in a buffer and tries to
 * sends them on the next tick.
 */
public abstract class BufferedEndPoint extends PhysicalEndPoint implements TickListener {
	Queue<byte[]> buffer = new LinkedList<>();
	String name;
	
	public BufferedEndPoint(String name) {
		this.name = name;
		GlobalWallClock.getInstance().addTickListener(GlobalWallClock.RELEASE, this);
	}

    public void send(byte[] frame) {
        if (isConnected()) {
        	if (getConnection() instanceof BlockingConnection bc) {
        		if(bc.blocked(getReversed())) {
        			buffer.add(frame);
					return;
				}
        	}
        	
            getConnection().send(frame, getReversed());
        } else {
            Jns3Logger.logError(name, "No connection set");
        }
    }   

    @Override
    public void onTick() {
    	if(!isConnected()) {
			return;
		}
    	
    	while(!buffer.isEmpty()) {
			if (getConnection() instanceof BlockingConnection bc) {
				if(bc.blocked(getReversed())) {
					return;
				}
			}
			byte[] frame = buffer.remove();
			getConnection().send(frame, getReversed());
		}
	}
    
    @Override
    public String getName() {
		return name;
	}
    
}
