package org.singsurf.jns3.application_layer.http;

import java.io.InputStream;

import org.singsurf.jns3.FileLoader;
import org.singsurf.jns3.application_layer.dns.DomainName;

/**
 * A helper class to provide access to package-private methods 
 * and classes for testing purposes.
 * Provides a page loader for loading files from current directory.
 */
public class HTTPVisibilityHelper {

	public HTTPVisibilityHelper() {
	}

	public String getRequestString(HTTPClient http, String string) {
		return http.getRequestString(string);
	}

	public FileLoader getPageLoader() {
		return new FileLoader() {
			@Override
			public InputStream loadFile(String path) {
				if(path.startsWith("/")) {
					path = path.substring(1);
				}
				return getClass().getResourceAsStream(path);
			}
		};
	}

	public String getFullResponse(HTTPServer http2, String string) {
		return http2.getFullResponse(string);
	}

	public DomainName getRequestDomain(HTTPClient http) {
		return http.requestDomain;
	}

	public String getRequestPage(HTTPClient http) {
		return http.requestPage;
	}

}
