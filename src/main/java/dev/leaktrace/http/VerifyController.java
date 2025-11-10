package dev.leaktrace.http;

import com.fasterxml.jackson.databind.node.ObjectNode;
import dev.leaktrace.core.KeyManager;
import dev.leaktrace.core.WatermarkService;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class VerifyController {

    private final WatermarkService watermarkService;
    private final KeyManager keyManager;

    public VerifyController(WatermarkService watermarkService, KeyManager keyManager) {
        this.watermarkService = watermarkService;
        this.keyManager = keyManager;
    }

    @PostMapping(
            path = "/verify",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public Map<String,Object> verify(@RequestBody ObjectNode body) {
        var requestId = UUID.randomUUID().toString();
        if (body == null || !body.isObject()) {
            return Map.of(
                    "watermarked", false,
                    "reason", "not-an-object",
                    "requestId", requestId
            );
        }

        var v = watermarkService.verify(body);
        return Map.of(
                "watermarked", v.watermarked(),
                "partner", v.partner(),
                "mode", v.mode(),
                "reason", v.reason(),
                "digest", v.digest(),
                "publicKey", keyManager.publicKeyBase64(),
                "requestId", requestId
        );
    }
}