import org.junit.Test;
import static org.junit.Assert.*;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.HashMap;

/**
 * Tests the domain-name encoding/decoding pipeline in DNSMessage.
 *
 * writeDomainName() encodes labels with length prefixes and a null terminator.
 * readDomainName() decodes the same format back to a String[].
 * Verifying round-trip symmetry confirms that the wire-format serialisation
 * used for every question and answer record is correct.
 */
public class DNSMessageTest {

    // --- joinDomainName ---

    @Test
    public void testJoinDomainNameBasic() {
        String[] pieces = {"example", "com"};
        assertEquals("example.com", DNSMessage.joinDomainName(pieces));
    }

    @Test
    public void testJoinDomainNameSingleLabel() {
        String[] pieces = {"localhost"};
        assertEquals("localhost", DNSMessage.joinDomainName(pieces));
    }

    @Test
    public void testJoinDomainNameEmptyArray() {
        assertEquals("", DNSMessage.joinDomainName(new String[0]));
    }

    // --- writeDomainName + readDomainName round-trip ---

    /**
     * Encodes a domain into a ByteArrayOutputStream via writeDomainName(),
     * then decodes it back via readDomainName() on the same bytes.
     * The round-trip must reproduce the original label array.
     */
    @Test
    public void testWriteReadDomainNameRoundTrip() throws IOException {
        String[] original = {"example", "com"};

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        HashMap<String, Integer> locations = new HashMap<>();
        DNSMessage.writeDomainName(baos, locations, original);

        // The encoded bytes should be: 7 'e''x''a''m''p''l''e'  3 'c''o''m'  0
        byte[] encoded = baos.toByteArray();
        assertEquals("Terminating null byte must be present", 0, encoded[encoded.length - 1]);

        // Decode using a minimal DNSMessage wrapper (completeMessage = encoded bytes).
        DNSHeader dummyHeader = new DNSHeader(new byte[12]);
        DNSMessage msg = new DNSMessage(encoded, dummyHeader);

        ByteArrayInputStream bais = new ByteArrayInputStream(encoded);
        String[] decoded = msg.readDomainName(bais);

        assertArrayEquals("Round-tripped labels must match the originals", original, decoded);
    }

    @Test
    public void testWriteReadSubdomainRoundTrip() throws IOException {
        String[] original = {"mail", "google", "com"};

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        DNSMessage.writeDomainName(baos, new HashMap<>(), original);

        byte[] encoded = baos.toByteArray();

        DNSHeader dummyHeader = new DNSHeader(new byte[12]);
        DNSMessage msg = new DNSMessage(encoded, dummyHeader);

        String[] decoded = msg.readDomainName(new ByteArrayInputStream(encoded));
        assertArrayEquals("Three-label domain round-trip must be lossless", original, decoded);
    }

    // --- Compression pointer deduplication ---

    @Test
    public void testSecondWriteProducesPointer() throws IOException {
        String[] domain = {"example", "com"};
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        HashMap<String, Integer> locations = new HashMap<>();

        // First write: stores the full encoding and records offset 0.
        DNSMessage.writeDomainName(baos, locations, domain);
        int sizeAfterFirst = baos.size();

        // Second write: should emit a 2-byte pointer instead of re-encoding.
        DNSMessage.writeDomainName(baos, locations, domain);
        int secondWriteSize = baos.size() - sizeAfterFirst;

        assertEquals("A repeated domain name must be encoded as a 2-byte compression pointer", 2, secondWriteSize);
    }
}
