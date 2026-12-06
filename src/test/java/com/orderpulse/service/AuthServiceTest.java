package com.orderpulse.service;

import com.orderpulse.dao.UserDao;
import com.orderpulse.exception.ValidationException;
import com.orderpulse.model.Role;
import com.orderpulse.model.User;
import com.orderpulse.util.PasswordUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserDao userDao;

    @Mock
    private TelemetryService telemetryService;

    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(userDao, telemetryService);
    }

    @Test
    void registerHashesPasswordAndAssignsUserRole() {
        when(userDao.findByEmail("jane@example.com")).thenReturn(Optional.empty());
        when(userDao.create(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(10L);
            return u;
        });

        User created = authService.register("Jane Doe", "Jane@Example.com", "StrongPass1");

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userDao).create(captor.capture());

        User saved = captor.getValue();
        assertEquals(Role.USER, saved.getRole());
        assertEquals("jane@example.com", saved.getEmail());
        assertNotEquals("StrongPass1", saved.getPasswordHash());
        assertTrue(PasswordUtil.verify("StrongPass1", saved.getPasswordHash()));
        assertEquals(10L, created.getId());
    }

    @Test
    void registerRejectsDuplicateEmail() {
        User existing = new User();
        existing.setEmail("jane@example.com");
        when(userDao.findByEmail("jane@example.com")).thenReturn(Optional.of(existing));

        assertThrows(ValidationException.class,
                () -> authService.register("Jane Doe", "jane@example.com", "StrongPass1"));
    }

    @Test
    void authenticateSucceedsWithValidPassword() {
        User user = new User();
        user.setId(1L);
        user.setEmail("user@orderpulse.demo");
        user.setRole(Role.USER);
        user.setPasswordHash(PasswordUtil.hash("User@123"));

        when(userDao.findByEmail("user@orderpulse.demo")).thenReturn(Optional.of(user));

        Optional<User> result = authService.authenticate("user@orderpulse.demo", "User@123");
        assertTrue(result.isPresent());
        assertEquals(1L, result.get().getId());
    }

    @Test
    void authenticateTracksLoginFailedOnWrongPassword() {
        User user = new User();
        user.setEmail("user@orderpulse.demo");
        user.setPasswordHash(PasswordUtil.hash("User@123"));

        when(userDao.findByEmail("user@orderpulse.demo")).thenReturn(Optional.of(user));

        Optional<User> result = authService.authenticate("user@orderpulse.demo", "WrongPass");
        assertTrue(result.isEmpty());
        verify(telemetryService).trackLoginFailed();
    }
}
