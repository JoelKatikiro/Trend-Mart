package com.trendmart.security;

import com.trendmart.exception.AuthenticationException;
import com.trendmart.exception.AuthorizationException;
import com.trendmart.model.Role;
import com.trendmart.model.User;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

/**
 * Reads and writes the signed-in user in the HTTP session.
 *
 * <p>Only the user id and role are kept in the session (never the password hash). The role is
 * re-checked on every request by {@link SecurityFilter} and again inside the servlets.
 */
public final class AuthContext {

    static final String USER_ID = "trendmart.userId";
    static final String ROLE = "trendmart.role";
    private static final int SESSION_MINUTES = 30;

    private AuthContext() {
    }

    /**
     * Signs a user in. Any old session is thrown away and a new one is created, which prevents
     * session-fixation attacks (an attacker pre-setting the session id).
     */
    public static void signIn(HttpServletRequest request, User user) {
        HttpSession old = request.getSession(false);
        if (old != null) {
            old.invalidate();
        }
        HttpSession session = request.getSession(true);
        session.setMaxInactiveInterval(SESSION_MINUTES * 60);
        session.setAttribute(USER_ID, user.getId());
        session.setAttribute(ROLE, user.getRole());
    }

    public static void signOut(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
    }

    /** The signed-in user's id, or {@code null} when nobody is signed in. */
    public static Integer userId(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        return session == null ? null : (Integer) session.getAttribute(USER_ID);
    }

    /** The signed-in user's role, or {@code null} when nobody is signed in. */
    public static Role role(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        return session == null ? null : (Role) session.getAttribute(ROLE);
    }

    /** @throws AuthenticationException when nobody is signed in */
    public static int requireUserId(HttpServletRequest request) {
        Integer id = userId(request);
        if (id == null) {
            throw new AuthenticationException("Please sign in first");
        }
        return id;
    }

    /**
     * @throws AuthenticationException when nobody is signed in
     * @throws AuthorizationException  when the user is not an administrator
     */
    public static void requireAdmin(HttpServletRequest request) {
        requireUserId(request);
        if (role(request) != Role.ADMIN) {
            throw new AuthorizationException("Administrator access required");
        }
    }
}
