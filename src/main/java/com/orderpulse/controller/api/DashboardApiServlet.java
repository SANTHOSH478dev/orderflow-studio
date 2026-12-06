package com.orderpulse.controller.api;

import com.orderpulse.controller.BaseServlet;
import com.orderpulse.model.DashboardSummary;
import com.orderpulse.util.JsonUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

@WebServlet(name = "DashboardApiServlet", urlPatterns = {"/api/dashboard/summary"})
public class DashboardApiServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            DashboardSummary summary = orderService().getDashboardSummary(currentUser(req));
            JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, summary);
        } catch (Exception e) {
            handleApiException(resp, e);
        }
    }
}
