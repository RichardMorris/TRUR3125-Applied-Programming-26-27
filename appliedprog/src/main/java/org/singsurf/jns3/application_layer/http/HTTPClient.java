package org.singsurf.jns3.application_layer.http;

import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

import org.singsurf.jns3.GlobalWallClock;
import org.singsurf.jns3.GlobalWallClock.TickListener;
import org.singsurf.jns3.Jns3Logger;
import org.singsurf.jns3.Messages;
import org.singsurf.jns3.application_layer.dns.DomainName;
import org.singsurf.jns3.generic_protocol.LowerSocketAdapter;
import org.singsurf.jns3.generic_protocol.Protocol;
import org.singsurf.jns3.generic_protocol.SocketFactory;
import org.singsurf.jns3.hardware.NamedDevice;
import org.singsurf.jns3.hardware.ProtocolDevice;
import org.singsurf.jns3.network_layer.IPAddress;
import org.singsurf.jns3.transport_layer.PolledSocket;
import org.singsurf.jns3.transport_layer.tcp.SocketMessage;
import org.singsurf.jns3.transport_layer.tcp.TCPSocket;
import org.singsurf.jns3.transport_layer.tcp.TCPSocketFactory;

/**
 * A simple HTTP client that can send HTTP GET requests to a server and receive HTTP responses.
 */
public class HTTPClient extends Protocol implements LowerSocketAdapter<SocketMessage>, TickListener {
	static String le = Messages.getString("HTTP.LineEnd"); //$NON-NLS-1$

	ProtocolDevice device;

	List<String> receivedPages = new ArrayList<>();
	TCPSocketFactory socketFactory;
	List<TCPSocket> sockets = new ArrayList<>();
	String compiledMessage = "";
	
	DomainName requestDomain=null;
	String requestPage=null;
	
	public HTTPClient(ProtocolDevice device) {
		super(device.getName() + "-HTC");
		this.device = device;
		device.addProtocol(this);
		device.getTCPProtocol().register(this);
		GlobalWallClock.getInstance().addTickListener(this);
	}

	@Override
	public void setSocketFactory(SocketFactory<SocketMessage> factory) {
		this.socketFactory = (TCPSocketFactory) factory;
	}

	/**
	 * Request a page from the given IP address and path.
	 * This will send an HTTP GET request to the specified server 
	 * 
	 * @param address The IP address of the server.
	 * @param path The path of the page to request (e.g., "/index.html").
	 */
	public void requestPage(IPAddress address, String path) {
		String request = getRequestString(path);
		var socket =  socketFactory.createSocket(device.getName() + "-HTC");
		socket.connect(address, (short) 80);
		sockets.add(socket);
		socket.send(request);
	}

	@Override
	public void onTick() {
		List<TCPSocket> toClose = new ArrayList<>();
		List<TCPSocket> toRemove = new ArrayList<>();
		for(var socket : sockets) {
			if( socket.isClosed()) {
				Jns3Logger.logInfo(name, "Socket is closed: " + socket);
				toRemove.add(socket);
				continue; // Skip sockets that are closing
			}

			String message; 
			while((message = socket.pollString()) != null) {
				var flag = parseResponse(message);
				if(flag) {
					toClose.add(socket);
				}
			}
		}
		for(PolledSocket<SocketMessage> socket : toClose) {
			socket.close();
		}
		for(NamedDevice socket : toRemove) {
			sockets.remove(socket);
		}
		
		if(requestDomain!=null) {
			var ip = device.getDNSProtocol().getCacheAddressByName(requestDomain);
			if(ip!=null) {
				requestPage(ip,requestPage);
				requestDomain = null;
				requestPage = null;
			}
		}
	}
	
	/**
	 * Return the request string for an HTTP GET request to the specified path.
	 * 
	 * @param path The path of the page to request (e.g., "/index.html").
	 * @return The HTTP GET request header.
	 */
	String getRequestString(String path) {
		var format = Messages.getString("HTTPClient.GetRequestFormat"); //$NON-NLS-1$
		var version = Messages.getString("HTTPClient.HTTPVersion"); //$NON-NLS-1$
		var userAgent = Messages.getString("HTTPClient.UserAgent"); //$NON-NLS-1$
		var request = MessageFormat.format(format, path, version, userAgent);
		return request;
	}



	/**
	 * Parses the HTTP response message and extracts the body if the response is complete.
	 * If the response is not complete, it will wait for more data.
	 * 
	 * @param message The HTTP response message received from the server.
	 */
	boolean parseResponse(String message) {
		compiledMessage += message;
		if(compiledMessage.contains("\r\n\r\n")) {
			String[] parts = compiledMessage.split("\r\n\r\n", 2);
			if(parts.length < 2) {
				return false;
			}
			String header = parts[0];
			String body = parts[1];
			var headerLines = header.split("\r\n");
			if(headerLines.length > 0) {
				String statusLine = headerLines[0];
				if(statusLine.startsWith("HTTP/")) {
					String[] statusParts = statusLine.split(" ", 3);
					if(statusParts.length >= 2) {
						String statusCode = statusParts[1];
						if(statusCode.equals("200")) {
						} else {
							Jns3Logger.logError(name, "Received non-200 status code: " + statusCode);
							return false;
						}
					}
				}
				int contentLength = -1;
				for(String line : headerLines) {
					if(line.toLowerCase().startsWith("content-length:")) {
						String[] parts2 = line.split(":", 2);
						if(parts2.length == 2) {
							String lengthStr = parts2[1].trim();
							try {
								contentLength = Integer.parseInt(lengthStr);
							} catch(NumberFormatException e) {
								Jns3Logger.logError(name, "Invalid Content-Length value: " + lengthStr);
								return false;
							}
						}
					}
				}
				if(contentLength >= 0) {
					if(body.length() >= contentLength) {
						String responseBody = body.substring(0, contentLength);
						receivedPages.add(responseBody);
						logRec("Received completed response: " + responseBody.length() + " bytes");
						compiledMessage = "";
						return true;
					} else {
						Jns3Logger.logInfo(name, "Waiting for more data. Current body length: " + body.length() + ", expected: " + contentLength);
					}
				} else {
					Jns3Logger.logInfo(name, "Content-Length header not found.");
				}
			}
		}
		return false;
	}

	/**
	 * Returns the list of all received pages.
	 * 
	 * @return A list of strings, each representing 
	 * a complete HTML page.
	 */
	public List<String> getReceivedPages() {
		return receivedPages;
	}

	public List<TCPSocket> getSockets() {
		return sockets;
	}

	/**
	 * Find a page from an URL.
	 * URL are of the format
	 * {@code http://en.wikipedia.org/wiki/Domain_Name_System}
	 * @param url string with the url
	 */
	public void requestPage(String url) {
		Pattern pat = Pattern.compile("http://([^/]+)/(.*)");
		var matcher = pat.matcher(url);
		if(matcher.matches()) {
			var name = matcher.group(1);
			var page = matcher.group(2);
			var dnsProtocol = device.getDNSProtocol();
			this.requestDomain = DomainName.fromString(dnsProtocol,name);
			this.requestPage = page;
			dnsProtocol.lookupIpByName(name);
		} else {
			Jns3Logger.logError(name, "No match for "+ url);
		}
	}
	
	
}
