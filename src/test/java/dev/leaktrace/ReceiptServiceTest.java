package dev.leaktrace;

import com.fasterxml.jackson.databind.ObjectMapper;
import dev.leaktrace.config.LeaktraceProperties;
import dev.leaktrace.core.ReceiptService;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;

import static org.junit.jupiter.api.Assertions.*;

class ReceiptServiceTest {

    @Test
    void writesAndReadsJson() throws Exception {
        var tmpDir = Files.createTempDirectory("leaktrace-test");
        var receiptsFile = tmpDir.resolve("receipts.jsonl");

        var props = new LeaktraceProperties();
        props.setReceiptsFile(receiptsFile.toString());

        var svc = new ReceiptService(new ObjectMapper(), props);

        svc.append("p1", "sha256:a", "robust", "http://dest", 200, "req-1");
        svc.append("p1", "sha256:b", "robust", "http://dest", 500, "req-2");

        var all = svc.readAll();
        assertEquals(2, all.size());
        assertEquals("p1", all.getFirst().get("partner"));
    }
}
