package org.singsurf.jns3.network_layer.icmp;

import java.util.List;

import org.singsurf.jns3.generic_protocol.LowerAdapter;
import org.singsurf.jns3.generic_protocol.Protocol;
import org.singsurf.jns3.generic_protocol.ProtocolHandler;
import org.singsurf.jns3.generic_protocol.ProtocolSender;
import org.singsurf.jns3.generic_protocol.visitors.ProtocolVisitor;
import org.singsurf.jns3.hardware.ProtocolDevice;
import org.singsurf.jns3.network_layer.IPAddress;
import org.singsurf.jns3.network_layer.IPPacket;
import org.singsurf.jns3.network_layer.PacketSender;

/**
 * Implements the ICMP protocol,
 *  including ping, traceroute and handling TTL expired messages.
 *   sending and receiving, 
 * ping requests, and delegation to handlers.
 */
public class ICMPProtocol extends Protocol implements LowerAdapter<IPPacket> {
	public static final byte IMCP_PROTOCOL = 0x01;
	
	ICMPPacketReceiver icmpPacketReceiver;
	PingController pingController;
	PingRequestHandler pingRequestHandler;
	
	public ICMPProtocol(ProtocolDevice device) {
		super(device.getName() + "-ICMP", device);
		icmpPacketReceiver = new ICMPPacketReceiver(this);
		pingController = PingController.newInstance(this,device);
		icmpPacketReceiver.addHandler(pingController);
		pingRequestHandler = new PingRequestHandler(this);
		icmpPacketReceiver.addHandler(pingRequestHandler);
	}

	@Override
	public void setOutboundSender(ProtocolSender<IPPacket> sender) {
		pingController.setPacketSender((PacketSender) sender);
		pingRequestHandler.setSender((PacketSender) sender);
		
	}

	@Override
	public List<ProtocolHandler<IPPacket>> getInboundHandlers() {
		return List.of(icmpPacketReceiver);
	}

	public void sendPingRequest(IPAddress ipAddress2, int i) {
		pingController.sendPingRequest(ipAddress2, i);		
	}

	public void sendTraceroute(IPAddress ipAddress2) {
		pingController.sendTraceroute(ipAddress2);
	}

	public List<PingController.PingReplyRecord> getCompletedPings() {
		return pingController.getCompletedPings();
	}
	
	public List<PingController.PingReplyRecord> getWarnings() {
		return pingController.getWarnings();
	}

	public void addHandler(ICMPMessageHandler handler) {
		icmpPacketReceiver.addHandler(handler);		
	}

	@Override
	public <R> R accept(ProtocolVisitor<R> visitor, IPPacket frame) {
		if(! ICMPMessage.isICMPMessage(frame)) return null;
		var icmpMessage = ICMPMessage.parsePacket(frame);
		return visitor.visit(this, icmpMessage);
	}

	public ICMPMessage createDestUnreachable(IPPacket packet, byte code) {
		return ICMPMessage.createMessage(ICMPMessage.DEST_UNREACHABLE_TYPE, code, 0, packet);
	}

	public ICMPMessage createTTLExpired(IPPacket packet) {
		return ICMPMessage.createMessage(ICMPMessage.TIME_EXCEEDED_TYPE, ICMPMessage.TTL_EXCEEDED_CODE, 0, packet);
	}

	public ICMPMessage createTooShortError(IPPacket packet) {
		byte[] errorData = new byte[28];
		System.arraycopy(packet.getBytes(), 0, errorData, 0, Math.min(packet.getBytes().length, 28));
		return ICMPMessage.createMessage(ICMPMessage.PARAMETER_PROBLEM_TYPE, ICMPMessage.TOO_SHORT_CODE, 0, packet);
	}

	public ICMPMessage createParamProblem(IPPacket packet, int octet) {
		int rest = octet << 24;
		return ICMPMessage.createMessage(ICMPMessage.PARAMETER_PROBLEM_TYPE, ICMPMessage.POINTER_CODE, rest, packet);
	}
}
