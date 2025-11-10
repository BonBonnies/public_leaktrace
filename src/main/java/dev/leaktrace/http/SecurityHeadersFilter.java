package dev.leaktrace.http;

import org.springframework.http.HttpHeaders;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

@Component
public class SecurityHeadersFilter implements WebFilter {
    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        ServerHttpResponse res = exchange.getResponse();
        HttpHeaders h = res.getHeaders();

        h.add("X-Content-Type-Options", "nosniff");
        h.add("X-Frame-Options", "DENY");
        h.add("Referrer-Policy", "no-referrer");

        String path = exchange.getRequest().getURI().getPath();
        if (path.startsWith("/demo") || path.startsWith("/api/v1/simulate")) {
            h.add("Content-Security-Policy",
                    "default-src 'self'; style-src 'self' 'unsafe-inline'; script-src 'self' 'unsafe-inline';");
        } else {
            h.add("Content-Security-Policy",
                    "default-src 'self'; style-src 'self'; script-src 'self';");
        }

        return chain.filter(exchange);
    }
}