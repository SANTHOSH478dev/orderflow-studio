package com.orderpulse.controller.web;

import com.orderpulse.controller.BaseServlet;
import com.orderpulse.model.DashboardSummary;
import com.orderpulse.model.User;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

@WebServlet(name = "DashboardServlet", urlPatterns = {"/dashboard"})
public class DashboardServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        try {
            User user = currentUser(req);
            DashboardSummary summary = orderService().getDashboardSummary(user);
            req.setAttribute("summary", summary);
            req.setAttribute("activeNav", "dashboard");
            forwardJsp(req, resp, "dashboard.jsp");
        } catch (Exception e) {
            handleWebException(req, resp, e);
        }
    }
}
