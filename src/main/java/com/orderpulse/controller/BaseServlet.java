package com.orderpulse.controller;

import com.orderpulse.config.AppContextListener;
import com.orderpulse.exception.AppException;
import com.orderpulse.filter.AuthenticationFilter;
import com.orderpulse.model.User;
import com.orderpulse.service.AuthService;
import com.orderpulse.service.OrderService;
import com.orderpulse.service.TelemetryService;
import com.orderpulse.util.JsonUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.sql.DataSource;
import java.io.IOException;

/**
 * Shared base servlet providing access to application services and consistent error handling.
 */
public abstract class BaseServlet extends HttpServlet {

    private static final Logger log = LoggerFactory.getLogger(BaseServlet.class);

    protected AuthService authService() {
        return (AuthService) getServletContext().getAttribute(AppContextListener.ATTR_AUTH_SERVICE);
    }

    protected OrderService orderService() {
        return (OrderService) getServletContext().getAttribute(AppContextListener.ATTR_ORDER_SERVICE);
    }

    protected TelemetryService telemetryService() {
        return (TelemetryService) getServletContext().getAttribute(AppContextListener.ATTR_TELEMETRY_SERVICE);
    }

    protected DataSource dataSource() {
        return (DataSource) getServletContext().getAttribute(AppContextListener.ATTR_DATA_SOURCE);
    }

    protected boolean isDemoMode() {
        Object attr = getServletContext().getAttribute(AppContextListener.ATTR_DEMO_MODE);
        return Boolean.TRUE.equals(attr);
    }

    protected User currentUser(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        if (session == null) {
            return null;
        }
        Object user = session.getAttribute(AuthenticationFilter.SESSION_USER_ATTR);
        return user instanceof User u ? u : null;
    }

    protected void forwardJsp(HttpServletRequest req, HttpServletResponse resp, String jspName)
            throws ServletException, IOException {
        req.getRequestDispatcher("/WEB-INF/jsp/" + jspName).forward(req, resp);
    }

    protected void handleWebException(HttpServletRequest req, HttpServletResponse resp, Exception e)
            throws IOException {
        if (e instanceof AppException appEx) {
            if (appEx.getHttpStatus() >= 500) {
                log.error("Web request failed ({}): {}", appEx.getHttpStatus(), appEx.getMessage(), appEx);
            } else {
                log.warn("Web request error ({}): {}", appEx.getHttpStatus(), appEx.getMessage());
            }
            req.setAttribute("errorMessage", appEx.getMessage());
            resp.sendError(appEx.getHttpStatus(), appEx.getMessage());
        } else {
            log.error("Unexpected error handling web request", e);
            req.setAttribute("errorMessage", "An unexpected error occurred. Please try again later.");
            resp.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "An unexpected error occurred.");
        }
    }

    protected void handleApiException(HttpServletResponse resp, Exception e) throws IOException {
        if (e instanceof AppException appEx) {
            if (appEx.getHttpStatus() >= 500) {
                log.error("API request failed ({}): {}", appEx.getHttpStatus(), appEx.getMessage(), appEx);
            } else {
                log.warn("API client error ({}): {}", appEx.getHttpStatus(), appEx.getMessage());
            }
            JsonUtil.writeError(resp, appEx.getHttpStatus(), appEx.getMessage());
        } else {
            log.error("Unexpected error handling API request", e);
            JsonUtil.writeError(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    "An unexpected internal error occurred.");
        }
    }
}
