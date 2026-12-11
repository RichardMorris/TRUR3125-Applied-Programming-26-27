package org.singsurf.jns3.application_layer.dns;
import java.util.Arrays;
import java.util.List;

import org.singsurf.jns3.generic_protocol.ProtocolContainer;
import org.singsurf.jns3.hardware.ProtocolDevice;
import org.singsurf.jns3.network_layer.IPAddress;

public class DNSMessage implements ProtocolContainer {
	public static final short TYPE_A = 1;
	public static final short TYPE_NS = 2;
	public static final short TYPE_CNAME = 5;
	public static final short TYPE_SOA = 6;
	public static final short TYPE_ANY = 255;
	
	public static final short CLASS_IN = 1;
	
	public static final short OPCODE_QUERY = 0;
	
	public static final short RCODE_NOERROR = 0;
	public static final short RCODE_NO_SUCH_ENTRY = 3;
	public static final short RCODE_NOT_IMP = 4;
	
	short id;
	short flags;
	short numQuest;
	short numAns;
	short numAuth;
	short numAdd;
	Question[] questions;
	Response[] answers;
	Response[] authorities;
	Response[] additionals;
	
	public record Question(DomainName name, short type, short cls) {
		Question(DomainName name) {
			this(name, TYPE_A, CLASS_IN);
		}
		
		Question(DomainName name, short type) {
			this(name, type, CLASS_IN);
		}
		
		byte[] toBytes() {
			byte[] nameBytes = name.toBytes();
			byte[] result = new byte[nameBytes.length + 4];
			System.arraycopy(nameBytes, 0, result, 0, nameBytes.length);
			result[nameBytes.length] = (byte) ((type >> 8) & 0xFF);
			result[nameBytes.length + 1] = (byte) (type & 0xFF);
			result[nameBytes.length + 2] = (byte) ((cls >> 8) & 0xFF);
			result[nameBytes.length + 3] = (byte) (cls & 0xFF);
			return result;
		}

		@Override
		public String toString() {
			return String.format("Question[name=%s, type=%s, class=%s]", 
					name.toString(), typeToString(type), classToString(cls));
		}

		
	}
	
	interface Response {
		DomainName name();
		short type();
		short cls();
		int ttl();
		int rdlength();
		byte[] rdata();
		IPAddress ip();
		DomainName rname();
		
		public default byte[] toBytes() {
			byte[] nameBytes = name().toBytes();
			byte[] ipBytes = rdata();
			
			byte[] result = new byte[nameBytes.length + 10 + ipBytes.length];
			System.arraycopy(nameBytes, 0, result, 0, nameBytes.length);
			result[nameBytes.length] = (byte) ((type() >> 8) & 0xFF);
			result[nameBytes.length + 1] = (byte) (type() & 0xFF);
			result[nameBytes.length + 2] = (byte) ((cls() >> 8) & 0xFF);
			result[nameBytes.length + 3] = (byte) (cls() & 0xFF);
			result[nameBytes.length + 4] = (byte) ((ttl() >> 24) & 0xFF);
			result[nameBytes.length + 5] = (byte) ((ttl() >> 16) & 0xFF);
			result[nameBytes.length + 6] = (byte) ((ttl() >> 8) & 0xFF);
			result[nameBytes.length + 7] = (byte) (ttl() & 0xFF);
			result[nameBytes.length + 8] = (byte) ((ipBytes.length >> 8) & 0xFF);
			result[nameBytes.length + 9] = (byte) (ipBytes.length & 0xFF);
			System.arraycopy(ipBytes, 0, result, nameBytes.length + 10, ipBytes.length);
			
			return result;
		}

	}
	
	public record ResponseIP(DomainName name, IPAddress ip, short type, short cls, int ttl) implements Response {

		@Override
		public String toString() {
			return String.format("Response[name=%s, ip=%s, type=%s, class=%s, ttl=%d]", 
					name.toString(), ip.toString(),
					typeToString(type), classToString(cls),
					ttl);
		}

