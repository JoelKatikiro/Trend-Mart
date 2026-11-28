package com.trendmart.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.trendmart.exception.AuthenticationException;
import com.trendmart.exception.ConflictException;
import com.trendmart.exception.ValidationException;
import com.trendmart.fake.InMemoryCustomerRepository;
import com.trendmart.model.Customer;
import com.trendmart.model.Role;
import com.trendmart.model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AuthServiceTest {

    private InMemoryCustomerRepository repo;
    private AuthService auth;

    @BeforeEach
    void setUp() {
        repo = new InMemoryCustomerRepository();
        auth = new AuthService(repo);
    }

    @Test
    void registerCreatesACustomerWithANormalisedEmail() {
        User user = auth.register("  Asha Rao ", "  Asha@Example.COM ", "Sunny-day-42", " Greater Noida ");

        assertTrue(user instanceof Customer);
        assertEquals(Role.CUSTOMER, user.getRole());
        assertEquals("Asha Rao", user.getFullName());
        assertEquals("asha@example.com", user.getEmail());
        assertEquals("Greater Noida", user.getAddress());
    }

    @Test
    void passwordIsStoredOnlyAsAHash() {
        auth.register("Asha Rao", "asha@example.com", "Sunny-day-42", null);
        String stored = repo.findCredentialsByEmail("asha@example.com").orElseThrow().passwordHash();

        assertNotEquals("Sunny-day-42", stored);
        assertTrue(stored.startsWith("pbkdf2$"));
    }

    @Test
    void duplicateEmailIsRejectedEvenWithDifferentCapitalisation() {
        auth.register("Asha Rao", "asha@example.com", "Sunny-day-42", null);
        assertThrows(ConflictException.class,
            () -> auth.register("Other Asha", "ASHA@example.com", "Another-pass-7", null));
    }

    @Test
    void registerRejectsBadInput() {
        assertThrows(ValidationException.class, () -> auth.register("A", "a@b.co", "Sunny-day-42", null));
        assertThrows(ValidationException.class, () -> auth.register("Asha", "not-an-email", "Sunny-day-42", null));
        assertThrows(ValidationException.class, () -> auth.register("Asha", "a@b.co", "short1", null));
        assertThrows(ValidationException.class, () -> auth.register("Asha", "a@b.co", "onlyletters", null));
        assertThrows(ValidationException.class, () -> auth.register("Asha", "a@b.co", "12345678", null));
        assertThrows(ValidationException.class, () -> auth.register("Asha", null, "Sunny-day-42", null));
        assertThrows(ValidationException.class, () -> auth.register(null, "a@b.co", "Sunny-day-42", null));
        assertTrue(repo.findAll().isEmpty());
    }

    @Test
    void publicRegistrationCanNeverCreateAnAdmin() {
        User user = auth.register("Mallory", "mallory@example.com", "Sunny-day-42", null);
        assertFalse(user.canManageCatalog());
    }

    @Test
    void loginSucceedsWithCorrectCredentialsAndIgnoresEmailCase() {
        User registered = auth.register("Asha Rao", "asha@example.com", "Sunny-day-42", null);
        User loggedIn = auth.login(" ASHA@example.com ", "Sunny-day-42");
        assertEquals(registered.getId(), loggedIn.getId());
    }

    @Test
    void wrongPasswordAndUnknownEmailGiveTheSameError() {
        auth.register("Asha Rao", "asha@example.com", "Sunny-day-42", null);

        AuthenticationException wrongPassword = assertThrows(AuthenticationException.class,
            () -> auth.login("asha@example.com", "Wrong-pass-1"));
        AuthenticationException unknownEmail = assertThrows(AuthenticationException.class,
            () -> auth.login("nobody@example.com", "Sunny-day-42"));

        assertEquals(wrongPassword.getMessage(), unknownEmail.getMessage()); // does not reveal which one was wrong
        assertEquals(401, wrongPassword.getStatus());
    }

    @Test
    void loginWithNullsIsRejectedNotACrash() {
        assertThrows(AuthenticationException.class, () -> auth.login(null, null));
    }

    @Test
    void promotedAccountBehavesAsAdminAfterLogin() {
        User asha = auth.register("Asha Rao", "asha@example.com", "Sunny-day-42", null);
        repo.changeRole(asha.getId(), Role.ADMIN); // same effect as the SQL UPDATE in schema.sql

        assertTrue(auth.login("asha@example.com", "Sunny-day-42").canManageCatalog());
    }

    @Test
    void findUserReturnsTheAccountOrEmpty() {
        User asha = auth.register("Asha Rao", "asha@example.com", "Sunny-day-42", null);
        assertEquals("asha@example.com", auth.findUser(asha.getId()).orElseThrow().getEmail());
        assertTrue(auth.findUser(999).isEmpty());
    }
}
