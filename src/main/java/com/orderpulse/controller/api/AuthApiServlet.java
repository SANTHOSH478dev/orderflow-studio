package com.orderpulse.controller.api;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.orderpulse.controller.BaseServlet;
import com.orderpulse.exception.ValidationException;
import com.orderpulse.filter.AuthenticationFilter;
import com.orderpulse.model.User;
import com.orderpulse.util.CsrfTokenUtil;
import com.orderpulse.util.JsonUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

@WebServlet(name = "AuthApiServlet", urlPatterns = {"/api/auth/*"})
public class AuthApiServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String pathInfo = req.getPathInfo();
        if ("/csrf".equals(pathInfo)) {
            String token = CsrfTokenUtil.getOrCreateToken(req.getSession(true));
            JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, Map.of("csrfToken", token));
            return;
        }
        JsonUtil.writeError(resp, HttpServletResponse.SC_NOT_FOUND, "Endpoint not found.");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String pathInfo = req.getPathInfo();
        try {
            if ("/login".equals(pathInfo)) {
                handleLogin(req, resp);
            } else if ("/register".equals(pathInfo)) {
                handleRegister(req, resp);
            } else if ("/logout".equals(pathInfo)) {
                HttpSession session = req.getSession(false);
                if (session != null) {
                    session.invalidate();
                }
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, Map.of("message", "Signed out."));
            } else {
                JsonUtil.writeError(resp, HttpServletResponse.SC_NOT_FOUND, "Endpoint not found.");
            }
        } catch (JsonProcessingException e) {
            JsonUtil.writeError(resp, HttpServletResponse.SC_BAD_REQUEST, "Invalid JSON request body.");
        } catch (Exception e) {
            handleApiException(resp, e);
        }
    }

    private void handleLogin(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        LoginRequest body = JsonUtil.readBody(req, LoginRequest.class);
        if (body == null) {
            throw new ValidationException("Request body is required.");
        }

        Optional<User> userOpt = authService().authenticate(body.email(), body.password());
        if (userOpt.isEmpty()) {
            JsonUtil.writeError(resp, HttpServletResponse.SC_UNAUTHORIZED, "Invalid email or password.");
            return;
        }

        HttpSession oldSession = req.getSession(false);
        if (oldSession != null) {
            oldSession.invalidate();
        }
        HttpSession newSession = req.getSession(true);
        req.changeSessionId();
        newSession.setAttribute(AuthenticationFilter.SESSION_USER_ATTR, userOpt.get());
        String csrfToken = CsrfTokenUtil.rotateToken(newSession);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("user", userOpt.get());
        result.put("csrfToken", csrfToken);
        JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, result);
    }

    private void handleRegister(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        RegisterRequest body = JsonUtil.readBody(req, RegisterRequest.class);
        if (body == null) {
            throw new ValidationException("Request body is required.");
        }
        User created = authService().register(body.name(), body.email(), body.password());
        JsonUtil.writeJson(resp, HttpServletResponse.SC_CREATED, created);
    }

    private record LoginRequest(String email, String password) {
    }

    private record RegisterRequest(String name, String email, String password) {
    }
}
