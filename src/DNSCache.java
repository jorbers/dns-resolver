import java.util.HashMap;

public class DNSCache {
    private static DNSCache instance;
    // Store FIRST answer (for any question) in cache 
    private HashMap<DNSQuestion, DNSRecord> cache; 

    private DNSCache() {
        cache = new HashMap<>();
    }

    public static DNSCache getCache() {
        if (instance == null) {
            instance = new DNSCache();
        }
        return instance;
    }
    
    // Methods:
    public DNSRecord lookup(DNSQuestion question) {
        DNSRecord record = cache.get(question);
        if (record != null && record.isExpired()) {
            cache.remove(question);
            return null;
        }
        return record;
    }

    public void insert(DNSQuestion question, DNSRecord answer) {
        if (answer != null) {
            cache.put(question, answer);
        }
    }


}
