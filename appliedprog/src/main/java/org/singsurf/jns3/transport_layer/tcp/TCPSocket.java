package org.singsurf.jns3.transport_layer.tcp;

import org.singsurf.jns3.Jns3Logger;
import org.singsurf.jns3.generic_protocol.ProtocolReceiver;
import org.singsurf.jns3.generic_protocol.ProtocolSocket;
import org.singsurf.jns3.hardware.NamedDevice;
import org.singsurf.jns3.transport_layer.PolledSocket;

/**
 * A socket that can be used by applications
 * to send and receive TCP datagrams through the
 * {@link TCPProtocol}. 
 * Sockets can be created by applications 
 * and bound to a port and IP address.
 */
public class TCPSocket extends PolledSocket<SocketMessage> implements NamedDevice {
	public TCPProtocol tcpProtocol;

	TCPSocket(TCPProtocol protocol) {
		super(protocol);
		this.tcpProtocol = protocol;
		Jns3Logger.logInfo(name, "Created socket " + this);
	}

	TCPSocket(String name, TCPProtocol protocol, ProtocolReceiver<SocketMessage> receiver) {
		super(protocol, receiver);
		this.tcpProtocol = protocol;
	}

	@Override 
	public String toString() {
		return "TCPSocket["+name+" "+state 
				+" "+ localAddress + " : " +  Short.toUnsignedInt(localPort)
				+", "+ getLocalAddress() + " : " +  Short.toUnsignedInt(remotePort) + "]";
	}

	/**
	 * Not implemented for TCP sockets. Use {@link #send(String)} instead.
	 * @param message the message to send
	 */
	public void send(SocketMessage message) {
		Jns3Logger.logError(tcpProtocol.getName(), "send(SocketMessage) Not implented fot TCP");
	}

	public void send(String message) {
		if(tcpProtocol == null) {
			Jns3Logger.logError(name, "Socket is not bound to a controller");
		}
		if(remoteAddress == null) {
			Jns3Logger.logError(name, "Socket is not bound to an address");
		}
		var msg = new SocketMessage(localAddress, localPort, remoteAddress, remotePort, message.getBytes());
		Jns3Logger.logSend(name, msg.toHeaderString());
		tcpProtocol.send(msg);
	}

	public void send(byte[] message) {
		if(tcpProtocol == null) {
			Jns3Logger.logError(name, "Socket is not bound to a controller");
		}
		if(remoteAddress == null) {
			Jns3Logger.logError(name, "Socket is not bound to an address");
		}
		var msg = new SocketMessage(localAddress, localPort, remoteAddress, remotePort, message);
		Jns3Logger.logSend(name, msg.toHeaderString());
		tcpProtocol.send(msg);
	}
	
	public String pollString() {
		var msg = poll();
		if(msg == null) {
			return null;
		}
		Jns3Logger.logRec(name, msg.toHeaderString());
		return new String(msg.getContents());
	}

	public byte[] pollBytes() {
		var msg = poll();
		if(msg == null) {
			return null;
		}
		Jns3Logger.logRec(name, msg.toHeaderString());
		return msg.getContents();
	}

	/**
	 * Closes the socket and unbinds it from the {@link TCPProtocol}.
	 */
	@Override
	public void close() {
		tcpProtocol.close(this);
	}

	public void hangup() {
		state = ProtocolSocket.State.HANGUP;
	}

//	@Override
//	public void connect(IPAddress ip, short port) {
//		// TODO Auto-generated method stub
//		
//	}
//
//
//	@Override
//	public void bind(IPAddress address, short boundPort) {
//		// TODO Auto-generated method stub
//		
//	}

}
