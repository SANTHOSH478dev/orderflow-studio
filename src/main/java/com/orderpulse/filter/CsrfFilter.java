package com.orderpulse.filter;

import com.orderpulse.util.CsrfTokenUtil;
import com.orderpulse.util.JsonUtil;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.Set;

/**
 * Validates per-session CSRF tokens on every state-changing HTTP request (POST, PUT, PATCH, DELETE).
 * Tokens can be passed via the 'X-CSRF-Token' header (AJAX/REST) or '_csrf' form parameter (JSP).
 */
public class CsrfFilter implements Filter {

    private static final Logger log = LoggerFactory.getLogger(CsrfFilter.class);
    private static final Set<String> SAFE_METHODS = Set.of("GET", "HEAD", "OPTIONS");
    private static final Set<String> CSRF_EXEMPT_PATHS = Set.of(
            "/api/auth/login",
            "/api/auth/register"
    );

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;

        String method = req.getMethod().toUpperCase();
        String path = req.getRequestURI().substring(req.getContextPath().length());

        if (SAFE_METHODS.contains(method) || CSRF_EXEMPT_PATHS.contains(path)) {
            if ("GET".equals(method) && !path.startsWith("/assets/")) {
                // Ensure a CSRF token exists in session before rendering forms
                CsrfTokenUtil.getOrCreateToken(req.getSession(true));
            }
            chain.doFilter(request, response);
            return;
        }

        if (!CsrfTokenUtil.isValid(req)) {
            log.warn("Blocked request with invalid/missing CSRF token: {} {}", method, path);
            if (path.startsWith("/api/")) {
                JsonUtil.writeError(resp, HttpServletResponse.SC_FORBIDDEN,
                        "Invalid or missing CSRF token.");
            } else {
                resp.sendError(HttpServletResponse.SC_FORBIDDEN, "Invalid or missing CSRF token.");
            }
            return;
        }

        chain.doFilter(request, response);
    }
}
