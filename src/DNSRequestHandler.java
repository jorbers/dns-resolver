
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
            } else {
                DNSMessage googleResponse = ForwardHandler.forwardRequestToGoogle(requestData);

                // Upstream failed (network error) or returned no answers — reply SERVFAIL.
                if (googleResponse == null
                        || googleResponse.getAnswers() == null
                        || googleResponse.getAnswers().length == 0) {
                    System.err.println("SERVFAIL: upstream returned no answer for query " + queries[i]);
                    return DNSMessage.buildServfailResponse(request).toBytes();
                }

                answers[i] = googleResponse.getAnswers()[0]; // Add first answer from google to Record[]
                cache.insert(queries[i], answers[i]);
            }
        }
        
        DNSMessage responseToclient = DNSMessage.buildResponse(request, answers);

        return responseToclient.toBytes();
    }
}
