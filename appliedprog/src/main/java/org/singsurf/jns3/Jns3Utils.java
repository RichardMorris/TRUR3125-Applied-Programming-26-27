package org.singsurf.jns3;

/**
 * Utility class for various operations related to JNS3.
 */
public class Jns3Utils {

	/**
	 * Generates a table of ones complement numbers from -255 to 255.
	 * Each contains the hexadecimal representation followed by its decimal value.
	 * @return A string representation of the ones complement table.
	 */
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

	/**
	 * Converts a byte array to a formatted string representation in hexadecimal or a character.
	 * Each line contains 16 bytes, with the offset displayed at the start of each line.
	 * Each byte is represented as a two-digit hexadecimal number or its ASCII character if printable.
	 * @param actualBytes The byte array to convert.
	 * @return A formatted string representation of the byte array.
	 */
	public static String odc(byte[] actualBytes) {
		StringBuilder sb = new StringBuilder();
		for(int i = 0; i < actualBytes.length; i++) {
			if(i % 16 == 0) {
				sb.append(String.format("%04X: ", i));
			}
			sb.append(Jns3Utils.byteToASCIIorHex(actualBytes[i]));
			if(i % 16 == 15 || i == actualBytes.length - 1) {
				sb.append('\n');
			}
		}
		return sb.toString();
	}

	/**
	 * Converts a byte array to a formatted string representation in hexadecimal.
	 * Each line contains 16 bytes, with the offset displayed at the start of each line.
	 * @param actualBytes The byte array to convert.
	 * @return A formatted string representation of the byte array.
	 */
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

	/**
	 * Converts a byte array to a formatted string representation in hexadecimal and ASCII.
	 * Each line contains 16 bytes, with the offset displayed at the start of each line,
	 * then the two-digit hexadecimal numbers 
	 * followed by up to 16 ASCII character with non printable characters printed as a dot.
	 * @param actualBytes The byte array to convert.
	 * @return A formatted string representation of the byte array.
	 */
	public static String odxc(byte[] actualBytes) {
		StringBuilder sb = new StringBuilder();
		for(int i = 0; i < actualBytes.length; i++) {
			if(i % 16 == 0) {
				sb.append(String.format("%04X: ", i));
			}
			sb.append(String.format("%02X ", actualBytes[i]));
			
			if(i % 16 == 15 || i == actualBytes.length - 1) {
				for(int j = (i%16)+1; j < 16; j++) {
					sb.append("   ");
				}
				sb.append(" ");
				var start = i - (i % 16);
				var end = Math.min(start + 16, actualBytes.length);
				for(int j = start; j < end; j++) {
					byte b = actualBytes[j];
					if(b >= 32 && b <= 126) {
						sb.append((char)b);
					} else {
						sb.append('.');
					}
				}
				
				sb.append('\n');
			}
		}
		return sb.toString();
	}

	/**
	 * Converts a byte array to a formatted string representation in decimal.
	 * Each line contains 16 bytes, with the offset displayed at the start of each line,
	 * then the decimal representation of each byte.
	 * @param actualBytes The byte array to convert.
	 * @return A formatted string representation of the byte array.
	 */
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

	/**
	 * Converts a byte array to a formatted string representation in decimal words (2 bytes).
	 * Each line contains 8 words, with the offset displayed at the start of each line,
	 * then the decimal representation of each word.
	 * @param actualBytes The byte array to convert.
	 * @return A formatted string representation of the byte array.
	 */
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

	/**
	 * Converts a byte array to a formatted string representation in decimal long words (4 bytes).
	 * Each line contains 4 long words, with the offset displayed at the start of each line,
	 * then the decimal representation of each long word.
	 * @param actualBytes The byte array to convert.
	 * @return A formatted string representation of the byte array.
	 */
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

	/**
	 * Converts a byte to its ASCII representation if printable, otherwise returns its hexadecimal representation.
	 * @param b The byte to convert.
	 * @return A three character string with either the ASCII character or hexadecimal value of the byte and trailing spaces.
	 */
	public static String byteToASCIIorHex(byte b) {
		if(b >= 32 && b <= 126) {
			return String.format("%c  ", (char)b);
		} else {
			return String.format("%02X ", b);
		}
	}

	/**
	 * Converts a byte to its ASCII representation if printable, otherwise returns a dot.
	 * @param b The byte to convert.
	 * @return A string with either the ASCII character or a dot for non-printable characters.
	 */
	public static String byteToASCIIorDot(byte b) {
		if(b >= 32 && b <= 126) {
			return String.format("%c", (char)b);
		} else {
			return ".";
		}
	}

	public static String bytesToHex(byte bytes[]) {
		StringBuilder sb = new StringBuilder();
		boolean first = true;
		for(byte b: bytes) {
			if(!first) {
				sb.append(" ");
			}
			sb.append(String.format("%02X", b));
			first = false;
		}
		return sb.toString();
	}
}
