package com.trendmart.controller;

import com.trendmart.exception.NotFoundException;
import com.trendmart.listener.AppContextListener;
import com.trendmart.model.Role;
import com.trendmart.model.User;
import com.trendmart.security.AuthContext;
import com.trendmart.service.AuthService;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * Account API.
 *
 * <pre>
 *   POST /api/auth/register   {fullName, email, password, address}   create a customer account
 *   POST /api/auth/login      {email, password}                       start a session
 *   POST /api/auth/logout                                              end the session
 *   GET  /api/auth/me                                                  who am I? ({"user":null} if nobody)
 * </pre>
 */
@WebServlet("/api/auth/*")
public class AuthServlet extends JsonServlet {
    private static final long serialVersionUID = 1L;

    /** JSON bodies the browser sends. */
    public record RegisterRequest(String fullName, String email, String password, String address) {
    }

    public record LoginRequest(String email, String password) {
    }

    /** What the browser is allowed to know about a user (never the password hash). */
    public record UserView(int id, String fullName, String email, Role role, String label, boolean canManageCatalog) {

        /** {@code label} and {@code canManageCatalog} come from the User subclass (polymorphism). */
        static UserView of(User user) {
            return new UserView(user.getId(), user.getFullName(), user.getEmail(), user.getRole(),
                user.displayLabel(), user.canManageCatalog());
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        switch (subPath(req)) {
            case "/register" -> {
                RegisterRequest in = readBody(req, RegisterRequest.class);
                User created = auth().register(in.fullName(), in.email(), in.password(), in.address());
                send(resp, 201, UserView.of(created));
            }
            case "/login" -> {
                LoginRequest in = readBody(req, LoginRequest.class);
                User user = auth().login(in.email(), in.password());
                AuthContext.signIn(req, user);
                send(resp, 200, UserView.of(user));
            }
            case "/logout" -> {
                AuthContext.signOut(req);
                resp.setStatus(204);
            }
            default -> throw new NotFoundException("Unknown auth action");
        }
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        if (!subPath(req).equals("/me")) {
            throw new NotFoundException("Unknown auth action");
        }
        Integer id = AuthContext.userId(req);
        // An account removed after login is treated as signed out.
        User user = id == null ? null : auth().findUser(id).orElse(null);
        if (id != null && user == null) {
            AuthContext.signOut(req);
        }
        send(resp, 200, new SessionInfo(user == null ? null : UserView.of(user)));
    }

    /** Wrapper so that "nobody signed in" serialises as {@code {"user":null}}. */
    public record SessionInfo(UserView user) {
    }

    private AuthService auth() {
        return bean(AppContextListener.AUTH_SERVICE, AuthService.class);
    }
}
