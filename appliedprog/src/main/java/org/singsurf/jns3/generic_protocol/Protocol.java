package org.singsurf.jns3.generic_protocol;

import org.singsurf.jns3.Jns3Logger;
import org.singsurf.jns3.Jns3Logger.LogLevel;
import org.singsurf.jns3.hardware.ProtocolDevice;

/**
 * Base class for all protocols in the system.
 * This interface is used to identify classes that implement a protocol.
 */
public abstract class Protocol {
	protected final String name;
	protected final ProtocolDevice device;
	protected LogLevel logLevel = LogLevel.WARN;
	
	public Protocol(String name, ProtocolDevice device) {
		this.name = name;
		this.device = device;
		device.addProtocol(this);
	}

	public String getName() {
		return name;
	}
	
	

	public ProtocolDevice getDevice() {
		return device;
	}

	public void logError(String message) {
		Jns3Logger.logError(getName(),message);
	}
	
	public void logWarn(String message) {
		if(logLevel.level() >= LogLevel.WARN.level())
			Jns3Logger.logWarn(getName(),message);
	}
	
	public void logRec(String message) {
		if(logLevel.level() >= LogLevel.SEND_REC.level()
				|| logLevel.level() == LogLevel.RECEIVED.level())
			Jns3Logger.logRec(getName(),message);
	}
	
	public void logSend(String message) {
		if(logLevel.level() >= LogLevel.SEND_REC.level()
				|| logLevel.level() == LogLevel.SENT.level())
			Jns3Logger.logSend(getName(),message);
	}
	
	public void logInfo(String message) {
		if(logLevel.level() >= LogLevel.INFO.level())
			Jns3Logger.logInfo(getName(),message);
	}
	
	public void setLogLevel(LogLevel level) {
		this.logLevel = level;
	}
}