		@Override
		public DomainName rname() {
			return null;
		}

		@Override
		public int rdlength() {
			return 4;
		}

		@Override
		public byte[] rdata() {
			return ip.getBytes();
		}

	}

	/**
	 * #                   TTL     CLS TYP primary-NS          
	 * email nstld@ver...      serial-num rfrsh retry expire minttl

	 */
	public record ResponseSOA(DomainName name, int ttl, DomainName ns, DomainName email,
			int serial, int refresh, int retry, int expire, int minttl) implements Response {


		@Override
		public DomainName rname() {
			return null;
		}

		@Override
		public int rdlength() {
			return email.toBytes().length + 20;
		}

		@Override
		public byte[] rdata() {
			byte[] nsBytes = ns.toBytes();
			byte[] emailBytes = email.toBytes();
			byte[] result = new byte[nsBytes.length+ emailBytes.length + 20];
			System.arraycopy(nsBytes, 0, result, 0, nsBytes.length);
			System.arraycopy(emailBytes, 0, result, nsBytes.length, emailBytes.length);
			int offset = nsBytes.length + emailBytes.length;
			result[offset] = (byte) ((serial >> 24) & 0xFF);
			result[offset + 1] = (byte) ((serial >> 16) & 0xFF);
			result[offset + 2] = (byte) ((serial >> 8) & 0xFF);
			result[offset + 3] = (byte) (serial & 0xFF);
			result[offset + 4] = (byte) ((refresh >> 24) & 0xFF);
			result[offset + 5] = (byte) ((refresh >> 16) & 0xFF);
			result[offset + 6] = (byte) ((refresh >> 8) & 0xFF);
			result[offset + 7] = (byte) (refresh & 0xFF);
			result[offset + 8] = (byte) ((retry >> 24) & 0xFF);
			result[offset + 9] = (byte) ((retry >> 16) & 0xFF);
			result[offset + 10] = (byte) ((retry >> 8) & 0xFF);
			result[offset + 11] = (byte) (retry & 0xFF);
			result[offset + 12] = (byte) ((expire >> 24) & 0xFF);
			result[offset + 13] = (byte) ((expire >> 16) & 0xFF);
			result[offset + 14] = (byte) ((expire >> 8) & 0xFF);
			result[offset + 15] = (byte) (expire & 0xFF);
			result[offset + 16] = (byte) ((minttl >> 24) & 0xFF);
			result[offset + 17] = (byte) ((minttl >> 16) & 0xFF);
			result[offset + 18] = (byte) ((minttl >> 8) & 0xFF);
			result[offset + 19] = (byte) (minttl & 0xFF);
			
			return result;
		}

		@Override
		public short type() {
			return TYPE_SOA;
		}

		@Override
		public short cls() {
			return CLASS_IN;
		}

		@Override
		public IPAddress ip() {
			return null;
		}

		@Override
		public String toString() {
			return String.format("Response[name=%s, ttl=%d, type=%s, class=%s, ns=%s, email=%s, "
					+ "serial=%s, refresh=%d, retry=%d, expire=%d, minttl=%d]", 
					name.toString(), 
					ttl(), typeToString(type()), classToString(cls()),
					ns.toString(), email.asEmail(),
					Integer.toUnsignedLong(serial), 
					refresh, retry, expire, minttl);
		}
	}
	
	public record ResponseName(DomainName name, DomainName rname, short type, short cls, int ttl) implements Response {

		@Override
		public String toString() {
			return String.format("Response[name=%s, ttl=%d, type=%s, class=%s, rname=%s]", 
					name.toString(), ttl,
					typeToString(type), classToString(cls),
					rname.toString());
		}

		@Override
		public IPAddress ip() {
			return null;
		}

		@Override
		public int rdlength() {
			return rname.toBytes().length;
		}

		@Override
		public byte[] rdata() {
			return rname.toBytes();
		}

	}

