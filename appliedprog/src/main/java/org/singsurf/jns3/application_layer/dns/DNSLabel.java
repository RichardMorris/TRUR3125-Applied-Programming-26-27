package org.singsurf.jns3.application_layer.dns;

import java.util.Objects;

/**
 * One part of a domain name.
 * For example, in the domain name "www.example.com", the labels are "www", "example", and "com".
 */
class DNSLabel {
	String label;

	DNSLabel(String label) {
		this.label = label;
	}

	/**
	 * Converts the label to a byte array in the DNS label format.
	 * The first byte is the length of the label, followed by the label itself.
	 *
	 * @return a byte array representing the DNS label
	 */
	byte[] toBytes() {
		byte[] labelBytes = label.getBytes();
		byte[] result = new byte[labelBytes.length + 1];
		result[0] = (byte) labelBytes.length;
		System.arraycopy(labelBytes, 0, result, 1, labelBytes.length);
		return result;
	}
	
	@Override
	public String toString() {
		return label;
	}

	@Override
	public int hashCode() {
		return Objects.hash(label);
	}

	@Override
	public boolean equals(Object obj) {
		if (this == obj)
			return true;
		if (obj == null)
			return false;
		if (getClass() != obj.getClass())
			return false;
		DNSLabel other = (DNSLabel) obj;
		return Objects.equals(label, other.label);
	}
	
	
}
