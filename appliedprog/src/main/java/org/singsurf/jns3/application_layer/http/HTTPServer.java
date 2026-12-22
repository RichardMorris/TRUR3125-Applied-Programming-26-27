package org.singsurf.jns3.application_layer.http;

import java.io.InputStream;
import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.List;

import org.singsurf.jns3.FileLoader;
import org.singsurf.jns3.GlobalWallClock;
import org.singsurf.jns3.GlobalWallClock.TickListener;
import org.singsurf.jns3.Jns3Logger;
import org.singsurf.jns3.Messages;
import org.singsurf.jns3.generic_protocol.LowerSocketAdapter;
import org.singsurf.jns3.generic_protocol.Protocol;
import org.singsurf.jns3.generic_protocol.SocketFactory;
import org.singsurf.jns3.hardware.ProtocolDevice;
import org.singsurf.jns3.network_layer.IPProtocol;
import org.singsurf.jns3.transport_layer.PolledSocket;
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
public class HTTPServer extends Protocol implements LowerSocketAdapter<SocketMessage>, TickListener {
	public static final short PUBLIC_PORT = 80;
	static String le = Messages.getString("HTTP.LineEnd"); //$NON-NLS-1$

	ProtocolDevice device;

	TCPSocketFactory socketFactory;
	List<TCPSocket> sockets = new ArrayList<>();
	FileLoader pageLoader;
	List<String> requests = new ArrayList<>();
	List<String> responses = new ArrayList<>();

	/**
	 * Constructs an HTTPServer with the specified ProtocolDevice and PageLoader.
	 * 
	 * @param device     The ProtocolDevice associated with this server.
	 * @param pageLoader The PageLoader used to load requested pages.
	 */
	public HTTPServer(ProtocolDevice device, FileLoader pageLoader) {
		super(device.getName() + "-HTD");
		this.device = device;
		this.pageLoader = pageLoader;
		device.addProtocol(this);
		device.getTCPProtocol().register(this);
		GlobalWallClock.getInstance().addTickListener(this);
	}

	/**
	 * Sets the SocketFactory for this server, which is used to create sockets for
	 * incoming connections.
	 * 
	 * @param factory The SocketFactory to set.
	 */
	@Override
	public void setSocketFactory(SocketFactory<SocketMessage> factory) {
		socketFactory = (TCPSocketFactory) factory;
		createServerSocket();
	}

	/**
	 * Creates a server socket that listens on the public HTTP port (80).
	 * This socket will accept incoming connections and handle HTTP requests.
	 */
	void createServerSocket() {
		var socket = socketFactory.createSocket(device.getName() + "-HTD"); //$NON-NLS-1$
		socket.bind(device.getIPAddress(), PUBLIC_PORT);
		socket.listen();
		sockets.add(socket);
	}

	/**
	 * Checks for incoming HTTP requests on all sockets and processes them.
	 * Currently only supports HTTP GET requests on the listening socket.
	 */
	@Override
	public void onTick() {
		List<TCPSocket> socketsToProcess = new ArrayList<>();
		List<TCPSocket> toRemove = new ArrayList<>();
		for(var socket : sockets) {
			if( socket.isHangup()) {
				Jns3Logger.logInfo(name, "Socket is closing: " + socket);
				toRemove.add(socket);
				continue; // Skip sockets that are closing
			}
			
			if(!IPProtocol.ANY_ADDRESS.equals(socket.getRemoteAddress())) {
				if(!socket.isEmpty()) {
					Jns3Logger.logError(name, "Incoming messages on non listerning sockets not yet implemented: " + socket);
				}
				continue; // Skip sockets that are not listening
			}
			socketsToProcess.add(socket);
		}
		for(var socket : socketsToProcess) {
			// now we have a listening socket, check for incoming messages
			SocketMessage datagram;
			while((datagram = socket.poll()) != null) {
				logRec(datagram.toHeaderString());
				var lastRequest = new String(datagram.getContents());
				requests.add(lastRequest);
				var responseStr = parseRequest(lastRequest);
				responses.add(new String(responseStr));
				var privateSocket = (TCPSocket) socket.accept(datagram.getSrcIP(),datagram.getSrcPort());
				privateSocket.send(responseStr);
				sockets.add(privateSocket);
			}
		}
		for(PolledSocket<SocketMessage> socket : toRemove) {
			sockets.remove(socket);
			socket.close();
		}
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
	String getReplyHeader(int contentLength, int code) {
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
	String getErrorHeader(int code) {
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
	String getFullResponse(String path) {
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
	
	/**
	 * Parses the HTTP request and generates the appropriate response.
	 * Currently, it only supports HTTP GET requests.
	 * 
	 * @param request The HTTP request string.
	 * @return The HTTP 200 response with contents or an error response if the request is not a GET request or if the requested file is not found.	
	 */
	String parseRequest(String request) {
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
	
	public FileLoader getPageLoader() {
		return pageLoader;
	}

	InputStream loadFile(String path) {
		return pageLoader.loadFile(path);
	}

	public List<TCPSocket> getSockets() {
		return sockets;
	}

}
