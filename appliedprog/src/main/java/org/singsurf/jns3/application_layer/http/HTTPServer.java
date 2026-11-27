package org.singsurf.jns3.application_layer.http;

import java.io.InputStream;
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
import org.singsurf.jns3.network_layer.IPProtocol;
import org.singsurf.jns3.transport_layer.tcp.AddressQuartet;
import org.singsurf.jns3.transport_layer.tcp.SocketMessage;
import org.singsurf.jns3.transport_layer.tcp.TCPSocket;
import org.singsurf.jns3.transport_layer.tcp.TCPSocketFactory;

/**
 * A simple HTTP server that listens for incoming HTTP requests and responds
 * with HTTP responses.
 * <p>
 * The format of the HTTP response can be configured using the 
 * properties file.
 */
public class HTTPServer implements LowerSocketAdapter<SocketMessage>, TickListener {
	public static final short PUBLIC_PORT = 80;
	static String le = Messages.getString("HTTP.LineEnd"); //$NON-NLS-1$

	String name;
	ProtocolDevice device;

	TCPSocketFactory socketFactory;
	List<TCPSocket> sockets = new ArrayList<>();
	PageLoader pageLoader;
	List<String> requests = new ArrayList<>();
	List<String> responses = new ArrayList<>();

	/**
	 * Constructs an HTTPServer with the specified ProtocolDevice and PageLoader.
	 * 
	 * @param device     The ProtocolDevice associated with this server.
	 * @param pageLoader The PageLoader used to load requested pages.
	 */
	public HTTPServer(ProtocolDevice device, PageLoader pageLoader) {
		this.device = device;
		name = device.getName() + "-HTTPD"; //$NON-NLS-1$
		this.pageLoader = pageLoader;
		GlobalWallClock.getInstance().addTickListener(this);
	}

	
	@Override
	public void setSocketFactory(SocketFactory<SocketMessage> factory) {
		this.socketFactory = (TCPSocketFactory) factory;
		var socket = socketFactory.createSocket(device.getName() + "-HTTPD"); //$NON-NLS-1$
		socket.bind(IPProtocol.ANY_ADDRESS, PUBLIC_PORT);
		socket.setLocalAddress(device.getIPAddress(), PUBLIC_PORT);
		sockets.add(socket);
	}

	/**
	 * Returns the HTTP status message corresponding to the given status code.
	 * If the code is not recognised, it returns a default message indicating that
	 * the code is unknown.
	 * 
	 * @param code The HTTP status code.
	 * @return The corresponding HTTP status message, like "200 OK" or "404 Not Found".
	 */
	String getHTTPCodeMessage(int code) {
		var res = Messages.getString("HTTPServer.Code"+code); //$NON-NLS-1$
		if(res.startsWith("!")) { //$NON-NLS-1$
			Jns3Logger.logError(name, "Unknown HTTP code: " + code); //$NON-NLS-1$
			return "" + code +" Unknown"; //$NON-NLS-1$ //$NON-NLS-2$
		} else {
			return "" + code + " " + res; //$NON-NLS-1$ //$NON-NLS-2$ 
		}
	}
	
	/**
	 * Returns the HTTP 200 OK response header with the specified content length.
	 * 
	 * @param contentLength The length of the content in bytes.
	 * @param code The HTTP status code (e.g., 200 for OK).
	 * @return The HTTP 200 OK response header as a string.
	 */
	public String getReplyHeader(int contentLength, int code) {
		var format = Messages.getString("HTTPServer.ResponseFormat"); //$NON-NLS-1$
		var version = Messages.getString("HTTPServer.HTTPVersion"); //$NON-NLS-1$
		var httpCodeMessage = getHTTPCodeMessage(code);		
		var serverSignature = Messages.getString("HTTPServer.ServerSignature"); //$NON-NLS-1$
		return MessageFormat.format(format, version, httpCodeMessage, serverSignature, String.valueOf(contentLength));
	}

