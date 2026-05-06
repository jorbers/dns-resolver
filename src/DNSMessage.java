import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;


/*
 *  +---------------------+
    |        Header       |
    +---------------------+
    |       Question      | the question for the name server
    +---------------------+
    |        Answer       | RRs answering the question
    +---------------------+
    |      Authority      | RRs pointing toward an authority
    +---------------------+
    |      Additional     | RRs holding additional information
    +---------------------+
 */

public class DNSMessage {
    private DNSHeader header;
    private DNSQuestion[] questions;
    private DNSRecord[] answers;
    private byte[] completeMessage;

    public static DNSMessage decodeMessage (byte[] bytes) throws IOException {
        // Convert data in packet buffer into InputStream 
        // UDP is connectionless -> dealing with packets (not ongoing stream)
        InputStream packetBytesStream = new ByteArrayInputStream(bytes);
        
        // Wrap BAIS with DataInputStream to extract bytes more easily (i.e., .readUnsignedShort)
        DataInputStream input = new DataInputStream(packetBytesStream);
        
        // Step thru input stream and decode each piece one at a time 
        DNSHeader header = DNSHeader.decodeHeader(input);       // Decode Header
        
        int numQuestions = header.getQDcount();                 // Extract # of questions
        DNSQuestion[] questions = new DNSQuestion[numQuestions];// Create array of DNSQuestions
        DNSRecord[] answers = new DNSRecord[numQuestions];
        for (int i = 0; i < numQuestions; i++) {
            questions[i] = DNSQuestion.decodeQuestion(input, new DNSMessage(bytes, header));
        }
        answers[0] = DNSRecord.decodeRecord(input, new DNSMessage(bytes, header, questions, answers));
        
        return new DNSMessage(bytes, header, questions, answers);
    }

    public DNSMessage(byte[] messageBytes, DNSHeader header) {
        this.completeMessage = messageBytes;
        this.header = header;
    }

    public String[] readDomainName(InputStream input) throws IOException {
        List<String> domainNamePieces = new ArrayList<>();
        int length;

        while ( (length = input.read() ) != 0 ) {       // If first byte is not 0 (aka represents length of label)
            if ( (length & 0xc0) == 0xc0 ) {     // Found pointer-> 0xc0 = 1100 0000 (first two bits set mean this is not a label)
                int pointerByte = input.read();
                int ptr = ((length & 0x3f) << 8) | (pointerByte & 0xff); // 0x3f -> 0011 1111 (inverse of 0xc0 as mask)
                return readDomainName(ptr);
            } else {
                byte [] labelBytes = input.readNBytes(length);  // Read that many bytes 
                String label = new String (labelBytes);
                domainNamePieces.add(label);                // Add label to array list
            }
        }
        return domainNamePieces.toArray(new String[0]);
    }

        /*
     * Build a response  based on the request and answers you intend to send back 
     */
    public static DNSMessage buildResponse (DNSMessage request, DNSRecord[] answers) {
        DNSMessage response = new DNSMessage();
        response.header = new DNSHeader();
        response.header = DNSHeader.buildHeaderForResponse(request, response);
        response.questions = request.questions;
        response.answers = answers;
        response.header.ANcount = (answers != null ? answers.length : 0);
        response.header.ARcount = 1;
        return response;
    }

    /**
     * Builds a SERVFAIL response (RCODE=2, RFC 1035 §4.1.1) for the given request.
     * Used when upstream forwarding fails or returns no answers.
     * Reuses buildResponse() with no answers, then sets RCODE bits 3-0 to 0x2.
     */
    public static DNSMessage buildServfailResponse(DNSMessage request) {
        DNSMessage response = buildResponse(request, new DNSRecord[0]);
        response.header.flags |= 0x0002; // RCODE = 2 (SERVFAIL)
        return response;
    }

