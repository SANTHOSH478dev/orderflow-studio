package com.orderpulse.config;

import com.orderpulse.dao.JdbcOrderDao;
import com.orderpulse.dao.JdbcUserDao;
import com.orderpulse.dao.OrderDao;
import com.orderpulse.dao.UserDao;
import com.orderpulse.service.AuthService;
import com.orderpulse.service.OrderService;
import com.orderpulse.service.TelemetryService;
import com.orderpulse.util.DataSourceFactory;
import com.zaxxer.hikari.HikariDataSource;
import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Application startup and shutdown hook.
 * Creates shared singletons (HikariDataSource, DAOs, Services) once when Tomcat deploys the WAR,
 * stores them in ServletContext, and cleanly closes the pool on shutdown.
 */
@WebListener
public class AppContextListener implements ServletContextListener {

    private static final Logger log = LoggerFactory.getLogger(AppContextListener.class);

    public static final String ATTR_DATA_SOURCE = "orderpulse.dataSource";
    public static final String ATTR_AUTH_SERVICE = "orderpulse.authService";
    public static final String ATTR_ORDER_SERVICE = "orderpulse.orderService";
    public static final String ATTR_TELEMETRY_SERVICE = "orderpulse.telemetryService";
    public static final String ATTR_DEMO_MODE = "orderpulse.demoMode";

    private HikariDataSource dataSource;

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        ServletContext ctx = sce.getServletContext();
        log.info("Starting OrderPulse application initialization...");

        try {
            dataSource = DataSourceFactory.createFromEnvironment();
            ctx.setAttribute(ATTR_DATA_SOURCE, dataSource);

            TelemetryService telemetryService = new TelemetryService();
            UserDao userDao = new JdbcUserDao(dataSource);
            OrderDao orderDao = new JdbcOrderDao(dataSource);

            AuthService authService = new AuthService(userDao, telemetryService);
            OrderService orderService = new OrderService(orderDao, telemetryService);

            ctx.setAttribute(ATTR_TELEMETRY_SERVICE, telemetryService);
            ctx.setAttribute(ATTR_AUTH_SERVICE, authService);
            ctx.setAttribute(ATTR_ORDER_SERVICE, orderService);

            boolean demoMode = "true".equalsIgnoreCase(System.getenv("DEMO_MODE"))
                    || "true".equalsIgnoreCase(System.getProperty("DEMO_MODE"));
            ctx.setAttribute(ATTR_DEMO_MODE, demoMode);

            log.info("OrderPulse initialization completed (DEMO_MODE={}).", demoMode);
        } catch (Exception e) {
            log.error("Failed to initialize OrderPulse application context", e);
            throw new IllegalStateException("OrderPulse startup failed", e);
        }
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        log.info("Shutting down OrderPulse application...");
        if (dataSource != null && !dataSource.isClosed()) {
            dataSource.close();
            log.info("HikariDataSource closed cleanly.");
        }
    }
}
