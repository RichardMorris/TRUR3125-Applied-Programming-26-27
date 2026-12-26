package org.singsurf.jns3.connections;

/**
 * A simple record to hold a frame of data and its reversed state.
 */
record BufferedFrame(byte[] frame, boolean reversed) {	}