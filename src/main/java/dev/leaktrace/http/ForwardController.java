package dev.leaktrace.http;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import dev.leaktrace.core.Hashing;
import dev.leaktrace.core.ReceiptService;
import dev.leaktrace.core.WatermarkService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class ForwardController {

    private final WatermarkService watermark;
    private final ReceiptService receipts;
    private final WebClient http;
    private final ObjectMapper mapper;

    public ForwardController(
            WatermarkService watermark,
            ReceiptService receipts,
            WebClient.Builder webClientBuilder,
            ObjectMapper mapper
    ) {
        this.watermark = watermark;
        this.receipts = receipts;
        this.http = webClientBuilder.build();
        this.mapper = mapper;
    }

    @PostMapping(
            path = "/forward",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public Mono<ResponseEntity<Map<String, Object>>> forward(
            @RequestParam String partnerId,
            @RequestParam String dest,
            @RequestBody ObjectNode body
    ) {
        if (!StringUtils.hasText(partnerId)) {
            return Mono.just(ResponseEntity.badRequest().body(Map.of("error", "partnerId required")));
        }
        if (!StringUtils.hasText(dest) || !(dest.startsWith("http://") || dest.startsWith("https://"))) {
            return Mono.just(ResponseEntity.badRequest().body(Map.of("error", "dest must be http/https")));
        }

        ObjectNode marked = watermark.embedRobust(body, partnerId);
        byte[] payloadBytes;
        try {
            payloadBytes = mapper.writeValueAsBytes(marked);
        } catch (Exception e) {
            return Mono.just(ResponseEntity.internalServerError().body(Map.of("error", "serialization failed")));
        }

        String digest = Hashing.sha256Hex(payloadBytes);
        String requestId = UUID.randomUUID().toString();

        return http.post()
                .uri(URI.create(dest))
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(payloadBytes)
                .exchangeToMono(resp ->
                        resp.bodyToMono(String.class)
                                .defaultIfEmpty("")
                                .map(respBody -> {
                                    int statusCode = resp.statusCode().value();

                                    receipts.append(
                                            partnerId,
                                            digest,
                                            "robust",
                                            dest,
                                            statusCode,
                                            requestId
                                    );

                                    Map<String, Object> payload = new HashMap<>();
                                    payload.put("status", statusCode);
                                    payload.put("partnerId", partnerId);
                                    payload.put("requestId", requestId);
                                    payload.put("sentBody", marked);
                                    payload.put("partnerResponseBody", respBody);

                                    return ResponseEntity
                                            .status(resp.statusCode())
                                            .body(payload);
                                })
                )
                .onErrorResume(ex -> {
                    receipts.append(partnerId, digest, "robust", dest, 0, requestId);
                    return Mono.just(
                            ResponseEntity.status(502).body(
                                    Map.of(
                                            "error", "destination unreachable",
                                            "requestId", requestId,
                                            "dest", dest
                                    )
                            )
                    );
                });
    }
}