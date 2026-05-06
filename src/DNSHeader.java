
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

// /*
//  * Representation of a DNS header. 
//  * This class stores the data provided by the 12 byte header.
//  * Responsible for decoding the DNS header from input stream, 
//  * creating the response header, and encoding the header to bytes
//  * and sending back a response (array of bytes) to the client using 
//  * the OutputStream interface 
//  */
/*
                              1  1  1  1  1  1    
0  1  2  3  4  5  6  7  8  9  0  1  2  3  4  5
+--+--+--+--+--+--+--+--+--+--+--+--+--+--+--+--+
|                      ID                       |
+--+--+--+--+--+--+--+--+--+--+--+--+--+--+--+--+
|QR|   Opcode  |AA|TC|RD|RA|   Z    |   RCODE   |
+--+--+--+--+--+--+--+--+--+--+--+--+--+--+--+--+
|                    QDCOUNT                    |
+--+--+--+--+--+--+--+--+--+--+--+--+--+--+--+--+
|                    ANCOUNT                    |
+--+--+--+--+--+--+--+--+--+--+--+--+--+--+--+--+
|                    NSCOUNT                    |
+--+--+--+--+--+--+--+--+--+--+--+--+--+--+--+--+
|                    ARCOUNT                    |
+--+--+--+--+--+--+--+--+--+--+--+--+--+--+--+--+  
 */

public class DNSHeader {
    byte[] headerByteArray;
    
    int ID;      // 2 bytes - unique identifier to be used in response
    int flags;
    int QDcount; // 2 bytes - number of questions
    int ANcount; // 2 bytes - number of answers provided
    int NScount; // 2 bytes - how much authority input provided 
    int ARcount; // 2 bytes - how many records of additional information 
    
    Flags flagValues;          // 2 bytes - QR, Opcode, AA, TC, RD, RA, Z, RCODE

    //*** decodeHeader to only return header obj that contains byte array of first 12 bytes of input stream
    public static DNSHeader decodeHeader(InputStream input) throws IOException {
        byte[] headerBytes = new byte[12];
        input.read(headerBytes);

        return new DNSHeader(headerBytes);
    }

    // Constructor that takes a byte array and returns a DNSHeader object
    public DNSHeader(byte[] array) throws IOException {
        this.headerByteArray = array;
        parseHeader();
    }

    private void parseHeader() throws IOException {

        ID = ( (headerByteArray[0] & 0xFF) << 8) | (headerByteArray[1] & 0xFF);
        flags = ((headerByteArray[2] & 0xFF) << 8) | (headerByteArray[3] & 0xFF);
        flagValues = new Flags(flags);
        QDcount = ((headerByteArray[4] & 0xFF) << 8) | (headerByteArray[5] & 0xFF);
        ANcount = ((headerByteArray[6] & 0xFF) << 8) | (headerByteArray[7] & 0xFF);
        NScount = ((headerByteArray[8] & 0xFF) << 8) | (headerByteArray[9] & 0xFF);
        ARcount = ((headerByteArray[10] & 0xFF) << 8) | (headerByteArray[11] & 0xFF);


    }

    public int getQDcount() { return QDcount; }
    
    /*
     * This will create the header for the response. It will copy some fields from the request, 
     * and it could use the response message being built to find out about the number of answers 
     * for the response.
     * Copies: ID, QDCount(question count), Z reserved flag, rcode (if no error), tc (if not trunc.)
     * Sets: QR flag (denotes response), ra (if recursion available)
     * Matches response: ANCount, ARCount
     * Matches request: Opcode, rd, 
     */
    public static DNSHeader buildHeaderForResponse(DNSMessage request, DNSMessage response) {
        DNSHeader requestHeader = request.getHeader();
        DNSHeader responseHeader = response.getHeader();
        int id = requestHeader.ID;
        
        // Copy QDCount from request message
        int qdCount = requestHeader.QDcount;

        // Check response message for number of answers in the response
        int anCount = responseHeader.ANcount;
        int nsCount = 0;
        int arCount = responseHeader.ARcount;

        // Build flags 
        int requestFlags = requestHeader.getIntFlags();   // Copy header from request 
        int responseHeaderFlags = requestFlags | 0x8000;  // Set qr bit (denotes response)
        responseHeaderFlags |= 0x0080;                    // Set ra bit (denotes recursion available)

        return new DNSHeader(id, responseHeaderFlags, qdCount, anCount, nsCount, arCount);

    }

    // Private constructor to set values of header for response 
    DNSHeader (int ID, int flags, int QDcount, int ANcount, int NScount, int ARcount) {
        this.ID = ID;
        this.flags = flags;
        this.QDcount = QDcount;
        this.ANcount = ANcount;
        this.NScount = NScount;
        this.ARcount = ARcount;
        this.flagValues = new Flags(flags);
    }

    public DNSHeader() {}

    public int getID() { return ID; }
    public int getIntFlags() { return flags; }

    public int getANcount() { return ANcount; }
    public int getQR() { return flagValues.qr; }

    /*
     * Writes header byte[] as 12 bytes to OutputStream
     */
    public void writeBytes(OutputStream out) throws IOException {
        ByteBuffer buffer = ByteBuffer.allocate(12);
        buffer.order(java.nio.ByteOrder.BIG_ENDIAN);
        buffer.putShort((short)ID);
        buffer.putShort((short)flags);
        buffer.putShort((short)QDcount);
        buffer.putShort((short)ANcount);
        buffer.putShort((short)NScount);
        buffer.putShort((short)ARcount);
        out.write(buffer.array());
    }

    @Override 
    public String toString() {
        
        return "DNSHeader {" +
                    "Transaction ID=" + ID +
                    ", Flags=" + Integer.toBinaryString(flags) +
                    ", Questions=" + QDcount +
                    ", Answers=" + ANcount +
                    ", Authority Records=" + NScount +
                    ", Additional Records=" + ARcount +
                '}' + "\n";
    
    }


    public static class Flags {
        int qr;
        int opcode; 
        int aa;
        int trunc;
        int rd;
        int ra;
        int bitsToCopy;
        int rcode;

        // Constructor to set all flags
        public Flags(int qr, int opcode, int aa, int trunc, int rd, int ra, int bitsToCopy, int rcode) {
            this.qr = qr;
            this.opcode = opcode;
            this.aa = aa;
            this.trunc = trunc;
            this.rd = rd;
            this.ra = ra;
            this.bitsToCopy = bitsToCopy;
            this.rcode = rcode;
        }

        // Extract individual flags from integer
        public Flags(int flags) {
            this.qr = (flags >> 15) & 0x1;
            this.opcode = (flags >> 11) & 0xf; 
            this.aa = (flags >> 10) & 0x1;
            this.trunc = (flags >> 9) & 0x1;
            this.rd = (flags >> 8) & 0x1;
            this.ra = (flags >> 7) & 0x1;
            this.bitsToCopy = (flags >> 4) & 0x7;
            this.rcode = flags & 0xf; 
        }

        // Convert Flags object to 4 byte integer
        public int toInt() {
            return (qr << 15) | (opcode << 11) | (aa << 10) | (trunc << 9) | (rd << 8) |
                (ra << 7) | (bitsToCopy << 4) | rcode;
        }

        @Override
        public String toString() {
            return "Flags { QR=" + qr + ", Opcode=" + opcode + ", AA=" + aa +
                    ", Trunc=" + trunc + ", RD=" + rd + ", RA=" + ra +
                    ", Z=" + bitsToCopy + ", RCODE=" + rcode + " }";
        }

    }

}