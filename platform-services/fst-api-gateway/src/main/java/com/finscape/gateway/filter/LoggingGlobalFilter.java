package com.finscape.gateway.filter;

import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.time.Instant;

/**
 * Structured request/response logging filter.
 * Replaces the Zuul PostFilter logging behavior.
 *
 * @author Naresh
 * @company Finscape Technologies
 */
@Component
@Slf4j
public class LoggingGlobalFilter implements GlobalFilter, Ordered {

    @Override
    public int getOrder() {
        return -90;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        long start = Instant.now().toEpochMilli();
        String path = exchange.getRequest().getPath().value();
        String method = exchange.getRequest().getMethod().name();

        log.info("[FST-GATEWAY] --> {} {}", method, path);

        return chain.filter(exchange).doFinally(signal -> {
            long elapsed = Instant.now().toEpochMilli() - start;
            int statusCode = exchange.getResponse().getStatusCode() != null
                ? exchange.getResponse().getStatusCode().value() : 0;
            log.info("[FST-GATEWAY] <-- {} {} | status={} | {}ms", method, path, statusCode, elapsed);
        });
    }
}
