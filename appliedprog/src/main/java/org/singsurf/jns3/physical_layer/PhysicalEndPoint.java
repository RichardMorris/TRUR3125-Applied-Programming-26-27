package org.singsurf.jns3.physical_layer;

import org.singsurf.jns3.connections.PhysicalConnection;

/**
 * Represents a socket that a physical connection can be
 * plugged into.
 */
public abstract class PhysicalEndPoint implements ByteSender, ByteReceiver {
    PhysicalConnection connection;
    boolean reversed;
    String name;

    public PhysicalEndPoint(String name) {
        this.name = name;
    }

    /**
     * Package private method to set the connection and its reversed state,
     * called from the {@link PhysicalConnection#setEnpoint1(PhysicalEndPoint)} method.
     * @param connection
     * @param reversed
     */

    public void setConnection(PhysicalConnection connection, boolean reversed) {
        this.connection = connection;
        this.reversed = reversed;
    }

    public PhysicalConnection getConnection() {
        return connection;
    }

    public boolean getReversed() {
        return reversed;
    }


    public boolean isConnected() {
        return connection != null;
    }

    public String getName() {
        return name;
    }


}   