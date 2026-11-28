package com.trendmart.security;

import com.trendmart.util.JsonUtil;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Map;

/**
 * Runs before every {@code /api/*} request and enforces {@link AccessPolicy}.
 * Requests that are not allowed never reach a servlet.
 */
@WebFilter("/api/*")
public class SecurityFilter implements Filter {

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;

        String path = req.getRequestURI().substring(req.getContextPath().length());
        boolean hasAjaxHeader = req.getHeader("X-Requested-With") != null;

        AccessPolicy.Decision decision =
            AccessPolicy.evaluate(req.getMethod(), path, AuthContext.role(req), hasAjaxHeader);

        switch (decision) {
            case ALLOW -> chain.doFilter(request, response);
            case UNAUTHENTICATED -> reject(resp, 401, "Please sign in first");
            case FORBIDDEN -> reject(resp, 403, "Administrator access required");
            case CSRF_REJECTED -> reject(resp, 403, "Missing X-Requested-With header");
        }
    }

    private static void reject(HttpServletResponse resp, int status, String message) throws IOException {
        resp.setStatus(status);
        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");
        resp.getWriter().write(JsonUtil.toJson(Map.of("error", message)));
    }
}
