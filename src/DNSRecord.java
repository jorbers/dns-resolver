/*
 * Name: 
 */
/*
                                    1  1  1  1  1  1
      0  1  2  3  4  5  6  7  8  9  0  1  2  3  4  5
    +--+--+--+--+--+--+--+--+--+--+--+--+--+--+--+--+
    |                                               |
    /                                               /
    /                      NAME                     /
    |                                               |
    +--+--+--+--+--+--+--+--+--+--+--+--+--+--+--+--+
    |                      TYPE                     |
    +--+--+--+--+--+--+--+--+--+--+--+--+--+--+--+--+
    |                     CLASS                     |
    +--+--+--+--+--+--+--+--+--+--+--+--+--+--+--+--+
    |                      TTL                      |
    |                                               |
    +--+--+--+--+--+--+--+--+--+--+--+--+--+--+--+--+
    |                   RDLENGTH                    |
    +--+--+--+--+--+--+--+--+--+--+--+--+--+--+--+--|
    /                     RDATA                     /
    /                                               /
    +--+--+--+--+--+--+--+--+--+--+--+--+--+--+--+--+
 */
/*
 * Everything after the header and question parts of the DNS message are stored as records. 
 * This should have all the fields listed in the spec: Name, Type, Class, TTL, RDLen, RData
 * + Date object storing when this record was created by your program. 
 */

import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;

public class DNSRecord {

  String name;        // Joined domain name labels (fqdn)
  int type;
  int clazz;
  int ttl;
  int rdLength;
  byte[] rData;
  Date creationDate;

  public DNSRecord (String name, int type, int clazz, int ttl, 
                      int rdLength, byte[] rData) {
    this.name = name;
    this.type = type;
    this.clazz = clazz;
    this.ttl = ttl;
    this.rdLength = rdLength;
    this.rData = rData;
    this.creationDate = new Date();
  }


  /*
   * Decodes DNSRecord from InputStream
   */
  public static DNSRecord decodeRecord(DataInputStream in, DNSMessage message) throws IOException {
    //Decode domain name 
    String[] domainNamePieces = message.readDomainName(in); 
    String fqdn = DNSMessage.joinDomainName(domainNamePieces);

    // Read type - 2 bytes
    int type = in.readUnsignedShort();

    // Read class - 2 bytes
    int clazz = in.readUnsignedShort();

    // Read ttl - 4 bytes
    int ttl = in.readInt();

    // Read rdLength - 2 bytes
    int rdLength = in.readUnsignedShort();

    // Read rData - rdLength bytes
    byte[] rData = new byte[rdLength];
    in.readFully(rData);

    return new DNSRecord(fqdn, type, clazz, ttl, rdLength, rData);

   }

   /*
    * 
    */
    public void writeBytes(ByteArrayOutputStream baos, HashMap<String, Integer> domainNameLabels) throws IOException {
      DNSMessage.writeDomainName(baos, domainNameLabels, name.split("\\."));
      // Write records type - 2 bytes
      baos.write( (type >> 8) & 0xFF );
      baos.write( type & 0xFF );
      
      // Write class - 2 bytes
      baos.write( (clazz >> 8) & 0xFF );
      baos.write( clazz & 0xFF );
  
      // Write ttl - 4 bytes
      baos.write( (ttl >> 24) & 0xFF );
      baos.write( (ttl >> 16) & 0xFF );
      baos.write( (ttl >> 8) & 0xFF );
      baos.write( ttl & 0xFF) ;
  
      // Write rdLength - 2 bytes
      baos.write( (rdLength >> 8) & 0xFF );
      baos.write( rdLength & 0xFF );
  
      // Write rData - rdLength bytes long
      baos.write(rData);
    }

    @Override
    public String toString() {
        return "DNSRecord { name=" + name + ", type=" + type +
               ", class=" + clazz + ", ttl=" + ttl + " }";
    }

  /*
  * Return whether the creation date + the time to live is 
  * after the current time. The Date and Calendar classes will be useful for this.
  */
    public boolean isExpired() {
      long elapsedSeconds = ( new Date().getTime() - creationDate.getTime() ) / 1000;
      return elapsedSeconds > ttl; 
    }
    

}
