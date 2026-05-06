import org.junit.Test;
import static org.junit.Assert.*;

/**
 * Verifies the equals() and hashCode() contracts on DNSQuestion.
 *
 * DNSQuestion is used as a HashMap key in DNSCache, so correct equality
 * semantics are critical: two questions for the same name/type/class must
 * be considered equal and must produce the same hash code.
 */
public class DNSQuestionTest {

    private static final int TYPE_A    = 1;
    private static final int TYPE_AAAA = 28;
    private static final int CLASS_IN  = 1;

    // --- equals() ---

    @Test
    public void testEqualQuestionsAreEqual() {
        DNSQuestion q1 = new DNSQuestion(new String[]{"example", "com"}, TYPE_A, CLASS_IN);
        DNSQuestion q2 = new DNSQuestion(new String[]{"example", "com"}, TYPE_A, CLASS_IN);
        assertEquals("Identical questions must be equal", q1, q2);
    }

    @Test
    public void testReflexiveEquality() {
        DNSQuestion q = new DNSQuestion(new String[]{"google", "com"}, TYPE_A, CLASS_IN);
        assertEquals("A question must equal itself", q, q);
    }

    @Test
    public void testDifferentTypeNotEqual() {
        DNSQuestion a    = new DNSQuestion(new String[]{"example", "com"}, TYPE_A,    CLASS_IN);
        DNSQuestion aaaa = new DNSQuestion(new String[]{"example", "com"}, TYPE_AAAA, CLASS_IN);
        assertNotEquals("Questions differing in QTYPE must not be equal", a, aaaa);
    }

    @Test
    public void testDifferentNameNotEqual() {
        DNSQuestion q1 = new DNSQuestion(new String[]{"example", "com"}, TYPE_A, CLASS_IN);
        DNSQuestion q2 = new DNSQuestion(new String[]{"google",  "com"}, TYPE_A, CLASS_IN);
        assertNotEquals("Questions differing in QNAME must not be equal", q1, q2);
    }

    @Test
    public void testNotEqualToNull() {
        DNSQuestion q = new DNSQuestion(new String[]{"example", "com"}, TYPE_A, CLASS_IN);
        assertNotEquals("A question must not equal null", q, null);
    }

    @Test
    public void testNotEqualToOtherType() {
        DNSQuestion q = new DNSQuestion(new String[]{"example", "com"}, TYPE_A, CLASS_IN);
        assertNotEquals("A question must not equal a non-DNSQuestion object", q, "example.com");
    }

    // --- hashCode() ---

    @Test
    public void testEqualQuestionsHaveSameHashCode() {
        DNSQuestion q1 = new DNSQuestion(new String[]{"example", "com"}, TYPE_A, CLASS_IN);
        DNSQuestion q2 = new DNSQuestion(new String[]{"example", "com"}, TYPE_A, CLASS_IN);
        assertEquals("Equal questions must have equal hash codes", q1.hashCode(), q2.hashCode());
    }

    @Test
    public void testHashCodeIsConsistent() {
        DNSQuestion q = new DNSQuestion(new String[]{"example", "com"}, TYPE_A, CLASS_IN);
        int first = q.hashCode();
        assertEquals("hashCode() must return the same value on repeated calls", first, q.hashCode());
    }

    // --- HashMap round-trip (integration check) ---

    @Test
    public void testUsableAsHashMapKey() {
        java.util.HashMap<DNSQuestion, String> map = new java.util.HashMap<>();
        DNSQuestion key    = new DNSQuestion(new String[]{"example", "com"}, TYPE_A, CLASS_IN);
        DNSQuestion lookup = new DNSQuestion(new String[]{"example", "com"}, TYPE_A, CLASS_IN);

        map.put(key, "hit");
        assertEquals("Equivalent DNSQuestion must retrieve the cached value", "hit", map.get(lookup));
    }
}
