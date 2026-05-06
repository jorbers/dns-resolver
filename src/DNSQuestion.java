/*
 * QNAME - domain name at byte[12] in message (after header), 00 at the end 
 * QTYPE - 2 bytes, type of query after 00 at end of domain
 * QCLASS - 2 bytes, class of query (usually 0x0001 for IN)
 */

/*
 * 
                                    1  1  1  1  1  1
      0  1  2  3  4  5  6  7  8  9  0  1  2  3  4  5
    +--+--+--+--+--+--+--+--+--+--+--+--+--+--+--+--+
    |                                               |
    /                     QNAME                     /
    /                                               /
    +--+--+--+--+--+--+--+--+--+--+--+--+--+--+--+--+
    |                     QTYPE                     |
    +--+--+--+--+--+--+--+--+--+--+--+--+--+--+--+--+
    |                     QCLASS                    |
    +--+--+--+--+--+--+--+--+--+--+--+--+--+--+--+--+
 */

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInput;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;

public class DNSQuestion {
    int qType;
    int qClass;
    String[] qName;

    public DNSQuestion(String[] qName, int qType, int qClass) {
        this.qName = qName;
        this.qType = qType;
        this.qClass = qClass;
    }

    public int getQType() { return qType; }
    public int getQClass() { return qClass; }
    public String getQName() { return String.join(".", qName); }

    /*
     * read a question from the input stream. Due to compression, you may have to ask the 
     * DNSMessage containing this question to read some of the fields.
     */
    public static DNSQuestion decodeQuestion(DataInputStream in, DNSMessage request) throws IOException {
        // Read domain name (QNAME)
        String[] domainNameLabels = request.readDomainName(in);
        
        // Read in and store type of query -> next 2 bytes
        int qType = in.readUnsignedShort(); 

        // Read in and store class of query -> next 2 bytes
        int qClass = in.readUnsignedShort();
        
        return new DNSQuestion(domainNameLabels, qType, qClass);
    }


    /*
     * Write the question bytes which will be sent to the client. 
     * The hash map is used for us to compress the message (uses writeDomainName) from DNSMessage class
     */
    public void writeBytes(ByteArrayOutputStream baos, HashMap<String,Integer> domainNameLocations) throws IOException {
        // Write out domain name 
        DNSMessage.writeDomainName (baos, domainNameLocations, qName);

        // Write qType (2 bytes)
        baos.write( (qType >> 8) & 0xFF ); 
        baos.write(qType & 0xFF); 

        // Write qClass (2 bytes)
        baos.write( (qClass >> 8) & 0xFF );
        baos.write(qClass & 0xFF);
    }
    
    
    /*
     * Let your IDE generate these. They're needed to use a question as a HashMap key, 
     * and to get a human readable string.
     */

    @Override
    public String toString() {
        return "DNSQuestion { qName=" + String.join(".", qName) +
            ", qType=" + qType + ", qClass=" + qClass + " }";
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (!(obj instanceof DNSQuestion)) return false;
        
        DNSQuestion other = (DNSQuestion) obj;
        
        if (this.qType != other.qType || this.qClass != other.qClass)
            return false;
        if (this.qName == null || other.qName == null)
            return (this.qName == other.qName);
        if (this.qName.length != other.qName.length)
            return false;
        for (int i = 0; i < this.qName.length; i++) {
            if (!this.qName[i].equals(other.qName[i]))
                return false;
        }
        return true;
    }

    @Override
    public int hashCode() {
        int result = 17;
        if (qName != null) {
            for (String label : qName) {
                result = 31 * result + (label != null ? label.hashCode() : 0);
            }
        }
        result = 31 * result + qType;
        result = 31 * result + qClass;
        return result;
    }

    
}
