package org.singsurf.jns3.application_layer.dns;

/**
 * A helper class to provide access to package-private methods 
 * and classes for testing purposes.
 * Provides a page loader for loading files from current directory.
 */
public class DNSVisibilityHelper {

	public DNSVisibilityHelper() {
	}

	public DNSMessage createQuery(DNSProtocol prot, short typeA, String domainStr) {
		return DNSMessage.createQuery(prot, typeA, domainStr);
	}

}
