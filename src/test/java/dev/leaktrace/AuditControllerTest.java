package dev.leaktrace;

import com.fasterxml.jackson.databind.ObjectMapper;
import dev.leaktrace.config.LeaktraceProperties;
import dev.leaktrace.core.ReceiptService;
import dev.leaktrace.http.AuditController;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.WebFluxTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

@WebFluxTest(controllers = AuditController.class)
class AuditControllerTest {

    @Autowired
    WebTestClient client;

    @Autowired
    ReceiptService receipts;

    @TestConfiguration
    static class TestConfig {

        @Bean
        @Primary
        LeaktraceProperties leaktraceProperties() throws IOException {
            Path tmp = Files.createTempDirectory("leaktrace-audit-test");
            LeaktraceProperties p = new LeaktraceProperties();
            p.setReceiptsFile(tmp.resolve("receipts.jsonl").toString());
            p.setAdminKey("dev-admin-key");
            return p;
        }

        @Bean
        ReceiptService receiptService(ObjectMapper om, LeaktraceProperties props) {
            return new ReceiptService(om, props);
        }

        @Bean
        ObjectMapper objectMapper() {
            return new ObjectMapper();
        }
    }

    @Test
    void should_return_400_when_header_missing() {
        client.get()
                .uri("/api/v1/audit/search?partner=p1")
                .exchange()
                .expectStatus().isBadRequest();
    }

    @Test
    void should_return_entries_when_header_valid() {
        receipts.append("p1", "sha256:x", "robust", "http://dest", 200, "req-1");

        client.get()
                .uri("/api/v1/audit/search?partner=p1")
                .header("X-Admin-Key", "dev-admin-key")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$[0].partner").isEqualTo("p1");
    }
}