	public DNSMessage(Question question) {
		
		this.id = (short) (Math.random() * 0xFFFF);
		this.flags = 0x0100; // standard query
		this.numQuest = 1;
		this.numAns = 0;
		this.numAuth = 0;
		this.numAdd = 0;
		this.questions = new Question[] { question };
		this.answers = new Response[0];
		this.authorities = new Response[0];
		this.additionals = new Response[0];
	}

	public DNSMessage(Question question, Response answer, short id, boolean authorative) {
		this.id = id;
		this.flags = (short) 0x8180; // standard query response, no error
		if(authorative) {
			this.flags |= 0x0400; // set authorative bit
		}

		this.numQuest = 1;
		this.numAns = 1;
		this.numAuth = 0;
		this.numAdd = 0;
		this.questions = new Question[] { question };
		this.answers = new Response[] { answer };
		this.authorities = new Response[0];
		this.additionals = new Response[0];
	}

	public DNSMessage(Question question, Response answer, short flags, short id) {
		this.id = id;
		this.flags = flags; // standard query response, no error
		this.numQuest = 1;
		this.numAns = 1;
		this.numAuth = 0;
		this.numAdd = 0;
		this.questions = new Question[] { question };
		this.answers = new Response[] { answer };
		this.authorities = new Response[0];
		this.additionals = new Response[0];
	}

	public DNSMessage(short id, Question question, Response answer, Response add) {
		this.id = id;
		this.flags = (short) 0x8400; // standard query response, authorative, no error


		this.numQuest = 1;
		this.numAns = 1;
		this.numAuth = 0;
		this.numAdd = 1;
		this.questions = new Question[] { question };
		this.answers = new Response[] { answer };
		this.authorities = new Response[0];
		this.additionals = new Response[] { add };
	}

	public DNSMessage(Question question, Response auth, Response add, short id, boolean authorative) {
		this.id = id;
		this.flags = (short) 0x8000; // standard query response, no error
		if(authorative) {
			this.flags |= 0x0400; // set authorative bit
		}
		this.numQuest = 1;
		this.numAns = 0;
		this.numAuth = 1;
		this.numAdd = 1;
		this.questions = new Question[] { question };
		this.answers = new Response[0];
		this.authorities = new Response[] { auth };
		this.additionals = new Response[] { add };
	}

	private DNSMessage() {
	}

	public DNSMessage(short id, Question question, Response answer, Response auth, Response add) {
		this.id = id;
		this.flags = (short) 0x8400; // standard query response, authorative, no error
//		if(authorative) {
//			this.flags |= 0x0400; // set authorative bit
//		}
		this.numQuest = 1;
		this.numAns = 1;
		this.numAuth = 1;
		this.numAdd = 1;
		this.questions = new Question[] { question };
		this.answers = new Response[] { answer };;
		this.authorities = new Response[] { auth };
		this.additionals = new Response[] { add };
	}

	public DNSMessage(short id, Question question, short rcode, ResponseSOA soa) {

		this.id = id;
		this.flags = (short) (0x8400 | rcode); // standard query response, no error
		this.numQuest = 1;
		this.numAns = 0;
		this.numAuth = 1;
		this.numAdd = 0;
		this.questions = new Question[] { question };
		this.answers = new Response[0];
		this.authorities = new Response[] { soa };
		this.additionals = new Response[0];
	}

