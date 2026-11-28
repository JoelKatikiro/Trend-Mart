package com.trendmart.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class ProductServletTest {
    @Test
    void quoteEscapesJsonSpecialCharacters() {
        assertEquals("\"line\\n\\\"quoted\\\" \\\\path\"", ProductServlet.quote("line\n\"quoted\" \\path"));
    }

    @Test
    void quoteReturnsJsonNullForNullInput() {
        assertEquals("null", ProductServlet.quote(null));
    }
}
