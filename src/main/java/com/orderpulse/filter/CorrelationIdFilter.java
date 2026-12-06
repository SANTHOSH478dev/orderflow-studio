package com.orderpulse.filter;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;

import java.io.IOException;
import java.util.UUID;

/**
 * Assigns a correlation ID to every request, stores it in SLF4J MDC for log tracing,
 * returns it in X-Correlation-ID, and logs request timing.
 */
public class CorrelationIdFilter implements Filter {

    private static final Logger log = LoggerFactory.getLogger(CorrelationIdFilter.class);
    private static final String HEADER_CORRELATION_ID = "X-Correlation-ID";
    private static final String MDC_KEY = "correlationId";

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;

        String correlationId = sanitizeCorrelationId(req.getHeader(HEADER_CORRELATION_ID));
        if (correlationId == null) {
            correlationId = UUID.randomUUID().toString().substring(0, 8);
        }

        MDC.put(MDC_KEY, correlationId);
        resp.setHeader(HEADER_CORRELATION_ID, correlationId);
        long startNanos = System.nanoTime();

        try {
            chain.doFilter(request, response);
        } finally {
            long durationMs = (System.nanoTime() - startNanos) / 1_000_000L;
            String uri = req.getRequestURI();
            if (!uri.contains("/assets/")) {
                log.info("HTTP {} {} -> status={} durationMs={}",
                        req.getMethod(), uri, resp.getStatus(), durationMs);
            }
            MDC.remove(MDC_KEY);
        }
    }

    private String sanitizeCorrelationId(String header) {
        if (header == null || header.isBlank()) {
            return null;
        }
        String trimmed = header.trim();
        if (trimmed.length() <= 64 && trimmed.matches("^[A-Za-z0-9_-]+$")) {
            return trimmed;
        }
        return null;
    }
}
