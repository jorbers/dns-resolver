import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.DatagramPacket;
import java.net.DatagramSocket;


/*
 * To test using dig: dig example.com @127.0.0.1 -p 53
 */
public class DNSServer {
    public static void main (String[] args) throws IOException {
        int server_port = 53;                                                 // Server listening for messages at this port
        System.out.println( "Listening at: " + server_port );
        
        try (DatagramSocket socket = new DatagramSocket( server_port )) {       // Socket to listen for packets coming into port
            byte[] buffer = new byte[512];                                      // Empty array of bytes to hold incoming data 
            DatagramPacket packet = new DatagramPacket( buffer, buffer.length );// Shove incoming data into packet object (will contain IP and port #)
            
            while ( true ) {                                                    // Infinite loop to constantly receive requests
                socket.receive( packet );  // Wait + fill packet buffer with raw DNS message

                byte[] requestData = packet.getData();
                byte[] responseData = DNSRequestHandler.handleRequest(requestData);

                DatagramPacket responsePacket = new DatagramPacket(responseData, responseData.length,
                                                            packet.getAddress(), packet.getPort());

                socket.send(responsePacket);
            }
        }
    }
}
