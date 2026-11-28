package com.trendmart.util;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSerializer;
import com.trendmart.exception.ValidationException;
import java.io.Reader;
import java.time.LocalDateTime;

/**
 * Single place for JSON conversion, built on Gson.
 *
 * <p>This replaces the earlier hand-written string builder: Gson escapes quotes, backslashes,
 * control characters and Unicode correctly, and one shared instance is thread-safe.
 */
public final class JsonUtil {

    private static final Gson GSON = new GsonBuilder()
        .serializeNulls()
        // java.time classes cannot be reflected on by Gson under Java 17, so write ISO-8601 text.
        .registerTypeAdapter(LocalDateTime.class,
            (JsonSerializer<LocalDateTime>) (value, type, context) -> new JsonPrimitive(value.toString()))
        .create();

    private JsonUtil() {
    }

    /** Converts any object (including lists and maps) to a JSON string. */
    public static String toJson(Object value) {
        return GSON.toJson(value);
    }

    /**
     * Parses a request body.
     *
     * @throws ValidationException if the text is empty or is not valid JSON for {@code type}
     */
    public static <T> T fromJson(Reader reader, Class<T> type) {
        try {
            T value = GSON.fromJson(reader, type);
            if (value == null) {
                throw new ValidationException("Request body is empty");
            }
            return value;
        } catch (JsonParseException e) {
            throw new ValidationException("Request body is not valid JSON");
        }
    }

    /** String variant of {@link #fromJson(Reader, Class)}, mainly convenient for tests. */
    public static <T> T fromJson(String json, Class<T> type) {
        return fromJson(new java.io.StringReader(json == null ? "" : json), type);
    }
}
