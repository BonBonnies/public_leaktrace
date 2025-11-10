package dev.leaktrace;

import com.fasterxml.jackson.databind.ObjectMapper;
import dev.leaktrace.config.LeaktraceProperties;
import dev.leaktrace.core.*;
import dev.leaktrace.http.ForwardController;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.WebFluxTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.web.reactive.function.client.WebClient;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

@WebFluxTest(controllers = ForwardController.class)
class ForwardControllerTest {

    @Autowired
    WebTestClient client;

    @TestConfiguration
    static class TestConfig {

        @Bean
        ObjectMapper objectMapper() {
            return new ObjectMapper();
        }

        @Bean
        @Primary
        LeaktraceProperties leaktraceProperties() throws IOException {
            Path tmp = Files.createTempDirectory("leaktrace-forward-test");
            LeaktraceProperties p = new LeaktraceProperties();
            p.setReceiptsFile(tmp.resolve("receipts.jsonl").toString());
            p.setKeysDir(tmp.resolve("keys").toString());
            // you can also set the admin key here if some controller needs it
            p.setAdminKey("dev-admin-key");
            return p;
        }

        @Bean
        KeyManager keyManager(LeaktraceProperties props) {
            return new KeyManager(props);
        }

        @Bean
        SignatureService signatureService(KeyManager km) {
            return new SignatureService(km);
        }

        @Bean
        WatermarkService watermarkService(ObjectMapper m, SignatureService s, LeaktraceProperties props) {
            return new WatermarkService(m, s, props);
        }

        @Bean
        ReceiptService receiptService(ObjectMapper m, LeaktraceProperties props) {
            return new ReceiptService(m, props);
        }

        @Bean
        WebClient.Builder webClientBuilder() {
            return WebClient.builder();
        }
    }

    @Test
    void should_watermark_and_forward_to_partner() throws IOException {
        try (MockWebServer partner = new MockWebServer()) {
            partner.enqueue(new MockResponse().setResponseCode(200).setBody("ok"));
            partner.start();

            String dest = partner.url("/partner").toString();

            client.post()
                    .uri("/api/v1/forward?partnerId=p1&dest=" + dest)
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(Map.of("x", 1))
                    .exchange()
                    .expectStatus().isOk()
                    .expectBody()
                    .jsonPath("$.sentBody._lt.rid").isEqualTo("p1")
                    .jsonPath("$.status").isEqualTo(200);
        }
    }
}
