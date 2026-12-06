package com.orderpulse.controller.web;

import com.orderpulse.controller.BaseServlet;
import com.orderpulse.filter.AuthenticationFilter;
import com.orderpulse.model.User;
import com.orderpulse.util.CsrfTokenUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.Optional;

@WebServlet(name = "LoginServlet", urlPatterns = {"/login"})
public class LoginServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        if (currentUser(req) != null) {
            resp.sendRedirect(req.getContextPath() + "/dashboard");
            return;
        }
        CsrfTokenUtil.getOrCreateToken(req.getSession(true));
        forwardJsp(req, resp, "login.jsp");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String email = req.getParameter("email");
        String password = req.getParameter("password");

        try {
            Optional<User> userOpt = authService().authenticate(email, password);
            if (userOpt.isEmpty()) {
                req.setAttribute("error", "Invalid email or password.");
                req.setAttribute("emailValue", email);
                resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                forwardJsp(req, resp, "login.jsp");
                return;
            }

            // Session fixation protection: invalidate old session, create fresh one, rotate ID & CSRF token
            HttpSession oldSession = req.getSession(false);
            if (oldSession != null) {
                oldSession.invalidate();
            }
            HttpSession newSession = req.getSession(true);
            req.changeSessionId();
            newSession.setAttribute(AuthenticationFilter.SESSION_USER_ATTR, userOpt.get());
            CsrfTokenUtil.rotateToken(newSession);

            resp.sendRedirect(req.getContextPath() + "/dashboard");
        } catch (Exception e) {
            handleWebException(req, resp, e);
        }
    }
}
