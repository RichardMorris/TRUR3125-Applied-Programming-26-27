package org.singsurf.jns3;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.singsurf.jns3.application_layer.dns.DNSMessage;
import org.singsurf.jns3.application_layer.dns.DNSVisibilityHelper;
import org.singsurf.jns3.hardware.DeviceFactory;
import org.singsurf.jns3.hardware.PC;

class TestJns3Utils {

	DNSMessage query;

	@BeforeEach
	void setUp() throws Exception {
		var helper = new DNSVisibilityHelper();
		String domainStr = "en.wikipedia.org";
		PC pc = DeviceFactory.getInstance().createPC("PC1");
		query = helper.createQuery(pc.getDNSProtocol(),DNSMessage.TYPE_A, domainStr);
	}

	@Test
	void testOdc() {
		var dump = Jns3Utils.odc(query.getBytes());
		System.out.println(dump);
		
		var b0 = Jns3Utils.bytesToASCIIorHex((byte) (query.getId() >> 8));
		var b1 = Jns3Utils.bytesToASCIIorHex((byte) (query.getId() & 0xFF));
				
		var expected = "0000: " + b0 + b1 + "01 00 00 01 00 00 00 00 00 00 02 e  n  09 \n"
				+ "0010: w  i  k  i  p  e  d  i  a  03 o  r  g  00 00 01 \n"
				+ "0020: 00 01 \n";
		assertEquals(expected, dump);
	}

	@Test
	void testOdx() {
		var dump = Jns3Utils.odx(query.getBytes());
		System.out.println(dump);
		
		var b0 = String.format("%02X ",(byte) (query.getId() >> 8));
		var b1 = String.format("%02X ",(byte) (query.getId() & 0xFF));

		
		var expected = "0000: " + b0 + b1 + "01 00 00 01 00 00 00 00 00 00 02 65 6E 09 \n"
				+ "0010: 77 69 6B 69 70 65 64 69 61 03 6F 72 67 00 00 01 \n"
				+ "0020: 00 01 \n";
		assertEquals(expected, dump);
	}

	@Test
	void testOdxc() {
		var dump = Jns3Utils.odxc(query.getBytes());
		System.out.println(dump);
		
		var b0 = String.format("%02X ",(byte) (query.getId() >> 8));
		var b1 = String.format("%02X ",(byte) (query.getId() & 0xFF));

		var c0 = Jns3Utils.bytesToASCIIorDot((byte) (query.getId() >> 8));
		var c1 = Jns3Utils.bytesToASCIIorDot((byte) (query.getId() & 0xFF));

		var expected = "0000: " + b0 + b1 + "01 00 00 01 00 00 00 00 00 00 02 65 6E 09  "+c0+c1+"...........en.\n"
				+ "0010: 77 69 6B 69 70 65 64 69 61 03 6F 72 67 00 00 01  wikipedia.org...\n"
				+ "0020: 00 01                                            ..\n";
		assertEquals(expected, dump);
	}


}
