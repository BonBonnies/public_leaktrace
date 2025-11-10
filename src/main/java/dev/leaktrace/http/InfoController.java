package dev.leaktrace.http;

import dev.leaktrace.config.LeaktraceProperties;
import dev.leaktrace.core.KeyManager;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1")
public class InfoController {

    private final KeyManager keyManager;
    private final LeaktraceProperties props;

    public InfoController(KeyManager keyManager, LeaktraceProperties props) {
        this.keyManager = keyManager;
        this.props = props;
    }

    @GetMapping(path = "/info", produces = MediaType.APPLICATION_JSON_VALUE)
    public Map<String,Object> info() {
        return Map.of(
                "name", "LeakTrace",
                "description", "Per-partner data watermarking and leak attribution service",
                "version", "0.1",
                "java", System.getProperty("java.version"),
                "publicKey", keyManager.publicKeyBase64(),
                "sigAlgo", "Ed25519",
                "watermarkVersion", props.getWatermarkVersion()
        );
    }
}