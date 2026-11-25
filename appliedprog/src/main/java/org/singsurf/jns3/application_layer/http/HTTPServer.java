package org.singsurf.jns3.application_layer.http;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.singsurf.jns3.Jns3Logger;
import org.singsurf.jns3.Messages;
import org.singsurf.jns3.generic_protocol.LowerSocketAdapter;
import org.singsurf.jns3.generic_protocol.SocketFactory;
import org.singsurf.jns3.hardware.GlobalWallClock;
import org.singsurf.jns3.hardware.GlobalWallClock.TickListener;
import org.singsurf.jns3.hardware.ProtocolDevice;
import org.singsurf.jns3.transport_layer.tcp.SocketMessage;
import org.singsurf.jns3.transport_layer.tcp.TCPSocket;

/**
 * A simple HTTP server that listens for incoming HTTP requests and responds
 * with HTTP responses.
 */
public class HTTPServer implements LowerSocketAdapter<SocketMessage>, TickListener {
	public static final short PUBLIC_PORT = 80;
	static String le = Messages.getString("HTTPServer.LineEnd"); //$NON-NLS-1$

	String name;
	ProtocolDevice device;

	SocketFactory<SocketMessage> socketFactory;
	List<TCPSocket> sockets = new ArrayList<>();
	PageLoader pageLoader;
	Map<Integer, String> responseCodes = new HashMap<>();
	
	
	public PageLoader getPageLoader() {
		return pageLoader;
	}

	public void setPageLoader(PageLoader fileLoader) {
		this.pageLoader = fileLoader;
	}

	public HTTPServer(ProtocolDevice device) {
		this.device = device;
		name = device.getName() + "-HTTPD"; //$NON-NLS-1$
		GlobalWallClock.getInstance().addTickListener(this);
	}

	@Override
	public void setSocketFactory(SocketFactory<SocketMessage> factory) {
		this.socketFactory = factory;
		var socket = socketFactory.createSocket(device.getName() + "-HTTPD"); //$NON-NLS-1$
		var multicastAddress = device.getMulticastAddress();
		socket.bind(multicastAddress, PUBLIC_PORT);
		sockets.add((TCPSocket) socket);
	}

	String getHTTPCodeMessage(int code) {
		var res = Messages.getString("HTTPServer.Code"+code); //$NON-NLS-1$
		if(res.startsWith("!")) { //$NON-NLS-1$
			return "" + code +" Unknown"; //$NON-NLS-1$ //$NON-NLS-2$
		} else {
			return "" + code + " " + res; //$NON-NLS-1$ //$NON-NLS-2$ 
		}
	}
	
	/**
	 * Returns the HTTP 200 OK response header with the specified content length.
	 * 
	 * @param contentLength The length of the content in bytes.
	 * @return The HTTP 200 OK response header as a string.
	 */
	public String get200ReplyHeader(int contentLength) {
		StringBuilder sb = new StringBuilder();
		sb.append(Messages.getString("HTTPServer.HTTPVersion")); //$NON-NLS-1$ //$NON-NLS-2$
		sb.append(" ") .append(getHTTPCodeMessage(200)).append(le); //$NON-NLS-1$
		sb.append("Server: ").append(Messages.getString("HTTPServer.ServerSignature")).append(le); //$NON-NLS-1$ //$NON-NLS-2$
		sb.append("Content-Type: ").append(Messages.getString("HTTPServer.ContentType")).append(le); //$NON-NLS-1$ //$NON-NLS-2$
		sb.append("Content-Length: ").append(contentLength).append(le); //$NON-NLS-1$ //$NON-NLS-2$
		sb.append(le); //$NON-NLS-1$
		return sb.toString();
	}

	public String getErrorHeader(int code) {
		StringBuilder sb = new StringBuilder();
		sb.append(Messages.getString("HTTPServer.HTTPVersion")); //$NON-NLS-1$ //$NON-NLS-2$
		sb.append(" ") .append(getHTTPCodeMessage(code)).append(le); //$NON-NLS-1$
		sb.append("Server: ").append(Messages.getString("HTTPServer.ServerSignature")).append(le); //$NON-NLS-1$ //$NON-NLS-2$
		sb.append(le);
		return sb.toString();
	}

	public byte[] getFullResponse(String path) {
		var stream = loadFile(path);
		if(stream == null) {
			Jns3Logger.logError(name, "File not found: " + path); //$NON-NLS-1$
			var header = getErrorHeader(404);
			return header.getBytes();
		}
		try {
			var bytes = stream.readAllBytes();
			var header = get200ReplyHeader(bytes.length);
			byte[] res = new byte[header.length() + bytes.length];
			System.arraycopy(header.getBytes(), 0, res, 0, header.length());
			System.arraycopy(bytes, 0, res, header.length(), bytes.length);
			return res;
		} catch (Exception e) {
			Jns3Logger.logError(name, "Error reading file: " + path); //$NON-NLS-1$
			return new byte[0];
		}
	}

	public InputStream loadFile(String path) {
		return pageLoader.loadFile(path);
	}

	public String lastRequest = null;
	@Override
	public void onTick() {
		for(var socket : sockets) {
			SocketMessage datagram;
			while((datagram = socket.poll()) != null) {
				Jns3Logger.logRec(name, datagram.toHeaderString());
				lastRequest = new String(datagram.getContents());
				var responseBytes = parseRequest(lastRequest);
				var response = new SocketMessage(
						datagram.getDestIP(),
						datagram.getDestPort(), 
						datagram.getSrcIP(),	
						datagram.getSrcPort(), 
						responseBytes);
				Jns3Logger.logSend(name, response.toHeaderString());
				socket.send(response);
			}
		}
	}

	public byte[] parseRequest(String request) {
		var lines = request.split("\r\n"); //$NON-NLS-1$
		if(lines[0].startsWith("GET")) { //$NON-NLS-1$
			var parts = lines[0].split(" "); //$NON-NLS-1$
			if(parts.length >= 2) {
				return getFullResponse(parts[1]);
			}
			Jns3Logger.logError(name, "Malformed GET request: " + lines[0]); //$NON-NLS-1$
			return getErrorHeader(400).getBytes();
		} else {
			Jns3Logger.logError(name, "Unknown request type: "+lines[0]); //$NON-NLS-1$
			return getErrorHeader(405).getBytes();
		}
	}
}
