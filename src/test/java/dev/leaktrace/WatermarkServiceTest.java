package dev.leaktrace;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import dev.leaktrace.config.LeaktraceProperties;
import dev.leaktrace.core.KeyManager;
import dev.leaktrace.core.SignatureService;
import dev.leaktrace.core.WatermarkService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class WatermarkServiceTest {

    @TempDir
    Path tempDir;

    private WatermarkService watermarkService() {
        ObjectMapper mapper = new ObjectMapper();

        LeaktraceProperties props = new LeaktraceProperties();
        props.setWatermarkVersion(1);
        props.setKeysDir(tempDir.resolve("keys").toString());

        KeyManager keyManager = new KeyManager(props);
        SignatureService signatureService = new SignatureService(keyManager);

        return new WatermarkService(mapper, signatureService, props);
    }

    @Test
    void should_verify_watermark_for_original_payload() {
        var mapper = new ObjectMapper();
        var wm = watermarkService();

        ObjectNode original = mapper.createObjectNode()
                .put("customerId", "c-1");

        var marked = wm.embedRobust(original, "partner-x");

        var result = wm.verify(marked);

        assertAll(
                () -> assertTrue(result.watermarked()),
                () -> assertEquals("partner-x", result.partner()),
                () -> assertEquals("ok", result.reason())
        );
    }

    @Test
    void should_fail_verification_when_payload_tampered() {
        var mapper = new ObjectMapper();
        var wm = watermarkService();

        ObjectNode original = mapper.createObjectNode()
                .put("customerId", "c-1");

        var marked = wm.embedRobust(original, "partner-x");

        // tamper
        marked.put("customerId", "evil");

        var result = wm.verify(marked);

        assertAll(
                () -> assertFalse(result.watermarked()),
                () -> assertEquals("digest-mismatch", result.reason())
        );
    }
}