        /*
     * Use for where there is compression and need to know where to find previous mention of domain name
     * Method should make a ByteArrayInputStream and pass it into other readDomainName method
     */
    String[] readDomainName(int firstByte) throws IOException {
        ByteArrayInputStream input = new ByteArrayInputStream(completeMessage, firstByte, completeMessage.length - firstByte);
        return readDomainName(input);
    }

    public DNSMessage(byte[] messageBytes, DNSHeader header, DNSQuestion[] questions, DNSRecord[] answers) {
        this.completeMessage = messageBytes;
        this.header = header;
        this.questions = questions;
        this.answers = answers;
    }

    // Default constructor if building message from scratch (?)
    public DNSMessage() {}

    public DNSHeader getHeader() {
        return this.header;
    }

    public DNSQuestion[] getQuestions() {
        return questions;
    }

    public DNSRecord[] getAnswers() {
        return this.answers;
    }

    /**
     * Writes the Additional Section for EDNS0 (an OPT record) into the provided output stream.
     * For simplicity, this example uses a fixed payload size of 512 bytes.
     */
    public static void writeAdditionalRecords(ByteArrayOutputStream out) throws IOException {
        // Write the OPT record for EDNS0:
        
        // Name: Root 0x00
        out.write(0x00);
        
        // Type: OPT (41 = 0x0029)
        out.write(0x00);
        out.write(0x29);
        
        // Class: UDP payload size, maximum UDP payload 512 = 0x0200
        out.write(0x02);
        out.write(0x00);
        
        //    - Extended RCODE: 0 (1 byte)
        //    - EDNS Version: 0 (1 byte)
        //    - Z: 0 (2 bytes)
        out.write(0x00); // Extended RCODE
        out.write(0x00); // EDNS Version
        out.write(0x00); // Z high byte
        out.write(0x00); // Z low byte
        
        // RDLENGTH: 2 bytes (=0 if no more additional records)
        out.write(0x00);
        out.write(0x00);
    }

    /*
     * get the bytes to put in a packet and send back
     */
    public byte[] toBytes() throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();

        HashMap<String, Integer> domainLocations = new HashMap<>(); // Passed to writeDomainName
        header.writeBytes(baos);

        if (questions != null) {
            for (DNSQuestion q : questions) {
                q.writeBytes(baos, domainLocations);    // Pass to DNSQuestion writeBytes method
            }
        }

        if (answers != null) {
            for (DNSRecord r : answers) {
                r.writeBytes(baos, domainLocations); // Pass to DNSRecord writeBytes method
            }
        }

        writeAdditionalRecords(baos);

        return baos.toByteArray();
    }

    /*
     * If this is the first time we've seen this domain name in the packet, 
     * write it using the DNS encoding (each segment of the domain prefixed 
     * with its length, 0 at the end), and add it to the hash map. 
     * Otherwise, write a back pointer to where the domain has been seen previously.
     */
    static void writeDomainName(ByteArrayOutputStream baos, HashMap<String,Integer> domainLocations, String[] domainPieces) throws IOException {
        String FQDN = joinDomainName(domainPieces);      // ["utah" , "edu"] -> "utah.edu" 
        if ( domainLocations.containsKey(FQDN)) {
            int pointer = domainLocations.get(FQDN);    // Return index of byte where domain was previously seen 
            // Write pointer to baos (c = 1100) <- need first two bits set followed by offset
            int pointerValue = 0xC000 | pointer;
            baos.write( (pointerValue >> 8) & 0xFF );
            baos.write(pointerValue & 0xFF);
        } else {
            int currentOffset = baos.size();
            domainLocations.put(FQDN, currentOffset);
            for (String label : domainPieces) {
                byte[] labelByteArray = label.getBytes();
                baos.write(labelByteArray.length);      // Byte representing label's length (# of chars)
                baos.write(labelByteArray);             // Bytes representing each char 
            }
            baos.write(0);                            // Domain name terminates with 0
        }
    }

    // Joins domain name pieces with dots.
    public static String joinDomainName(String[] pieces) {
        return String.join(".", pieces);
    }
    
}
