package org.singsurf.jns3;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.util.ArrayList;
import java.util.List;

import org.singsurf.jns3.network_layer.OnesComplementNumber;

/**
 * A simple logger class.
 */
public class Jns3Logger {
	
	/**
	 * Log levels for the logger.
	 */
	public enum LogLevel {
        RECEIVED, // Frame was received successfully
        IGNORED, // Frame was ignored 
        ERROR, 
        WARN, 
        SENT,
        INFO
    }
	
	/**
	 * Represents a log item with device name, log level, and message.
	 */
    public static record LogItem(String deviceName, LogLevel level, String message) {
        @Override
        public String toString() {
        	var levelStr = "[" + level + "]";
        	if(levelStr.length() < 9) {
        		levelStr = levelStr + "    ";
        	}
            return levelStr + "\t" + deviceName + "\t" + message;
        }
    }

    static List<LogItem> logItems = new ArrayList<>();

    static public void log(String deviceName, LogLevel level, String message) {
        logItems.add(new LogItem(deviceName, level, message));
    }

    static public void logRec(String deviceName, String message) {
        logItems.add(new LogItem(deviceName, LogLevel.RECEIVED, message));
    }
    static public void logSend(String deviceName, String message) {
        logItems.add(new LogItem(deviceName, LogLevel.SENT, message));
    }
    static public void logIgn(String deviceName, String message) {
        logItems.add(new LogItem(deviceName, LogLevel.IGNORED, message));
    }
    static public void logError(String deviceName, String message) {
        logItems.add(new LogItem(deviceName, LogLevel.ERROR, message));
    }
	public static void logInfo(String name, String message) {
        logItems.add(new LogItem(name, LogLevel.INFO, message));
	}

	public static void logWarn(String name, String message) {
        logItems.add(new LogItem(name, LogLevel.WARN, message));
	}

    static public List<LogItem> getLogItems() {
        return logItems;
    }   

    static public List<LogItem> getErrorLogItems() {
        return logItems.stream().filter(item -> item.level == LogLevel.ERROR).toList();
    }   

    static public LogItem getItem(int index) {
		if(index < 0 || index >= logItems.size()) {
			throw new IndexOutOfBoundsException("Index: " + index + ", Size: " + logItems.size());
		}	
		return logItems.get(index);
	}
    static public void clearLog() {
        logItems.clear();
    }

	public static boolean isErrorFree() {
		for(LogItem item : logItems) {
			if(item.level == LogLevel.ERROR) {
				return false;
			}
		}
		return true;
	}

	public static String asString() {
		if(logItems.isEmpty()) {
			return "[EMPTY]";
		}
		StringBuilder sb = new StringBuilder();
		for(LogItem item : logItems) {
			sb.append(item.toString()).append("\n");
		}	
		return sb.toString();
	}
	
	public static void println() {
		System.out.println(asString());
	}

	public static int size() {
		return logItems.size();
	}

	static PrintStream originalOut = System.out;
	static ByteArrayOutputStream baos;
	
    public static void startCapture() {
        baos = new ByteArrayOutputStream();
        PrintStream ps = new PrintStream(baos);
        originalOut = System.out;
        System.setOut(ps);
    }
    
    public static String endCapture() throws IOException {
		System.setOut(originalOut);
    	baos.close();
		System.setOut(originalOut);
        return baos.toString();
	}
    
    public static String generateOnesComplementTable() {
		StringBuilder sb = new StringBuilder();
		var itt = OnesComplementNumber.iterator(-255,255,1);
		while(itt.hasNext()) {
			var num = itt.next();
			sb.append(num.toString());
			sb.append('\n');
		}
		return sb.toString();
	}

    public static String generateOnesAndComplementTable() {
		StringBuilder sb = new StringBuilder();
		

		var itt = OnesComplementNumber.iterator(-255,255,1);
		while(itt.hasNext()) {
			var num = itt.next();
			sb.append(num.toString());
			sb.append(" ").append(String.format("0x%04X", num.twosComplementValue()));
			sb.append('\n');
		}
		return sb.toString();
	}

    public static String byteToHexString(byte b) {
		return String.format("0x%02X", b);
	}
    
    public static String bytesToASCIIorHex(byte b) {
		if(b >= 32 && b <= 126) {
			return String.format("%c  ", (char)b);
		} else {
			return String.format("%02X ", b);
		}
	}
    
	public static String odc(byte[] actualBytes) {
		StringBuilder sb = new StringBuilder();
		for(int i = 0; i < actualBytes.length; i++) {
			if(i % 16 == 0) {
				sb.append(String.format("%04X: ", i));
			}
			sb.append(bytesToASCIIorHex(actualBytes[i]));
			if(i % 16 == 15 || i == actualBytes.length - 1) {
				sb.append('\n');
			}
		}
		return sb.toString();
	}

	public static String odx(byte[] actualBytes) {
		StringBuilder sb = new StringBuilder();
		for(int i = 0; i < actualBytes.length; i++) {
			if(i % 16 == 0) {
				sb.append(String.format("%04X: ", i));
			}
			sb.append(String.format("%02X ", actualBytes[i]));
			if(i % 16 == 15 || i == actualBytes.length - 1) {
				sb.append('\n');
			}
		}
		return sb.toString();
	}

	public static String odi(byte[] actualBytes) {
		StringBuilder sb = new StringBuilder();
		for(int i = 0; i < actualBytes.length; i++) {
			if(i % 16 == 0) {
				sb.append(String.format("%04X: ", i));
			}
			sb.append(String.format("%3d ", Byte.toUnsignedInt(actualBytes[i])));
			if(i % 16 == 15 || i == actualBytes.length - 1) {
				sb.append('\n');
			}
		}
		return sb.toString();
	}

	public static String odw(byte[] actualBytes) {
		StringBuilder sb = new StringBuilder();
		for(int i = 0; i < actualBytes.length; i+=2) {
			if(i % 16 == 0) {
				sb.append(String.format("%04X: ", i));
			}
			byte high = actualBytes[i];
			byte low = (i + 1 < actualBytes.length) ? actualBytes[i + 1] : 0;
			short word = (short) ((high << 8) | (low & 0xFF));
			
			sb.append(String.format("%5d ", Short.toUnsignedInt(word)));
			if(i % 16 == 14 || i+2 >= actualBytes.length) {
				sb.append('\n');
			}
		}
		return sb.toString();
	}

	public static String odl(byte[] actualBytes) {
		StringBuilder sb = new StringBuilder();
		for(int i = 0; i < actualBytes.length; i+=4) {
			if(i % 16 == 0) {
				sb.append(String.format("%04X: ", i));
			}
			byte high1 = actualBytes[i];
			byte high2 = (i + 1 < actualBytes.length) ? actualBytes[i + 1] : 0;
			byte low1 = (i + 2 < actualBytes.length) ? actualBytes[i + 2] : 0;
			byte low2 = (i + 3 < actualBytes.length) ? actualBytes[i + 3] : 0;
			
			int word = ((high1 & 0xFF) << 24) | ((high2 & 0xFF) << 16) | ((low1 & 0xFF) << 8) | (low2 & 0xFF);
			sb.append(String.format("%10d ", Integer.toUnsignedLong(word)));
			if(i % 16 == 12 || i+4 >= actualBytes.length) {
				sb.append('\n');
			}
		}
		return sb.toString();
	}

}
