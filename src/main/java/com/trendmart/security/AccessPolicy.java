package com.trendmart.security;

import com.trendmart.model.Role;

/**
 * The application's authorization rules in one pure, easily tested class.
 *
 * <p>It does not touch the servlet API: {@link SecurityFilter} extracts the method, path and
 * role from the request and asks {@link #evaluate} what to do.
 *
 * <pre>
 *   unsafe method (POST/PUT/DELETE) without X-Requested-With header -> CSRF_REJECTED
 *   /api/orders...                                      -> any signed-in user
 *   /api/products (POST/PUT/DELETE) and /low-stock      -> ADMIN only
 *   everything else (browse products, login, register)  -> public
 * </pre>
 */
public final class AccessPolicy {

    /** Result of an access check. */
    public enum Decision {
        ALLOW,
        /** Not signed in: answer HTTP 401. */
        UNAUTHENTICATED,
        /** Signed in with the wrong role: answer HTTP 403. */
        FORBIDDEN,
        /** Possible cross-site request: answer HTTP 403. */
        CSRF_REJECTED
    }

    private AccessPolicy() {
    }

    /**
     * @param method        HTTP method, e.g. "GET"
     * @param path          request path without the context path, e.g. "/api/orders/7"
     * @param role          role stored in the session, or {@code null} when nobody is signed in
     * @param hasAjaxHeader whether the request carried a {@code X-Requested-With} header
     */
    public static Decision evaluate(String method, String path, Role role, boolean hasAjaxHeader) {
        boolean safeMethod = isSafe(method);

        // A plain HTML form on another website cannot add a custom header, but our own
        // JavaScript can, so requiring it on writes blocks cross-site request forgery.
        if (!safeMethod && !hasAjaxHeader) {
            return Decision.CSRF_REJECTED;
        }

        if (matches(path, "/api/orders")) {
            return role == null ? Decision.UNAUTHENTICATED : Decision.ALLOW;
        }

        boolean adminArea = matches(path, "/api/products") && (!safeMethod || path.endsWith("/low-stock"));
        if (adminArea) {
            if (role == null) {
                return Decision.UNAUTHENTICATED;
            }
            return role == Role.ADMIN ? Decision.ALLOW : Decision.FORBIDDEN;
        }
        return Decision.ALLOW;
    }

    private static boolean isSafe(String method) {
        return "GET".equalsIgnoreCase(method)
            || "HEAD".equalsIgnoreCase(method)
            || "OPTIONS".equalsIgnoreCase(method);
    }

    /** True for the base path itself and anything below it ("/api/orders" and "/api/orders/7"). */
    private static boolean matches(String path, String base) {
        return path.equals(base) || path.startsWith(base + "/");
    }
}
