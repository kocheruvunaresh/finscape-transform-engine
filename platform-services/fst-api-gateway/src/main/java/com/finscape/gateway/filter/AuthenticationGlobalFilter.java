package com.finscape.gateway.filter;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.List;

/**
 * Global pre-filter: validates Bearer token via OAuth introspection endpoint.
 * Replaces Zuul PreFilter (IP whitelist + OAuth validation logic preserved).
 *
 * @author Naresh
 * @company Finscape Technologies
 */
@Component
@Slf4j
public class AuthenticationGlobalFilter implements GlobalFilter, Ordered {

    @Value("${gateway.admin-url:http://localhost:8092/authmanager}")
    private String adminUrl;

    @Value("${gateway.whitelist.enabled:false}")
    private boolean whitelistEnabled;

    @Value("${gateway.whitelist.ips:}")
    private List<String> whitelistedIps;

    private final WebClient webClient;

    public AuthenticationGlobalFilter(WebClient.Builder webClientBuilder) {
        this.webClient = webClientBuilder.build();
    }

    @Override
    public int getOrder() {
        return -100;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String path = exchange.getRequest().getPath().value();

        // Skip auth for health checks and Eureka paths
        if (isPublicPath(path)) {
            return chain.filter(exchange);
        }

        // IP whitelist validation (optional, controlled by config)
        if (whitelistEnabled) {
            String clientIp = resolveClientIp(exchange);
            if (!whitelistedIps.contains(clientIp)) {
                log.warn("Blocked request from non-whitelisted IP: {}", clientIp);
                return rejectRequest(exchange, HttpStatus.FORBIDDEN, "IP not whitelisted");
            }
        }

        // OAuth Bearer token validation
        String authHeader = exchange.getRequest().getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return rejectRequest(exchange, HttpStatus.UNAUTHORIZED, "Missing or invalid Authorization header");
        }

        String token = authHeader.substring(7);
        return validateToken(token)
            .flatMap(valid -> {
                if (valid) {
                    return chain.filter(exchange);
                }
                return rejectRequest(exchange, HttpStatus.UNAUTHORIZED, "Invalid or expired token");
            })
            .onErrorResume(ex -> {
                log.error("Token validation error: {}", ex.getMessage());
                return rejectRequest(exchange, HttpStatus.UNAUTHORIZED, "Token validation failed");
            });
    }

    private Mono<Boolean> validateToken(String token) {
        return webClient.get()
            .uri(adminUrl + "/oauth/check_token?token=" + token)
            .retrieve()
            .bodyToMono(String.class)
            .map(body -> body.contains("\"active\":true"))
            .onErrorReturn(false);
    }

    private Mono<Void> rejectRequest(ServerWebExchange exchange, HttpStatus status, String message) {
        exchange.getResponse().setStatusCode(status);
        exchange.getResponse().getHeaders().setContentType(MediaType.APPLICATION_JSON);
        byte[] bytes = ("{\"error\":\"" + message + "\"}").getBytes();
        var buffer = exchange.getResponse().bufferFactory().wrap(bytes);
        return exchange.getResponse().writeWith(Mono.just(buffer));
    }

    private String resolveClientIp(ServerWebExchange exchange) {
        String forwarded = exchange.getRequest().getHeaders().getFirst("X-Forwarded-For");
        if (forwarded != null && !forwarded.isEmpty()) {
            return forwarded.split(",")[0].trim();
        }
        var remoteAddr = exchange.getRequest().getRemoteAddress();
        return remoteAddr != null ? remoteAddr.getAddress().getHostAddress() : "unknown";
    }

    private boolean isPublicPath(String path) {
        return path.contains("/actuator/health")
            || path.contains("/eureka")
            || path.contains("/oauth/token");
    }
}
