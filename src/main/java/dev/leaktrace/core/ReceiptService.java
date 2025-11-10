package dev.leaktrace.core;

import dev.leaktrace.config.LeaktraceProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.io.BufferedWriter;
import java.nio.file.*;
import java.time.Instant;
import java.util.*;
import java.util.stream.Stream;

import static java.nio.file.StandardOpenOption.*;

@Service
public final class ReceiptService {

    private final ObjectMapper mapper;
    private final Path file;

    public ReceiptService(ObjectMapper mapper, LeaktraceProperties props) {
        this.mapper = mapper;
        this.file = Path.of(props.getReceiptsFile());
        try {
            Files.createDirectories(file.getParent());
            if (!Files.exists(file)) {
                Files.createFile(file);
            }
        } catch (Exception ignored) {}
    }

    public void append(
            String partnerId,
            String digest,
            String mode,
            String destUrl,
            int httpStatus,
            String requestId
    ) {
        Map<String, Object> line = Map.of(
                "ts", Instant.now().toString(),
                "partner", partnerId,
                "digest", digest,
                "mode", mode,
                "dest", destUrl,
                "status", httpStatus,
                "requestId", requestId
        );

        try (BufferedWriter w = Files.newBufferedWriter(file, CREATE, WRITE, APPEND)) {
            w.write(mapper.writeValueAsString(line));
            w.newLine();
        } catch (Exception e) {
            // don't kill the request path if audit fails, but log in real app
            throw new RuntimeException("failed to write audit receipt", e);
        }
    }

    /**
     * Returns all lines as maps. For bigger files, prefer streaming.
     */
    public List<Map<String,Object>> readAll() {
        try {
            var lines = Files.readAllLines(file);
            List<Map<String,Object>> out = new ArrayList<>();
            for (String line : lines) {
                try {
                    @SuppressWarnings("unchecked")
                    Map<String,Object> parsed = mapper.readValue(line, Map.class);
                    out.add(parsed);
                } catch (Exception ignore) {}
            }
            return out;
        } catch (Exception e) {
            return List.of();
        }
    }

    public Stream<Map<String, Object>> streamAll() {
        try {
            return Files.lines(file).map(l -> {
                try {
                    @SuppressWarnings("unchecked")
                    Map<String,Object> parsed = mapper.readValue(l, Map.class);
                    return parsed;
                } catch (Exception e) {
                    return null;
                }
            }).filter(Objects::nonNull);
        } catch (Exception e) {
            return Stream.empty();
        }
    }
}