	@Override
	public byte[] getBytes() {
		byte[][] questBytes = new byte[questions.length][];
		byte[][] ansBytes = new byte[answers.length][];
		byte[][] authBytes = new byte[authorities.length][];
		byte[][] addBytes = new byte[additionals.length][];
		int totalLength = 12; // header length
		for (int i = 0; i < questions.length; i++) {
			questBytes[i] = questions[i].toBytes();
			totalLength += questBytes[i].length;
		}
		for (int i = 0; i < answers.length; i++) {
			ansBytes[i] = answers[i].toBytes();
			totalLength += ansBytes[i].length;
		}
		for (int i = 0; i < authorities.length; i++) {
			authBytes[i] = authorities[i].toBytes();
			totalLength += authBytes[i].length;
		}
		for (int i = 0; i < additionals.length; i++) {
			addBytes[i] = additionals[i].toBytes();
			totalLength += addBytes[i].length;
		}
		byte[] result = new byte[totalLength];
		result[0] = (byte) ((id >> 8) & 0xFF);
		result[1] = (byte) (id & 0xFF);
		result[2] = (byte) ((flags >> 8) & 0xFF);
		result[3] = (byte) (flags & 0xFF);
		result[4] = (byte) ((numQuest >> 8) & 0xFF);
		result[5] = (byte) (numQuest & 0xFF);
		result[6] = (byte) ((numAns >> 8) & 0xFF);
		result[7] = (byte) (numAns & 0xFF);
		result[8] = (byte) ((numAuth >> 8) & 0xFF);
		result[9] = (byte) (numAuth & 0xFF);
		result[10] = (byte) ((numAdd >> 8) & 0xFF);
		result[11] = (byte) (numAdd & 0xFF);
		int offset = 12;
		for (int i = 0; i < questions.length; i++) {
			System.arraycopy(questBytes[i], 0, result, offset, questBytes[i].length);
			offset += questBytes[i].length;
		}
		for (int i = 0; i < answers.length; i++) {
			System.arraycopy(ansBytes[i], 0, result, offset, ansBytes[i].length);
			offset += ansBytes[i].length;
		}
		for (int i = 0; i < authorities.length; i++) {
			System.arraycopy(authBytes[i], 0, result, offset, authBytes[i].length);
			offset += authBytes[i].length;
		}
		for (int i = 0; i < additionals.length; i++) {
			System.arraycopy(addBytes[i], 0, result, offset, addBytes[i].length);
			offset += addBytes[i].length;
		}
		return result;
	}


	@Override
	public byte[] getContents() {
		return new byte[0];
	}


	@Override
	public boolean isValid() {
		return true;
	}


	@Override
	public String toHeaderString() {
		return String.format("DNSMessage[id=%d, flags=0x%04X, numQuest=%d, numAns=%d, numAuth=%d, numAdd=%d]", 
				Short.toUnsignedInt(id), flags, numQuest, numAns, numAuth, numAdd);
	}

	@Override
	public String toString() {
		StringBuilder sb = new StringBuilder();
		sb.append(toHeaderString()).append("\n");
		for (Question question : questions) {
			sb.append("  ").append(question.toString()).append("\n");
		}
		for (Response answer : answers) {
			sb.append("  ").append(answer.toString()).append("\n");
		}
		for (Response authority : authorities) {
			sb.append("  ").append(authority.toString()).append("\n");
		}
		for (Response additional : additionals) {
			sb.append("  ").append(additional.toString()).append("\n");
		}
		return sb.toString();
	}
	
	public static String typeToString(short type) {
		return switch (type) {
			case TYPE_A -> "A";
			case TYPE_NS -> "NS";
			case TYPE_CNAME -> "CNAME";
			case TYPE_SOA -> "SOA";
			default -> "UNKNOWN";
		};
	}
	
	private static String classToString(short cls2) {
		return cls2 == CLASS_IN ? "IN" : "UNKNOWN";
	}

	public short getId() {
		return id;
	}
	
	public boolean isResponse() {
		return (flags & 0x8000) != 0;
	}
	
	public byte getOpcode() {
		return (byte) ((flags >> 11) & 0x0F);
	}
	
	public boolean isAuthoritative() {
		return (flags & 0x0400) != 0;
	}
	
	public boolean isTruncated() {
		return (flags & 0x0200) != 0;
	}
	
	public boolean isRecursionDesired() {
		return (flags & 0x0100) != 0;
	}
	
	public boolean isRecursionAvailable() {
		return (flags & 0x0080) != 0;
	}
	
	public boolean isAuthenticatedData() {
		return (flags & 0x0020) != 0;
	}
	
	public boolean isCheckingDisabled() {
		return (flags & 0x0010) != 0;
	}
	
	public short getResponseCode() {
		return (short) (flags & 0x000F);
	}
	
