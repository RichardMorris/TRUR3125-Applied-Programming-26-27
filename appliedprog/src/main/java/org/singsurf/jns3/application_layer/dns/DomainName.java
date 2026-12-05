package org.singsurf.jns3.application_layer.dns;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

import org.singsurf.jns3.Jns3Logger;
import org.singsurf.jns3.hardware.ProtocolDevice;

public class DomainName {
	String name;
	ProtocolDevice device;
	List<DNSLabel> labels = new ArrayList<>();
	static Pattern pattern = Pattern.compile(
			"[a-zA-Z]([a-zA-Z0-9-]{0,61}[a-zA-Z0-9])?"
			+ "(\\.[a-zA-Z]([a-zA-Z0-9-]{0,61}[a-zA-Z0-9])?)*");
	
	private DomainName(String name) {
		this.name = name;
		var parts = name.split("\\.");
		for (String part : parts) {
			labels.add(new DNSLabel(part));
		}
	}
	
	List<DNSLabel> getLabels() {
		return labels;
	}
	
	byte[] toBytes() {
		List<byte[]> labelBytesList = new ArrayList<>();
		int totalLength = 0;
		for (DNSLabel label : labels) {
			byte[] labelBytes = label.toBytes();
			labelBytesList.add(labelBytes);
			totalLength += labelBytes.length;
		}
		byte[] result = new byte[totalLength + 1]; // +1 for the null byte at the end
		int offset = 0;
		for (byte[] labelBytes : labelBytesList) {
			System.arraycopy(labelBytes, 0, result, offset, labelBytes.length);
			offset += labelBytes.length;
		}
		result[offset] = 0; // null byte at the end
		return result;
	}

	byte[] toBytesWithLength() {
		byte[] bytes = toBytes();
		byte[] result = new byte[bytes.length + 2];
		result[0] = (byte) ((bytes.length >> 8) & 0xFF); // high byte of length
		result[1] = (byte) (bytes.length & 0xFF); // low byte of length
		System.arraycopy(bytes, 0, result, 2, bytes.length);
		return result;
	}
	static DomainName fromString(ProtocolDevice device,String name) {
		if (name == null ) {
			Jns3Logger.logError(device.getName(), "Domain name is null");
			return null;
		}
		if (name.isEmpty()) {
			Jns3Logger.logError(device.getName(), "Domain name is empty");
			return null;
		}
		if (!pattern.matcher(name).matches()) {
			Jns3Logger.logError(device.getName(), "Domain name is invalid: " + name);
			return null;
		}
		if (name.length() > 253) {
			Jns3Logger.logError(device.getName(), "Domain name is too long: " + name);
			return null;
		}
		return new DomainName(name.toLowerCase());
	}
}
