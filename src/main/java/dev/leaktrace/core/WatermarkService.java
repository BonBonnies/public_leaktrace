package dev.leaktrace.core;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import dev.leaktrace.config.LeaktraceProperties;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;

@Service
public final class WatermarkService {

    private final ObjectMapper mapper;
    private final SignatureService sig;
    private final int version;

    public WatermarkService(ObjectMapper mapper, SignatureService sig, LeaktraceProperties props) {
        this.mapper = mapper;
        this.sig = sig;
        this.version = props.getWatermarkVersion();
    }

    public ObjectNode embedRobust(ObjectNode original, String partnerId) {
        ObjectNode clean = original.deepCopy();
        clean.remove("_lt");

        String digest = Hashing.sha256Hex(bytes(clean));

        ObjectNode claims = mapper.convertValue(
                Map.of(
                        "v", version,
                        "rid", partnerId,
                        "ts", Instant.now().toString(),
                        "digest", digest
                ),
                ObjectNode.class
        );

        String sigB64 = sig.signBase64(bytes(claims));
        claims.put("sig", sigB64);

        ObjectNode withMark = clean.deepCopy();
        withMark.set("_lt", claims);
        return withMark;
    }

    public VerificationResult verify(ObjectNode candidate) {
        var lt = candidate.get("_lt");
        if (lt == null || !lt.isObject()) {
            return new VerificationResult(false, null, "robust", "no-watermark", null);
        }

        var rid    = lt.path("rid").asText(null);
        var ts     = lt.path("ts").asText(null);
        var digest = lt.path("digest").asText(null);
        var sigB64 = lt.path("sig").asText(null);

        if (rid == null || ts == null || digest == null || sigB64 == null) {
            return new VerificationResult(false, null, "robust", "incomplete-watermark", digest);
        }

        ObjectNode noLt = candidate.deepCopy();
        noLt.remove("_lt");
        String recomputed = Hashing.sha256Hex(bytes(noLt));
        if (!safeEquals(digest, recomputed)) {
            return new VerificationResult(false, null, "robust", "digest-mismatch", recomputed);
        }

        ObjectNode claims = mapper.convertValue(
                Map.of("v", lt.path("v").asInt(1), "rid", rid, "ts", ts, "digest", digest),
                ObjectNode.class
        );

        boolean ok = sig.verify(bytes(claims), sigB64);
        if (!ok) {
            return new VerificationResult(false, null, "robust", "bad-signature", digest);
        }

        return new VerificationResult(true, rid, "robust", "ok", digest);
    }

    private byte[] bytes(ObjectNode n) {
        try { return mapper.writeValueAsBytes(n); }
        catch (Exception e) { throw new RuntimeException(e); }
    }

    private boolean safeEquals(String a, String b) {
        if (a == null || b == null) return false;
        if (a.length() != b.length()) return false;
        int r = 0;
        for (int i = 0; i < a.length(); i++) {
            r |= a.charAt(i) ^ b.charAt(i);
        }
        return r == 0;
    }

    public record VerificationResult(
            boolean watermarked,
            String partner,
            String mode,
            String reason,
            String digest
    ) {}
}