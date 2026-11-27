package org.singsurf.jns3.application_layer.http;

import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.List;

import org.singsurf.jns3.Jns3Logger;
import org.singsurf.jns3.Messages;
import org.singsurf.jns3.generic_protocol.LowerSocketAdapter;
import org.singsurf.jns3.generic_protocol.SocketFactory;
import org.singsurf.jns3.hardware.GlobalWallClock;
import org.singsurf.jns3.hardware.GlobalWallClock.TickListener;
import org.singsurf.jns3.hardware.ProtocolDevice;
import org.singsurf.jns3.network_layer.IPAddress;
import org.singsurf.jns3.transport_layer.tcp.SocketMessage;
import org.singsurf.jns3.transport_layer.tcp.TCPSocket;
import org.singsurf.jns3.transport_layer.tcp.TCPSocketFactory;

/**
 * A simple HTTP client that can send HTTP GET requests to a server and receive HTTP responses.
 */
public class HTTPClient implements LowerSocketAdapter<SocketMessage>, TickListener {
	static String le = Messages.getString("HTTP.LineEnd"); //$NON-NLS-1$

	String name;
	ProtocolDevice device;

	List<String> receivedPages = new ArrayList<>();
	TCPSocketFactory socketFactory;
	List<TCPSocket> sockets = new ArrayList<>();
	String compiledMessage = "";
	
	public HTTPClient(ProtocolDevice device) {
		this.device = device;
		this.name = device.getName() + "-HTC";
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
		var privatePort = device.getNewPrivatePort();
		var msg = new SocketMessage(device.getIPAddress(), privatePort, 
				address, (short) 80, request.getBytes());
		var socket =  socketFactory.createSocket("http://"+address);
		socket.bind(address, (short) 80);
		socket.setLocalAddress(device.getIPAddress(), privatePort);
		sockets.add(socket);
		socket.send(msg);
	}

	/**
	 * Return the request string for an HTTP GET request to the specified path.
	 * 
	 * @param path The path of the page to request (e.g., "/index.html").
	 * @return The HTTP GET request header.
	 */
	public String getRequestString(String path) {
		var format = Messages.getString("HTTPClient.GetRequestFormat"); //$NON-NLS-1$
		var version = Messages.getString("HTTPClient.HTTPVersion"); //$NON-NLS-1$
		var userAgent = Messages.getString("HTTPClient.UserAgent"); //$NON-NLS-1$
		var request = MessageFormat.format(format, path, version, userAgent);
		return request;
	}

	@Override
	public void onTick() {
		for(var socket : sockets) {
			SocketMessage datagram;
			while((datagram = socket.poll()) != null) {
				String message = new String(datagram.getContents());
				parseResponse(message);
			}
		}
	}

	/**
	 * Parses the HTTP response message and extracts the body if the response is complete.
	 * If the response is not complete, it will wait for more data.
	 * 
	 * @param message The HTTP response message received from the server.
	 */
	void parseResponse(String message) {
		compiledMessage += message;
		if(compiledMessage.contains("\r\n\r\n")) {
			String[] parts = compiledMessage.split("\r\n\r\n", 2);
			if(parts.length < 2) {
				return;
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
							return;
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
							}
						}
					}
				}
				if(contentLength >= 0) {
					if(body.length() >= contentLength) {
						String responseBody = body.substring(0, contentLength);
						getReceivedPages().add(responseBody);
						Jns3Logger.logRec(name, "Received completed response: " + responseBody.length() + " bytes");
						compiledMessage = "";
					} else {
						Jns3Logger.logInfo(name, "Waiting for more data. Current body length: " + body.length() + ", expected: " + contentLength);
					}
				} else {
					Jns3Logger.logInfo(name, "Content-Length header not found.");
				}
				
			}
		}		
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
}
