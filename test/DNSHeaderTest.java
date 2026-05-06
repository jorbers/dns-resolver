import org.junit.Before;
import org.junit.After;
import org.junit.Test;
import static org.junit.Assert.*;
import java.io.ByteArrayInputStream;

public class DNSHeaderTest {
    private ByteArrayInputStream bais;

    @Before
    public void setUp() {
        byte[] headerBytes = {
            0x12, 0x34, // ID: 0x1234
            0x01, 0x00, // Flags: 0x0100
            0x00, 0x01, // QDCOUNT: 1
            0x00, 0x00, // ANCOUNT: 0
            0x00, 0x00, // NSCOUNT: 0
            0x00, 0x00  // ARCOUNT: 0
        };
        bais = new ByteArrayInputStream(headerBytes);
    }

    @After
    public void tearDown() {
        bais = null; 
    }

    @Test
    public void testDecodeHeader() throws Exception {
        DNSHeader header = DNSHeader.decodeHeader(bais);

        assertEquals(0x1234, header.getID());
        assertEquals(0x0100, header.getIntFlags());
        assertEquals(1, header.getQDcount());
        assertEquals(0, header.getANcount());
    }

    @Test
    public void testBuildHeaderForResponse() throws Exception {
        // Build request using the package-private DNSMessage(byte[], DNSHeader) constructor.
        // This avoids decodeMessage's unconditional answers[0] parse on an incomplete buffer.
        byte[] requestBytes = {
            0x12, 0x34,  // ID: 0x1234
            0x01, 0x00,  // Flags: RD=1
            0x00, 0x00,  // QDCOUNT: 0
            0x00, 0x00,  // ANCOUNT: 0
            0x00, 0x00,  // NSCOUNT: 0
            0x00, 0x00   // ARCOUNT: 0
        };
        DNSHeader requestHeader = DNSHeader.decodeHeader(new ByteArrayInputStream(requestBytes));
        DNSMessage request = new DNSMessage(requestBytes, requestHeader);

        byte[] responseBytes = new byte[12];
        DNSHeader responseHeader = DNSHeader.decodeHeader(new ByteArrayInputStream(responseBytes));
        DNSMessage response = new DNSMessage(responseBytes, responseHeader);

        DNSHeader built = DNSHeader.buildHeaderForResponse(request, response);

        assertNotNull(built);
        assertEquals("QR bit must be set in response", 1, built.getQR());
        assertEquals("Response must echo request ID", 0x1234, built.getID());
    }
}
