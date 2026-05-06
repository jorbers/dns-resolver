
/*
 * This class is responsible for handling incoming DNS queries and sending back DNS responses as a byte array
 */
 
 import java.io.IOException;
 
 public class DNSRequestHandler {
     
     public static byte[] handleRequest (byte[] requestData) throws IOException {
        DNSMessage request = DNSMessage.decodeMessage(requestData);
        
        // Extract questions and DNSCache to check for Records for each Query
        DNSQuestion[] queries = request.getQuestions(); 
        DNSCache cache = DNSCache.getCache();
        DNSRecord[] answers = new DNSRecord[queries.length];

        for (int i = 0; i < queries.length; i++) {
            DNSRecord cachedRecord = cache.lookup(queries[i]);
            if ( cachedRecord != null ) {
                answers[i] = cachedRecord;
                //add answer to response
            } else {
                DNSMessage googleResponse = ForwardHandler.forwardRequestToGoogle(requestData);
                answers[i] = googleResponse.getAnswers()[0]; // Add first answer from google to Record[]
                cache.insert(queries[i], answers[i]);
            }
        }
        
        DNSMessage responseToclient = DNSMessage.buildResponse(request, answers);

        return responseToclient.toBytes();
    }
}
