package com.trendmart.service;

import com.trendmart.dao.CustomerRepository;
import com.trendmart.exception.AuthenticationException;
import com.trendmart.exception.ConflictException;
import com.trendmart.exception.ValidationException;
import com.trendmart.model.Credentials;
import com.trendmart.model.Role;
import com.trendmart.model.User;
import com.trendmart.util.PasswordHasher;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

/** Registration and login rules. Passwords are only ever handled as PBKDF2 hashes. */
public class AuthService {

    /** Deliberately simple: one "@", no spaces, a dot in the domain. */
    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final int MIN_PASSWORD_LENGTH = 8;

    /**
     * Hash of a throw-away password. When the e-mail is unknown we still verify against this,
     * so "unknown e-mail" and "wrong password" take about the same time and give the same message.
     */
    private static final String DUMMY_HASH = PasswordHasher.hash("not-a-real-password-1");

    private final CustomerRepository customers;

    public AuthService(CustomerRepository customers) {
        this.customers = customers;
    }

    /**
     * Creates a customer account. Public registration can only ever create a {@link Role#CUSTOMER};
     * an administrator is created by changing the role in the database.
     */
    public User register(String fullName, String email, String password, String address) {
        String cleanName = fullName == null ? "" : fullName.trim();
        if (cleanName.length() < 2 || cleanName.length() > 100) {
            throw new ValidationException("Name must be between 2 and 100 characters");
        }
        String cleanEmail = normalizeEmail(email);
        if (cleanEmail.length() > 150 || !EMAIL.matcher(cleanEmail).matches()) {
            throw new ValidationException("Please enter a valid e-mail address");
        }
        validatePassword(password);
        if (address != null && address.length() > 255) {
            throw new ValidationException("Address must be at most 255 characters");
        }
        if (customers.existsByEmail(cleanEmail)) {
            throw new ConflictException("That e-mail address is already registered");
        }
        String cleanAddress = address == null || address.isBlank() ? null : address.trim();
        return customers.create(cleanName, cleanEmail, PasswordHasher.hash(password), cleanAddress, Role.CUSTOMER);
    }

    /**
     * Checks credentials.
     *
     * @throws AuthenticationException with one generic message for every kind of failure
     */
    public User login(String email, String password) {
        Credentials stored = customers.findCredentialsByEmail(normalizeEmail(email)).orElse(null);
        String hash = stored == null ? DUMMY_HASH : stored.passwordHash();
        boolean passwordOk = PasswordHasher.verify(password, hash);
        if (stored == null || !passwordOk) {
            throw new AuthenticationException("Invalid e-mail or password");
        }
        return stored.user();
    }

    /** Loads the account behind a session; empty if it has since been removed. */
    public Optional<User> findUser(int id) {
        return customers.findById(id);
    }

    // ---------------------------------------------------------------- helpers

    private static String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }

    private static void validatePassword(String password) {
        if (password == null || password.length() < MIN_PASSWORD_LENGTH) {
            throw new ValidationException("Password must be at least " + MIN_PASSWORD_LENGTH + " characters");
        }
        if (password.length() > 128) {
            throw new ValidationException("Password must be at most 128 characters");
        }
        boolean hasLetter = password.chars().anyMatch(Character::isLetter);
        boolean hasDigit = password.chars().anyMatch(Character::isDigit);
        if (!hasLetter || !hasDigit) {
            throw new ValidationException("Password must contain at least one letter and one number");
        }
    }
}
