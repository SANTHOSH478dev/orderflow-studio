package com.orderpulse.controller.web;

import com.orderpulse.controller.BaseServlet;
import com.orderpulse.exception.ValidationException;
import com.orderpulse.util.CsrfTokenUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

@WebServlet(name = "RegisterServlet", urlPatterns = {"/register"})
public class RegisterServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        if (currentUser(req) != null) {
            resp.sendRedirect(req.getContextPath() + "/dashboard");
            return;
        }
        CsrfTokenUtil.getOrCreateToken(req.getSession(true));
        forwardJsp(req, resp, "register.jsp");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String name = req.getParameter("name");
        String email = req.getParameter("email");
        String password = req.getParameter("password");
        String confirmPassword = req.getParameter("confirmPassword");

        try {
            if (password == null || !password.equals(confirmPassword)) {
                throw new ValidationException("Passwords do not match.");
            }
            authService().register(name, email, password);
            resp.sendRedirect(req.getContextPath() + "/login?registered=true");
        } catch (ValidationException e) {
            req.setAttribute("error", e.getMessage());
            req.setAttribute("nameValue", name);
            req.setAttribute("emailValue", email);
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            forwardJsp(req, resp, "register.jsp");
        } catch (Exception e) {
            handleWebException(req, resp, e);
        }
    }
}
