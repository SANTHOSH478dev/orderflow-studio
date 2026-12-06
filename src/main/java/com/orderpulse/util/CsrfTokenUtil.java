package com.orderpulse.util;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Generates and verifies per-session CSRF tokens using a cryptographically strong RNG
 * and constant-time comparison.
 */
public final class CsrfTokenUtil {

    public static final String SESSION_ATTR = "csrfToken";
    public static final String HEADER_NAME = "X-CSRF-Token";
    public static final String PARAM_NAME = "_csrf";

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private CsrfTokenUtil() {
    }

    public static String getOrCreateToken(HttpSession session) {
        if (session == null) {
            return null;
        }
        Object existing = session.getAttribute(SESSION_ATTR);
        if (existing instanceof String token && !token.isBlank()) {
            return token;
        }
        return rotateToken(session);
    }

    public static String rotateToken(HttpSession session) {
        byte[] bytes = new byte[32];
        SECURE_RANDOM.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        session.setAttribute(SESSION_ATTR, token);
        return token;
    }

    public static boolean isValid(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            return false;
        }
        Object expectedObj = session.getAttribute(SESSION_ATTR);
        if (!(expectedObj instanceof String expected) || expected.isBlank()) {
            return false;
        }
        String supplied = request.getHeader(HEADER_NAME);
        if (supplied == null || supplied.isBlank()) {
            supplied = request.getParameter(PARAM_NAME);
        }
        if (supplied == null || supplied.isBlank()) {
            return false;
        }
        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                supplied.getBytes(StandardCharsets.UTF_8)
        );
    }
}
