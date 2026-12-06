package com.orderpulse.dao;

import com.orderpulse.exception.ValidationException;
import com.orderpulse.model.Role;
import com.orderpulse.model.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Optional;

/**
 * JDBC implementation of UserDao using PreparedStatement for all queries.
 */
public class JdbcUserDao implements UserDao {

    private static final Logger log = LoggerFactory.getLogger(JdbcUserDao.class);

    private static final String SQL_FIND_BY_EMAIL =
            "SELECT id, name, email, password_hash, role, created_at FROM users WHERE LOWER(email) = LOWER(?)";

    private static final String SQL_FIND_BY_ID =
            "SELECT id, name, email, password_hash, role, created_at FROM users WHERE id = ?";

    private static final String SQL_INSERT_USER =
            "INSERT INTO users (name, email, password_hash, role) VALUES (?, ?, ?, ?)";

    private static final String SQL_COUNT_ALL =
            "SELECT COUNT(*) FROM users";

    private final DataSource dataSource;

    public JdbcUserDao(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public Optional<User> findByEmail(String email) {
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_FIND_BY_EMAIL)) {
            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            log.error("Error finding user by email", e);
            throw JdbcHelper.translateSqlException("Unable to look up user account.", e);
        }
    }

    @Override
    public Optional<User> findById(long id) {
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_FIND_BY_ID)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            log.error("Error finding user by id={}", id, e);
            throw JdbcHelper.translateSqlException("Unable to look up user account.", e);
        }
    }

    @Override
    public User create(User user) {
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_INSERT_USER, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, user.getName());
            ps.setString(2, user.getEmail());
            ps.setString(3, user.getPasswordHash());
            ps.setString(4, user.getRole().name());

            int affected = ps.executeUpdate();
            if (affected == 0) {
                throw new IllegalStateException("Creating user failed, no rows affected.");
            }

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    long generatedId = keys.getLong(1);
                    return findById(generatedId).orElseGet(() -> {
                        user.setId(generatedId);
                        return user;
                    });
                }
                throw new IllegalStateException("Creating user failed, no ID obtained.");
            }
        } catch (SQLException e) {
            // 23000 / 23505 = unique constraint violation (duplicate email)
            if (e.getSQLState() != null && e.getSQLState().startsWith("23")) {
                throw new ValidationException("An account with this email already exists.");
            }
            log.error("Error creating user", e);
            throw JdbcHelper.translateSqlException("Unable to create user account.", e);
        }
    }

    @Override
    public long countAll() {
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_COUNT_ALL);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getLong(1) : 0L;
        } catch (SQLException e) {
            log.error("Error counting users", e);
            throw JdbcHelper.translateSqlException("Unable to check user count.", e);
        }
    }

    private User mapRow(ResultSet rs) throws SQLException {
        User user = new User();
        user.setId(rs.getLong("id"));
        user.setName(rs.getString("name"));
        user.setEmail(rs.getString("email"));
        user.setPasswordHash(rs.getString("password_hash"));
        user.setRole(Role.fromString(rs.getString("role")));
        user.setCreatedAt(JdbcHelper.toLocalDateTime(rs.getTimestamp("created_at")));
        return user;
    }
}
