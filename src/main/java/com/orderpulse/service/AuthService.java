package com.orderpulse.service;

import com.orderpulse.dao.UserDao;
import com.orderpulse.exception.ValidationException;
import com.orderpulse.model.Role;
import com.orderpulse.model.User;
import com.orderpulse.util.PasswordUtil;
import com.orderpulse.util.ValidationUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Optional;

/**
 * Handles user registration, authentication, and password verification.
 */
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final UserDao userDao;
    private final TelemetryService telemetryService;

    public AuthService(UserDao userDao, TelemetryService telemetryService) {
        this.userDao = userDao;
        this.telemetryService = telemetryService;
    }

    public User register(String name, String email, String password) {
        String validName = ValidationUtil.requireNonBlank(name, "Full name", 100);
        String validEmail = ValidationUtil.requireValidEmail(email);
        String validPassword = ValidationUtil.requireValidPassword(password);

        if (userDao.findByEmail(validEmail).isPresent()) {
            throw new ValidationException("An account with this email already exists.");
        }

        User newUser = new User();
        newUser.setName(validName);
        newUser.setEmail(validEmail);
        newUser.setPasswordHash(PasswordUtil.hash(validPassword));
        newUser.setRole(Role.USER); // Self-registration always assigns standard USER role

        User created = userDao.create(newUser);
        log.info("New user registered: userId={}, role={}", created.getId(), created.getRole());
        return created;
    }

    public Optional<User> authenticate(String email, String password) {
        if (email == null || email.isBlank() || password == null || password.isEmpty()) {
            telemetryService.trackLoginFailed();
            return Optional.empty();
        }

        String normalizedEmail = email.trim().toLowerCase();
        Optional<User> userOpt = userDao.findByEmail(normalizedEmail);
        if (userOpt.isEmpty() || !PasswordUtil.verify(password, userOpt.get().getPasswordHash())) {
            log.warn("Authentication failed for an account attempt");
            telemetryService.trackLoginFailed();
            return Optional.empty();
        }

        User user = userOpt.get();
        log.info("User authenticated successfully: userId={}, role={}", user.getId(), user.getRole());
        return Optional.of(user);
    }
}