	/**
	 * Returns the HTTP error response header for the specified status code.
	 * 
	 * @param code The HTTP status code (e.g., 404, 500).
	 * @return The HTTP error response header as a string.
	 */
	public String getErrorHeader(int code) {
		var format = Messages.getString("HTTPServer.ErrorResponse"); //$NON-NLS-1$
		var httpCodeMessage = getHTTPCodeMessage(code);
		var version = Messages.getString("HTTPServer.HTTPVersion"); //$NON-NLS-1$
		var serverSignature = Messages.getString("HTTPServer.ServerSignature"); //$NON-NLS-1$
		return MessageFormat.format(format, version, httpCodeMessage, serverSignature);
	}

	/**
	 * The full response for a given path, 
	 * including the HTTP response header and the content of the requested file.
	 * If the file is not found, it returns a 404 Not Found response.
	 * If the file cant be read, it returns a 500 Internal Server Error response.
	 * 
	 * @return The full response or a 404 response if path not found
	 */
	public String getFullResponse(String path) {
		var stream = loadFile(path);
		if(stream == null) {
			Jns3Logger.logError(name, "File not found: " + path); //$NON-NLS-1$
			var header = getErrorHeader(404);
			return header;
		}
		try {
			var bytes = stream.readAllBytes();
			var header = getReplyHeader(bytes.length, 200);
			byte[] res = new byte[header.length() + bytes.length];
			System.arraycopy(header.getBytes(), 0, res, 0, header.length());
			System.arraycopy(bytes, 0, res, header.length(), bytes.length);
			return new String(res);
		} catch (Exception e) {
			Jns3Logger.logError(name, "Error reading file: " + path); //$NON-NLS-1$
			var header = getErrorHeader(500);
			return header;
		}
	}

	public PageLoader getPageLoader() {
		return pageLoader;
	}

	InputStream loadFile(String path) {
		return pageLoader.loadFile(path);
	}

	@Override
	public void onTick() {
		List<SocketMessage> incoming = new ArrayList<>();
		for(var socket : sockets) {
			SocketMessage datagram;
			while((datagram = socket.poll()) != null) {
				Jns3Logger.logRec(name, datagram.toHeaderString());
				incoming.add(datagram);
			}
		}
		for(var datagram : incoming) {
			var lastRequest = new String(datagram.getContents());
			requests.add(lastRequest);
			var responseStr = parseRequest(lastRequest);
			var privateSocket = getSocket(datagram.geFlippedAddressQuartet());
			responses.add(new String(responseStr));
			privateSocket.send(responseStr);
		}
	}

	private TCPSocket getSocket(AddressQuartet quartet) {
		for(var socket : sockets) {
			if(socket.getAddressQuartet().equals(quartet)) {
				return socket;
			}
		}
		var socket =  socketFactory.createSocket("http://"+quartet.remoteIP());
		socket.bind(quartet.remoteIP(), quartet.remotePort());
		socket.setLocalAddress(device.getIPAddress(), PUBLIC_PORT);
		sockets.add(socket);
		return socket;
	}


	/**
	 * Parses the HTTP request and generates the appropriate response.
	 * Currently, it only supports HTTP GET requests.
	 * 
	 * @param request The HTTP request string.
	 * @return The byte array of the HTTP 200 response or an error response if the request is not a GET request or if the requested file is not found.	
	 */
	public String parseRequest(String request) {
		var lines = request.split("\r\n"); //$NON-NLS-1$
		if(lines[0].startsWith("GET")) { //$NON-NLS-1$
			var parts = lines[0].split(" "); //$NON-NLS-1$
			if(parts.length >= 2) {
				return getFullResponse(parts[1]);
			}
			Jns3Logger.logError(name, "Malformed GET request: " + lines[0]); //$NON-NLS-1$
			return getErrorHeader(400);
		} else {
			Jns3Logger.logError(name, "Unknown request type: "+lines[0]); //$NON-NLS-1$
			return getErrorHeader(405);
		}
	}

	/**
	 * Returns the list of HTTP requests received by the server.
	 * 
	 * @return A list of HTTP request strings.
	 */
	public List<String> getRequests() {
		return requests;
	}

	/**
	 * Returns the list of HTTP responses sent by the server.
	 * 
	 * @return A list of HTTP response strings.
	 */
	public List<String> getResponses() {
		return responses;
	}
	
	
	
}
