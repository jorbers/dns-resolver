import org.junit.Test;
import static org.junit.Assert.*;

import java.io.ByteArrayInputStream;
import java.io.IOException;

/**
 * Tests the SERVFAIL response path in DNSMessage.
 *
 * DNSRequestHandler delegates to DNSMessage.buildServfailResponse() when
 * upstream forwarding fails or returns no answers.  These tests verify that
 * the factory produces a well-formed response with:
 *   - QR=1  (this is a response)
 *   - RCODE=2  (SERVFAIL, RFC 1035 §4.1.1)
 *   - ANCOUNT=0  (no answers)
 *   - the original transaction ID echoed back
 */
public class DNSServfailTest {

    /** Minimal 12-byte DNS query packet with ID=0xABCD, RD=1, QDCOUNT=0. */
    private static DNSMessage minimalRequest() throws IOException {
        byte[] bytes = {
            (byte)0xAB, (byte)0xCD,  // ID
            0x01, 0x00,              // Flags: RD=1
            0x00, 0x00,              // QDCOUNT: 0
            0x00, 0x00,              // ANCOUNT: 0
            0x00, 0x00,              // NSCOUNT: 0
            0x00, 0x00               // ARCOUNT: 0
        };
        DNSHeader header = DNSHeader.decodeHeader(new ByteArrayInputStream(bytes));
        return new DNSMessage(bytes, header);
    }

    @Test
    public void testServfailHasQRBitSet() throws IOException {
        DNSMessage servfail = DNSMessage.buildServfailResponse(minimalRequest());
        assertEquals("SERVFAIL response must have QR=1 (response bit)", 1, servfail.getHeader().getQR());
    }

    @Test
    public void testServfailHasRcode2() throws IOException {
        DNSMessage servfail = DNSMessage.buildServfailResponse(minimalRequest());
        int rcode = servfail.getHeader().getIntFlags() & 0x000F;
        assertEquals("SERVFAIL response must carry RCODE=2", 2, rcode);
    }

    @Test
    public void testServfailEchoesTransactionId() throws IOException {
        DNSMessage servfail = DNSMessage.buildServfailResponse(minimalRequest());
        assertEquals("SERVFAIL response must echo the request transaction ID",
                     0xABCD, servfail.getHeader().getID());
    }

    @Test
    public void testServfailHasZeroAnswers() throws IOException {
        DNSMessage servfail = DNSMessage.buildServfailResponse(minimalRequest());
        assertEquals("SERVFAIL response must carry ANCOUNT=0", 0, servfail.getHeader().getANcount());
    }

    @Test
    public void testServfailSerializesWithoutException() throws IOException {
        // toBytes() must not throw; the result must be non-empty.
        byte[] bytes = DNSMessage.buildServfailResponse(minimalRequest()).toBytes();
        assertNotNull("SERVFAIL response must serialize to a non-null byte array", bytes);
        assertTrue("SERVFAIL response byte array must be non-empty", bytes.length > 0);
    }
}
