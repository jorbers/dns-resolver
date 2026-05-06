import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;

/**
 * Tests DNSCache insert, lookup (hit), and TTL expiry (miss).
 *
 * DNSCache is a singleton, so each test works with the shared instance
 * and uses distinct question keys to avoid cross-test interference.
 */
public class DNSCacheTest {

    private static final int TYPE_A   = 1;
    private static final int CLASS_IN = 1;

    private DNSCache cache;

    @Before
    public void setUp() {
        cache = DNSCache.getCache();
    }

    // --- Insert + lookup hit ---

    @Test
    public void testInsertAndLookupHit() {
        DNSQuestion question = new DNSQuestion(new String[]{"cache-hit", "test"}, TYPE_A, CLASS_IN);
        // Use a large TTL (3600 s) so the record is not expired on lookup.
        DNSRecord record = new DNSRecord("cache-hit.test", TYPE_A, CLASS_IN,
                                        3600, 4, new byte[]{1, 2, 3, 4});

        cache.insert(question, record);
        DNSRecord found = cache.lookup(question);

        assertNotNull("Cache should return the inserted record on a hit", found);
        assertEquals("Returned record should have the same TTL", 3600, found.ttl);
    }

    // --- Lookup miss (key never inserted) ---

    @Test
    public void testLookupMissForUnknownQuestion() {
        DNSQuestion unknown = new DNSQuestion(new String[]{"not-cached", "test"}, TYPE_A, CLASS_IN);
        assertNull("Cache should return null for a question that was never inserted",
                   cache.lookup(unknown));
    }

    // --- Insert null record is a no-op ---

    @Test
    public void testInsertNullRecordIsIgnored() {
        DNSQuestion question = new DNSQuestion(new String[]{"null-record", "test"}, TYPE_A, CLASS_IN);
        cache.insert(question, null);   // must not throw
        assertNull("Inserting null should leave no entry in the cache",
                   cache.lookup(question));
    }

    // --- TTL expiry ---

    @Test
    public void testExpiredRecordTreatedAsMiss() {
        DNSQuestion question = new DNSQuestion(new String[]{"expired", "test"}, TYPE_A, CLASS_IN);
        // TTL = 0 s — the record is expired the instant it is created.
        DNSRecord expired = new DNSRecord("expired.test", TYPE_A, CLASS_IN,
                                         0, 4, new byte[]{127, 0, 0, 1});

        cache.insert(question, expired);

        // No sleep needed: TTL 0 means elapsedSeconds (>=0) > 0 is false for the very
        // first millisecond, so we pause just long enough for at least one second to elapse.
        try { Thread.sleep(1100); } catch (InterruptedException ignored) {}

        assertNull("A record whose TTL has elapsed should be treated as a cache miss",
                   cache.lookup(question));
    }
}
