package com.trendmart.model;

/**
 * A user together with the stored password hash. Only the login code path ever sees this;
 * it is never sent to the browser.
 */
public record Credentials(User user, String passwordHash) {
}