	public short getNumQuestions() {
		return numQuest;
	}
	
	public short getNumAnswers() {
		return numAns;
	}
	
	public short getNumAuthorities() {
		return numAuth;
	}
	
	public short getNumAdditionals() {
		return numAdd;
	}

	public short getFlags() {
		return flags;
	}

	public Question getQuestion(int i) {
		if (i < 0 || i >= questions.length) {
			return null;
		}
		return questions[i];
	}

	public static DNSMessage fromBytes(ProtocolDevice device, byte[] actualBytes) {
		var msg = new DNSMessage();
		msg.id = (short) (((actualBytes[0] & 0xFF) << 8) | (actualBytes[1] & 0xFF));
		msg.flags = (short) (((actualBytes[2] & 0xFF) << 8) | (actualBytes[3] & 0xFF));
		msg.numQuest = (short) (((actualBytes[4] & 0xFF) << 8) | (actualBytes[5] & 0xFF));
		msg.numAns = (short) (((actualBytes[6] & 0xFF) << 8) | (actualBytes[7] & 0xFF));
		msg.numAuth = (short) (((actualBytes[8] & 0xFF) << 8) | (actualBytes[9] & 0xFF));
		msg.numAdd = (short) (((actualBytes[10] & 0xFF) << 8) | (actualBytes[11] & 0xFF));
		
		msg.questions = new Question[msg.numQuest];
		int offset = 12;
		for (int i = 0; i < msg.numQuest; i++) {
			DomainName domain = DomainName.fromBytes(device, actualBytes, offset);
			if (domain == null) {
				return null;
			}
			offset += domain.toBytes().length;
			short type = (short) (((actualBytes[offset] & 0xFF) << 8) | (actualBytes[offset + 1] & 0xFF));
			offset += 2;
			short cls = (short) (((actualBytes[offset] & 0xFF) << 8) | (actualBytes[offset + 1] & 0xFF));
			offset += 2;
			msg.questions[i] = new Question(domain, type, cls);
		}
		
		msg.answers = new Response[msg.numAns];
		for (int i = 0; i < msg.numAns; i++) {
			DomainName domain = DomainName.fromBytes(device, actualBytes, offset);
			if (domain == null) {
				return null;
			}
			offset += domain.toBytes().length;
			short type = (short) (((actualBytes[offset] & 0xFF) << 8) | (actualBytes[offset + 1] & 0xFF));
			offset += 2;
			short cls = (short) (((actualBytes[offset] & 0xFF) << 8) | (actualBytes[offset + 1] & 0xFF));
			offset += 2;
			int ttl = ((actualBytes[offset] & 0xFF) << 24) | ((actualBytes[offset + 1] & 0xFF) << 16)
					| ((actualBytes[offset + 2] & 0xFF) << 8) | (actualBytes[offset + 3] & 0xFF);
			offset += 4;
			int rdlength = ((actualBytes[offset] & 0xFF) << 8) | (actualBytes[offset + 1] & 0xFF);
			offset += 2;
			byte[] rdata = new byte[rdlength];
			System.arraycopy(actualBytes, offset, rdata, 0, rdlength);
			offset += rdlength;
			if( type == TYPE_A) {
				IPAddress ip = new IPAddress(rdata);
				msg.answers[i] = new ResponseIP(domain, ip, type, cls, ttl);
			} else if (type == TYPE_NS) {
				DomainName ns = DomainName.fromBytes(device, rdata, 0);
				msg.answers[i] = new ResponseName(domain, ns, type, cls, ttl);
			} else if (type == TYPE_CNAME) {
				DomainName ns = DomainName.fromBytes(device, rdata, 0);
				msg.answers[i] = new ResponseName(domain, ns, type, cls, ttl);
			} else if (type == TYPE_SOA) {
				DomainName ns = DomainName.fromBytes(device, rdata, 0);
				int offset2 = ns.toBytes().length;
				DomainName email = DomainName.fromBytes(device, rdata, offset2);
				offset2 += email.toBytes().length;
				int serial = ((rdata[offset2] & 0xFF) << 24) | ((rdata[offset2 + 1] & 0xFF) << 16)
						| ((rdata[offset2 + 2] & 0xFF) << 8) | (rdata[offset2 + 3] & 0xFF);
				offset2 += 4;
				int refresh = ((rdata[offset2] & 0xFF) << 24) | ((rdata[offset2 + 1] & 0xFF) << 16)
						| ((rdata[offset2 + 2] & 0xFF) << 8) | (rdata[offset2 + 3] & 0xFF);
				offset2 += 4;
				int retry = ((rdata[offset2] & 0xFF) << 24) | ((rdata[offset2 + 1] & 0xFF) << 16)
						| ((rdata[offset2 + 2] & 0xFF) << 8) | (rdata[offset2 + 3] & 0xFF);
				offset2 += 4;
				int expire = ((rdata[offset2] & 0xFF) << 24) | ((rdata[offset2 + 1] & 0xFF) << 16)
						| ((rdata[offset2 + 2] & 0xFF) << 8) | (rdata[offset2 + 3] & 0xFF);
				offset2 += 4;
				int minttl = ((rdata[offset2] & 0xFF) << 24) | ((rdata[offset2 + 1] & 0xFF) << 16)
						| ((rdata[offset2 + 2] & 0xFF) << 8) | (rdata[offset2 + 3] & 0xFF);
				
				msg.answers[i] = new ResponseSOA(domain, ttl, ns, email, serial, refresh, retry, expire, minttl);
			}
		}
		
		msg.authorities = new Response[msg.numAuth];
		for (int i = 0; i < msg.numAuth; i++) {
			DomainName domain = DomainName.fromBytes(device, actualBytes, offset);
			if (domain == null) {
				return null;
			}
			offset += domain.toBytes().length;
			short type = (short) (((actualBytes[offset] & 0xFF) << 8) | (actualBytes[offset + 1] & 0xFF));
			offset += 2;
			short cls = (short) (((actualBytes[offset] & 0xFF) << 8) | (actualBytes[offset + 1] & 0xFF));
			offset += 2;
			int ttl = ((actualBytes[offset] & 0xFF) << 24) | ((actualBytes[offset + 1] & 0xFF) << 16)
					| ((actualBytes[offset + 2] & 0xFF) << 8) | (actualBytes[offset + 3] & 0xFF);
			offset += 4;
			int rdlength = ((actualBytes[offset] & 0xFF) << 8) | (actualBytes[offset + 1] & 0xFF);
			offset += 2;
			byte[] rdata = new byte[rdlength];
			System.arraycopy(actualBytes, offset, rdata, 0, rdlength);
			offset += rdlength;
			if( type == TYPE_NS) {
				DomainName ns = DomainName.fromBytes(device, rdata, 0);
				msg.authorities[i] = new ResponseName(domain, ns, type, cls, ttl);
			}
		}
		
		msg.additionals = new Response[msg.numAdd];
		for (int i = 0; i < msg.numAdd; i++) {
			DomainName domain = DomainName.fromBytes(device, actualBytes, offset);
			if (domain == null) {
				return null;
			}
			offset += domain.toBytes().length;
			short type = (short) (((actualBytes[offset] & 0xFF) << 8) | (actualBytes[offset + 1] & 0xFF));
			offset += 2;
			short cls = (short) (((actualBytes[offset] & 0xFF) << 8) | (actualBytes[offset + 1] & 0xFF));
			offset += 2;
			int ttl = ((actualBytes[offset] & 0xFF) << 24) | ((actualBytes[offset + 1] & 0xFF) << 16)
					| ((actualBytes[offset + 2] & 0xFF) << 8) | (actualBytes[offset + 3] & 0xFF);
			offset += 4;
			int rdlength = ((actualBytes[offset] & 0xFF) << 8) | (actualBytes[offset + 1] & 0xFF);
			offset += 2;
			byte[] rdata = new byte[rdlength];
			System.arraycopy(actualBytes, offset, rdata, 0, rdlength);
			offset += rdlength;
			if( type == TYPE_A) {
				IPAddress ip = new IPAddress(rdata);
				msg.additionals[i] = new ResponseIP(domain, ip, type, cls, ttl);
			} else if (type == TYPE_NS) {
				DomainName ns = DomainName.fromBytes(device, rdata, 0);
				msg.additionals[i] = new ResponseName(domain, ns, type, cls, ttl);
			}
		}

		return msg;
	}



