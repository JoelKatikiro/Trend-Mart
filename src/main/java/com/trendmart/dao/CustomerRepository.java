package com.trendmart.dao;

import com.trendmart.model.Credentials;
import com.trendmart.model.Role;
import com.trendmart.model.User;
import java.util.Optional;

/** Everything the application needs to do with the customers table. */
public interface CustomerRepository extends Repository<User, Integer> {

    /** Finds an account (with its password hash) by e-mail address, for the login check. */
    Optional<Credentials> findCredentialsByEmail(String email);

    boolean existsByEmail(String email);

    /**
     * Creates an account.
     *
     * @param passwordHash the output of {@code PasswordHasher.hash}, never a plain password
     * @throws com.trendmart.exception.ConflictException if the e-mail is already registered
     */
    User create(String fullName, String email, String passwordHash, String address, Role role);
}
