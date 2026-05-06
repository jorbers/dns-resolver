import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;

public class ForwardHandler {

    public static DNSMessage forwardRequestToGoogle(byte[] requestData) {
        
        try (DatagramSocket googleSocket = new DatagramSocket()) {
            
            InetAddress googleIP = InetAddress.getByName("8.8.8.8");
            int googlePort = 53; 
            DatagramPacket fwdPacket= new DatagramPacket(requestData, requestData.length, googleIP, googlePort);
            
            googleSocket.send(fwdPacket);

            byte[] buffer = new byte[512];
            DatagramPacket responsePacket = new DatagramPacket( buffer, buffer.length );
            
            googleSocket.receive( responsePacket );
            
    
            return DNSMessage.decodeMessage(responsePacket.getData());

        } catch (IOException e) {
            e.printStackTrace();
            return null;
        }
    }
}
