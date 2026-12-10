package com.tfr.vigilant.acceptance.support;

import com.fasterxml.jackson.databind.JsonNode;

import java.util.Map;

/**
 * What came back. {@code body} is the parsed JSON, or {@code null} when the body is empty or not
 * JSON; header names are lower case.
 */
public record ApiResponse(int status, Map<String, String> headers, JsonNode body, String rawBody,
                          String method, String path) {

    private static final int BODY_LIMIT = 500;

    public String header(String name) {
        return headers.get(name.toLowerCase());
    }

    /** {@code POST /messages/enqueue -> 500}, plus the truncated body. */
    public String describe() {
        String shown = rawBody == null || rawBody.isEmpty() ? "(empty)"
                : rawBody.length() > BODY_LIMIT ? rawBody.substring(0, BODY_LIMIT) + "..." : rawBody;
        return method + " " + path + " -> " + status + "\n  body: " + shown;
    }
}
