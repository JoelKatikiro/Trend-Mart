package com.trendmart.controller;

import com.trendmart.exception.TrendMartException;
import com.trendmart.exception.ValidationException;
import com.trendmart.util.JsonUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Map;

/**
 * Base class for every servlet in this project.
 *
 * <p>It removes the repeated code: JSON content type, reading a JSON body, writing a JSON
 * answer, and - most importantly - turning exceptions into HTTP errors in <em>one</em> place.
 * Subclasses just throw a {@link TrendMartException} and the right status code is sent.
 */
public abstract class JsonServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    @Override
    protected void service(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");
        try {
            super.service(req, resp);   // dispatches to doGet / doPost / ...
        } catch (TrendMartException e) {
            if (e.getCause() != null) {
                getServletContext().log("Trend Mart request failed: " + e.getMessage(), e.getCause());
            }
            send(resp, e.getStatus(), Map.of("error", e.getMessage()));
        } catch (RuntimeException e) {
            getServletContext().log("Unexpected error in " + getClass().getSimpleName(), e);
            send(resp, 500, Map.of("error", "Unexpected server error"));
        }
    }

    /** Writes {@code body} as JSON with the given status. */
    protected static void send(HttpServletResponse resp, int status, Object body) throws IOException {
        resp.setStatus(status);
        resp.getWriter().write(JsonUtil.toJson(body));
    }

    /** Parses the JSON request body into {@code type}; a bad body becomes HTTP 400. */
    protected static <T> T readBody(HttpServletRequest req, Class<T> type) throws IOException {
        return JsonUtil.fromJson(req.getReader(), type);
    }

    /** Fetches a service that {@code AppContextListener} registered at start-up. */
    protected <T> T bean(String name, Class<T> type) {
        Object value = getServletContext().getAttribute(name);
        if (value == null) {
            throw new IllegalStateException("Service not initialised: " + name);
        }
        return type.cast(value);
    }

    /** The part of the URL after the servlet mapping, without a trailing slash ("" if none). */
    protected static String subPath(HttpServletRequest req) {
        String info = req.getPathInfo();
        if (info == null || info.equals("/")) {
            return "";
        }
        return info.endsWith("/") ? info.substring(0, info.length() - 1) : info;
    }

    /** Parses "/7" or "7" into 7; anything else becomes HTTP 400. */
    protected static int parseId(String segment) {
        String digits = segment.startsWith("/") ? segment.substring(1) : segment;
        try {
            return Integer.parseInt(digits);
        } catch (NumberFormatException e) {
            throw new ValidationException("\"" + digits + "\" is not a valid id");
        }
    }
}
