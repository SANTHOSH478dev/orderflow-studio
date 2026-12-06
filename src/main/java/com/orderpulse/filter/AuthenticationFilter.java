package com.orderpulse.filter;

import com.orderpulse.util.JsonUtil;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.Set;

/**
 * Enforces authentication on all protected JSP and API endpoints.
 * Public endpoints: /login, /register, /health, /assets/*, /api/auth/login, /api/auth/register.
 */
public class AuthenticationFilter implements Filter {

    public static final String SESSION_USER_ATTR = "currentUser";

    private static final Set<String> PUBLIC_EXACT_PATHS = Set.of(
            "/",
            "/login",
            "/register",
            "/health",
            "/api/auth/login",
            "/api/auth/register",
            "/api/auth/csrf"
    );

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;

        String path = req.getRequestURI().substring(req.getContextPath().length());
        if (isPublicPath(path)) {
            chain.doFilter(request, response);
            return;
        }

        HttpSession session = req.getSession(false);
        boolean authenticated = session != null && session.getAttribute(SESSION_USER_ATTR) != null;

        if (!authenticated) {
            if (path.startsWith("/api/")) {
                JsonUtil.writeError(resp, HttpServletResponse.SC_UNAUTHORIZED,
                        "Authentication required. Please sign in.");
            } else {
                resp.sendRedirect(req.getContextPath() + "/login");
            }
            return;
        }

        chain.doFilter(request, response);
    }

    private boolean isPublicPath(String path) {
        return PUBLIC_EXACT_PATHS.contains(path) || path.startsWith("/assets/");
    }
}