	public List<Question> getQuestions() {
		return Arrays.asList(questions);
	}


	
	public static DNSMessage createAQuery(ProtocolDevice device, String name) {
		DomainName domain = DomainName.fromString(device, name);
		Question question = new Question(domain, TYPE_A, CLASS_IN);
		return new DNSMessage(question);
	}

	public static DNSMessage createAQuery(ProtocolDevice device, short type, String name) {
		DomainName domain = DomainName.fromString(device, name);
		Question question = new Question(domain, type, CLASS_IN);
		return new DNSMessage(question);
	}
	
	public static DNSMessage createAResponse(ProtocolDevice device, DomainName dname, IPAddress ip,int id, boolean authorative) {
		Question question = new Question(dname, TYPE_A, CLASS_IN);
		Response answer = new ResponseIP(dname, ip, TYPE_A, CLASS_IN, 3600);
		
		return new DNSMessage(question, answer, (short) id, authorative);
	}

	public static DNSMessage createNSResponse(ProtocolDevice device, DomainName qname, DomainName rname, 
			DomainName nameServer, IPAddress ip,int id, int ttl, boolean authorative) {
		Question question = new Question(qname, TYPE_NS, CLASS_IN);
		Response auth = new ResponseName(rname, nameServer, TYPE_NS, CLASS_IN, ttl);
		Response add = new ResponseIP(nameServer, ip, TYPE_A, CLASS_IN, ttl);
		
		return new DNSMessage(question, auth, add, (short) id, authorative);
	}

