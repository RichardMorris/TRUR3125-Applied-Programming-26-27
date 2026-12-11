package org.singsurf.jns3.application_layer.dns;

import org.singsurf.jns3.hardware.PC;

/**
 * A helper class to provide access to package-private methods 
 * and classes for testing purposes.
 * Provides a page loader for loading files from current directory.
 */
public class DNSVisibilityHelper {

	public DNSVisibilityHelper() {
	}

	public DNSMessage createQuery(PC pc1, short typeA, String domainStr) {
		return DNSMessage.createQuery(pc1, typeA, domainStr);
	}

}
