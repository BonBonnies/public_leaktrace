package dev.leaktrace.http;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

import java.util.concurrent.atomic.AtomicReference;

@RestController
@RequestMapping("/api/v1/sink")
public class SinkController {

    private final AtomicReference<String> lastBody = new AtomicReference<>("");

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.TEXT_PLAIN_VALUE)
    public String receive(@RequestBody String body) {
        lastBody.set(body);
        return "ok";
    }

    @GetMapping(path = "/last", produces = MediaType.APPLICATION_JSON_VALUE)
    public String last() {
        return lastBody.get();
    }
}