	public static DNSMessage createCnameResponse(ProtocolDevice device, short id, DomainName dname, short qtype, 
			DomainName cname, int ttl) {
		Question question = new Question(dname, qtype, CLASS_IN);
		Response answer = new ResponseName(dname, cname, TYPE_CNAME, CLASS_IN, ttl);
		
		return new DNSMessage(question, answer, (short) 0x8400, (short) id);
	}

	public static DNSMessage createSOAResponse(ProtocolDevice pc, DomainName dname, short id, 
			int ttl, 
			DomainName ns, IPAddress nsip, int nsttl, 
			DomainName email,
			int serial, int refresh, int retry, int expire, int minttl) {

		Question question = new Question(dname, TYPE_SOA, CLASS_IN);
		Response answer = new ResponseSOA(dname, ttl, ns, email, serial, refresh, retry, expire, minttl);
		Response aut = new ResponseName(dname, ns, TYPE_NS, CLASS_IN, nsttl);
		Response add = new ResponseIP(ns, nsip, TYPE_A, CLASS_IN, nsttl);
		
		return new DNSMessage(id, question, answer, aut, add);
	}

	public static DNSMessage createErrorResponse(ProtocolDevice device, short id, Question question, short rcode, ResponseSOA soa) {
		return new DNSMessage(id, question, rcode, soa);
	}
	
	public Response getAnswer(int i) {
		return (i < 0 || i >= answers.length) ? null : answers[i];
	}

	public List<Response> getAnswers() {
		return Arrays.asList(answers);
	}

	public Response getAuthority(int i) {
		return (i < 0 || i >= authorities.length) ? null : authorities[i];
	}

	public List<Response> getAuthorities() {
		return Arrays.asList(authorities);
	}
	
	public Response getAdditional(int i) {
		return (i < 0 || i >= additionals.length) ? null : additionals[i];
	}
	
	public List<Response> getAdditionals() {
		return Arrays.asList(additionals);
	}
}
