package dev.leaktrace.http;

import dev.leaktrace.config.LeaktraceProperties;
import dev.leaktrace.core.ReceiptService;
import org.springframework.http.MediaType;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.Comparator;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/audit")
public class AuditController {

    private final ReceiptService receipts;
    private final String adminKey;

    public AuditController(ReceiptService receipts, LeaktraceProperties props) {
        this.receipts = receipts;
        this.adminKey = props.getAdminKey();
    }

    @GetMapping(
            path = "/search",
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public List<Map<String,Object>> search(
            @RequestHeader("X-Admin-Key") String provided,
            @RequestParam String partner
    ) {
        if (!adminKey.equals(provided)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "invalid admin key");
        }

        return receipts.streamAll()
                .filter(rec -> partner.equals(rec.get("partner")))
                .sorted(Comparator.comparing(rec -> String.valueOf(rec.get("ts")), Comparator.reverseOrder()))
                .limit(50)
                .toList();
    }
}