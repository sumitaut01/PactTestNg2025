package org.example;

import au.com.dius.pact.core.model.FileSource;
import au.com.dius.pact.provider.ConsumerInfo;
import au.com.dius.pact.provider.ProviderInfo;
import au.com.dius.pact.provider.ProviderVerifier;
import au.com.dius.pact.provider.VerificationResult;
import com.sun.net.httpserver.HttpServer;
import org.testng.Assert;
import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.util.List;

public class MockedProviderTest02 {

    private HttpServer fakeServer;

    @BeforeClass
    public void startFakeProvider() throws IOException {
        // 1. Spin up a lightweight mock HTTP server on port 8080
        fakeServer = HttpServer.create(new InetSocketAddress(8080), 0);

        // 2. Mock the exact endpoint endpoint the contract expects (/user/123)
        fakeServer.createContext("/user/123", exchange -> {
            // Fake Mock Response Data
            String jsonResponse = "{\"i\": \"123\", \"name\": \"Johnny\"}";

            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(500, jsonResponse.length());

            try (OutputStream os = exchange.getResponseBody()) {
                os.write(jsonResponse.getBytes());
            }
        });

        fakeServer.start();
        System.out.println("Fake Provider Server started on port 8080...");
    }

    @Test
    public void verifyAgainstFakeProvider() {
        // 1. Tell the verifier where to output reports so it doesn't throw a NullPointerException
        System.setProperty("pact.verifier.publishResults", "false");
        System.setProperty("pact.writer.ondisk.dir", "target/pacts");
        System.setProperty("pact.rootDir", "target/pacts");

        // Define the target details pointing to our fake server
        ProviderInfo provider = new ProviderInfo("MyJavaProvider");
        provider.setProtocol("http");
        provider.setHost("localhost");
        provider.setPort(8080);
        provider.setPath("/");

        // 2. Load the local Pact JSON file with a safety path fallback
        File pactFile = new File("target/pacts/MyJavaConsumer-MyJavaProvider.json");
        if (!pactFile.exists()) {
            pactFile = new File("pacts/MyJavaConsumer-MyJavaProvider.json");
        }

        // 3. Clear assertion to catch missing files before Pact crashes
        Assert.assertTrue(pactFile.exists(), "Pact contract file was not found! " +
                "Please run PactWithoutJUnitTest first to generate it. Path checked: " + pactFile.getAbsolutePath());

        ConsumerInfo consumer = new ConsumerInfo("MyJavaConsumer");
        consumer.setPactSource(new FileSource(pactFile));
        provider.setConsumers(List.of(consumer));

        // 4. Execute verification
        ProviderVerifier verifier = new ProviderVerifier();
        List<VerificationResult> results = verifier.verifyProvider(provider);

        // 5. Separate out the failures cleanly using standard text representations
        List<VerificationResult> failures = results.stream()
                .filter(result -> result instanceof VerificationResult.Failed)
                .toList();

        // 6. Print the breakdown safely using toString() or specific failure details
        if (!failures.isEmpty()) {
            System.err.println("\n=== PACT CONTRACT MISMATCH DETAILS ===");
            for (VerificationResult result : failures) {
                if (result instanceof VerificationResult.Failed failedResult) {
                    // Prints the high-level summary
                    System.err.println("Failure Summary: " + failedResult.getDescription());

                    // Safely extract the deep breakdown using toString representation
                    System.err.println("Raw Log Trace:");
                    System.err.println(failedResult.toString());
                }
            }
            System.err.println("======================================\n");
        }

        // 7. Fail the TestNG execution cleanly if failures exist
        Assert.assertTrue(failures.isEmpty(), "Pact verification failed against the mocked provider!");
    }

    @AfterClass
    public void stopFakeProvider() {
        if (fakeServer != null) {
            fakeServer.stop(0);
            System.out.println("Fake Provider Server stopped.");
        }
    }
}