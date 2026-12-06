package com.orderpulse.dao;

import com.orderpulse.model.User;
import java.util.Optional;

/**
 * Data access contract for user accounts.
 * Defined as an interface so services can be unit tested with Mockito.
 */
public interface UserDao {

    Optional<User> findByEmail(String email);

    Optional<User> findById(long id);

    User create(User user);

    long countAll();
}
