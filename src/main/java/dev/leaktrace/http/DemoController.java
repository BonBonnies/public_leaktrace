package dev.leaktrace.http;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import dev.leaktrace.config.LeaktraceProperties;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Map;

/**
 * Simulates the leak flow for the dashboard.
 */
@RestController
@RequestMapping("/api/v1/simulate")
public class DemoController {

    private final ObjectMapper mapper;
    private final HttpClient client = HttpClient.newHttpClient();
    private final String baseUrl;

    public DemoController(ObjectMapper mapper, LeaktraceProperties props) {
        this.mapper = mapper;
        this.baseUrl = props.getDemoBaseUrl();
    }

    @PostMapping(
            path = "/leak-flow",
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public Map<String, Object> runTraceCheck() throws Exception {

        ObjectNode sample = mapper.createObjectNode();

        ObjectNode user = sample.putObject("user");
        user.put("id", "c9012");
        user.put("fullName", "Jan Kowalski");
        user.put("region", "PL");
        user.put("plan", "enterprise");
        user.put("status", "active");

        sample.put("accountTier", "gold");
        sample.put("contactEmail", "jan.kowalski@example.org");

        String partnerId = "support-analytics-prod";

        // 2. call /forward (watermark + send to /sink)
        HttpRequest forwardReq = HttpRequest.newBuilder()
                .uri(URI.create(
                        baseUrl + "/api/v1/forward" +
                                "?partnerId=" + partnerId +
                                "&dest=" + baseUrl + "/api/v1/sink"
                ))
                .header("content-type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(sample)))
                .build();

        HttpResponse<String> forwardResp =
                client.send(forwardReq, HttpResponse.BodyHandlers.ofString());
        int forwardStatus = forwardResp.statusCode();

        // 3. read captured vendor payload
        HttpRequest sinkLastReq = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/api/v1/sink/last"))
                .GET()
                .build();

        HttpResponse<String> sinkLastResp =
                client.send(sinkLastReq, HttpResponse.BodyHandlers.ofString());
        String markedJsonRaw = sinkLastResp.body();

        ObjectNode markedJsonNode;
        try {
            markedJsonNode = (ObjectNode) mapper.readTree(markedJsonRaw);
        } catch (Exception e) {
            markedJsonNode = mapper.createObjectNode()
                    .put("error", "sink returned non-JSON or empty")
                    .put("raw", markedJsonRaw);
        }

        // 4. verify attribution
        HttpRequest verifyReq = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/api/v1/verify"))
                .header("content-type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(markedJsonRaw))
                .build();

        HttpResponse<String> verifyResp =
                client.send(verifyReq, HttpResponse.BodyHandlers.ofString());

        ObjectNode verifyNode;
        try {
            verifyNode = (ObjectNode) mapper.readTree(verifyResp.body());
        } catch (Exception e) {
            verifyNode = mapper.createObjectNode()
                    .put("error", "verify returned non-JSON")
                    .put("raw", verifyResp.body());
        }

        return Map.of(
                "forwardStatus", forwardStatus,
                "vendor", partnerId,
                "customer", Map.of(
                        "id", "c9012",
                        "fullName", "Jan Kowalski",
                        "region", "PL",
                        "tier", "gold"
                ),
                "markedJson", markedJsonNode,
                "verify", verifyNode
        );
    }
}