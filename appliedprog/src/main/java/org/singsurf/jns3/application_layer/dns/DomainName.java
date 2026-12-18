package org.singsurf.jns3.application_layer.dns;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;

import org.singsurf.jns3.Jns3Logger;
import org.singsurf.jns3.hardware.ProtocolDevice;

/**
 * Represents a domain name in the DNS system.
 */
public class DomainName {
	String name;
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

	private DomainName() {
		this.name = "";
	}

	/**
	 * Returns the list of labels that make up this domain name.
	 * @return List of DNSLabel objects.
	 */
	public List<DNSLabel> getLabels() {
		return labels;
	}
	
	/**
	 * Returns the number of labels in this domain name.
	 * @return Number of labels.
	 */
	public int numLabels() {
		return labels.size();
	}
	
	/**
	 * Whether this name matches the tail of the query.
	 * So "org".matchTail("wikipedia.org") is true.
	 * @param queryName
	 * @return
	 */
	boolean matchTail(DomainName queryName) {
		int myParts = labels.size();
		var queryLabels = queryName.labels;
		int queryParts = queryLabels.size();
		if(myParts > queryParts) {
			return false;
		}
		for(int rpos=0; rpos < myParts; ++rpos) {
			var myPart = labels.get(myParts-rpos-1);
			var qPart = queryLabels.get(queryParts-rpos-1);
			if(!myPart.equals(qPart)) {
				return false;
			}
		}
		return true;
	}
	
	/**
	 * Converts this domain name to its byte representation.
	 * Each label is prefixed with its length, and the name is terminated with a null byte.
	 * @return Byte array representing the domain name.
	 */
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

	/**
	 * Converts this domain name to its byte representation with a length prefix.
	 * The first two bytes represent the length of the domain name, followed by the domain name bytes.
	 * @return Byte array representing the domain name with length prefix.
	 */
	byte[] toBytesWithLength() {
		byte[] bytes = toBytes();
		byte[] result = new byte[bytes.length + 2];
		result[0] = (byte) ((bytes.length >> 8) & 0xFF); // high byte of length
		result[1] = (byte) (bytes.length & 0xFF); // low byte of length
		System.arraycopy(bytes, 0, result, 2, bytes.length);
		return result;
	}
	
	@Override
	public String toString() {
		return name == "" ? "<Root>" : name;
	}
	

	public String asEmail() {
		if(labels.size() < 2) {
			return null;
		}
		var localPart = labels.get(0).toString();
		var domainPart = name.substring(localPart.length()+1);
		return localPart + "@" + domainPart;
	}

	@Override
	public int hashCode() {
		return Objects.hash(name);
	}

	@Override
	public boolean equals(Object obj) {
		if (this == obj)
			return true;
		if (obj == null)
			return false;
		if (getClass() != obj.getClass())
			return false;
		DomainName other = (DomainName) obj;
		return Objects.equals(name, other.name);
	}
	
	public static DomainName fromString(ProtocolDevice device,String name) {
		if (name == null ) {
			Jns3Logger.logError(device.getName(), "Domain name is null");
			return null;
		}
		if (name.isEmpty()) {
			return emptyName();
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
	
	/**
	 * Creates a DomainName object from a byte array starting at the given offset.
	 * The byte array should represent a domain name in DNS format (length-prefixed labels).
	 * @param device The device associated with this domain name.
	 * @param bytes The byte array containing the domain name.
	 * @param offset The starting index in the byte array.
	 * @return A DomainName object, or null if the input is invalid.
	 */
	static DomainName fromBytes(ProtocolDevice device, byte[] bytes, int offset) {
		if (bytes == null || bytes.length == 0) {
			Jns3Logger.logError(device.getName(), "Domain name bytes are null or empty");
			return null;
		}
		if (offset < 0 || offset >= bytes.length) {
			Jns3Logger.logError(device.getName(), "Offset is out of bounds");
			return null;
		}
		if(bytes.length - offset < 1) {
			Jns3Logger.logError(device.getName(), "Not enough bytes to read domain name");
			return null;
		}
		StringBuilder nameBuilder = new StringBuilder();
		int index = offset;
		while (index < bytes.length) {
			int length = bytes[index++] & 0xFF; // get the length of the label
			if (length == 0) {
				break; // end of domain name
			}
			if (index + length > bytes.length) {
				Jns3Logger.logError(device.getName(), "Domain name bytes are invalid");
				return null;
			}
			if (nameBuilder.length() > 0) {
				nameBuilder.append('.');
			}
			nameBuilder.append(new String(bytes, index, length));
			index += length;
		}
		return fromString(device, nameBuilder.toString());
	}
	
	/**
	 * Create the empty name.
	 * Use in the root domain file.
	 * @return
	 */
	
	static DomainName emptyName() {
		return new DomainName();
	}

	/**
	 * Build a domain name from a string ending in a full stop.
	 * Eg {@code a.root-servers.net.}, {@code org.} or {@code .}.
	 * These are used in zone files.  
	 * @param dev
	 * @param string
	 * @return
	 */
	static DomainName fromDotString(ProtocolDevice dev, String string) {
		if(string == null || string.isEmpty()) {
			Jns3Logger.logError(dev.getName(), "Domain name is null or empty");
			return null;
		}
		if(!string.endsWith(".")) {
			Jns3Logger.logError(dev.getName(), "Domain name does not end with a dot: " + string);
			return null;
		}
		string = string.substring(0, string.length() - 1);
		if(string.isEmpty()) {
			return emptyName();
		}
		return fromString(dev, string);
	}

}
