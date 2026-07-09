package org.example;

import au.com.dius.pact.consumer.ConsumerPactBuilder;
import au.com.dius.pact.consumer.PactVerificationResult;
import au.com.dius.pact.consumer.dsl.DslPart;
import au.com.dius.pact.consumer.dsl.PactDslJsonBody;
import au.com.dius.pact.consumer.model.MockProviderConfig;
import au.com.dius.pact.core.model.PactSpecVersion;
import au.com.dius.pact.core.model.RequestResponsePact;
import org.testng.Assert;
import org.testng.annotations.BeforeSuite;
import org.testng.annotations.Test;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static au.com.dius.pact.consumer.ConsumerPactRunnerKt.runConsumerTest;

public class PactWithoutJUnitTest01 {

    @BeforeSuite
    public void setupPactDirectory() {
        // Directs Pact where to find/write contract files
        System.setProperty("pact.writer.ondisk.dir", "target/pacts");
        System.setProperty("pact.rootDir", "target/pacts"); // ADD THIS LINE
    }

    @Test
    public void testPactWithTestNG() {
        // Use ConsumerPactBuilder instead of PactBuilder

        // 1. Define the dynamic body structure with explicit type matching rules
        DslPart matchingBody = new PactDslJsonBody()
                .stringValue("id", "123")//only 123
               // .stringType("id", "123") //any value
                .stringValue("name", "Johnny");

        // 2. Pass the matching object directly into the body method
        RequestResponsePact pact = ConsumerPactBuilder
                .consumer("MyJavaConsumer")
                .hasPactWith("MyJavaProvider")
                .uponReceiving("A request for user details")
                .path("/user/123")
                .method("GET")
                .willRespondWith()
                .status(200)
                .headers(java.util.Map.of("Content-Type", "application/json"))
                .body(matchingBody) // <== Pass the DslPart object here instead of the raw String
                .toPact();

//        RequestResponsePact pact = ConsumerPactBuilder
//                .consumer("MyJavaConsumer")
//                .hasPactWith("MyJavaProvider")
//                .uponReceiving("A request for user details")
//                .path("/user/123")
//                .method("GET")
//                .willRespondWith()
//                .status(200)
//                .headers(java.util.Map.of("Content-Type", "application/json"))
//                .body("{\"i\": \"123\", \"name\": \"Johnny\"}")
//                .toPact(); // Compiles it into the final Pact object

        // Configure the Mock Server
        MockProviderConfig config = MockProviderConfig.createDefault(PactSpecVersion.V3);

        // Run the execution block exactly as before
        var result = runConsumerTest(pact, config, (mockServer, context) -> {
            try {
                HttpClient client = HttpClient.newHttpClient();
                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(mockServer.getUrl() + "/user/123"))
                        .GET()
                        .build();

                HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

                Assert.assertEquals(response.statusCode(), 200);
                Assert.assertTrue(response.body().contains("Johnny"));

            } catch (IOException | InterruptedException e) {
                throw new RuntimeException(e);
            }
            return null;
        });


// ... your other imports

// At the bottom of your TestNG method:
        Assert.assertTrue(result instanceof PactVerificationResult.Ok,
                "Pact verification failed! Result details: " + result);
    }

}