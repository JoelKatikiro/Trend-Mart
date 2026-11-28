
package com.trendmart.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import com.trendmart.util.JsonUtil;

class ProductServletTest {

    @Test
    void jsonEscapesSpecialCharacters() {
        String input = "line\n\"quoted\" \\path";

        String result = JsonUtil.toJson(input);

        assertEquals("\"line\\n\\\"quoted\\\" \\\\path\"", result);
    }

    @Test
    void jsonReturnsNullForNullInput() {
        assertEquals("null", JsonUtil.toJson(null));
    }
}
