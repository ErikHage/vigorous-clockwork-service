package com.tfr.vigilant.acceptance.support;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.ConnectException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The only class that issues HTTP requests. It never throws on a non-2xx status and never
 * asserts; a connection failure or timeout becomes a {@link ServiceUnreachableException}.
 */
public final class ApiClient {

    private static final String JSON = "application/json";
    private static final HttpClient HTTP = HttpClient.newHttpClient();
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final URI baseUrl;
    private final Duration timeout;
    private final Map<String, String> headers;

    public ApiClient(URI baseUrl, Duration timeout) {
        this(baseUrl, timeout, Map.of());
    }

    private ApiClient(URI baseUrl, Duration timeout, Map<String, String> headers) {
        this.baseUrl = baseUrl;
        this.timeout = timeout;
        this.headers = headers;
    }

    /** A new client that also sends these headers; a {@code null} value sends nothing. */
    public ApiClient withHeaders(Map<String, String> extra) {
        Map<String, String> merged = new LinkedHashMap<>(headers);
        extra.forEach((name, value) -> {
            if (value != null) merged.put(name, value);
        });
        return new ApiClient(baseUrl, timeout, Map.copyOf(merged));
    }

    /** POSTs {@code body} serialized as JSON. */
    public ApiResponse post(String path, Object body) {
        return postRaw(path, toJson(body), JSON);
    }

    /** POSTs {@code body} as given, with the given content type; {@code null} body sends none. */
    public ApiResponse postRaw(String path, String body, String contentType) {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(baseUrl + path))
                .timeout(timeout)
                .header("Accept", JSON)
                .header("Content-Type", contentType)
                .POST(body == null ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofString(body));
        headers.forEach(request::header);
        return send(request.build(), "POST", path);
    }

    /** GETs {@code path}, asking for JSON. */
    public ApiResponse get(String path) {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(baseUrl + path))
                .timeout(timeout)
                .header("Accept", JSON)
                .GET();
        headers.forEach(request::header);
        return send(request.build(), "GET", path);
    }

    private ApiResponse send(HttpRequest request, String method, String path) {
        try {
            HttpResponse<String> response = HTTP.send(request, HttpResponse.BodyHandlers.ofString());
            Map<String, String> lowered = new HashMap<>();
            response.headers().map().forEach((name, values) ->
                    lowered.put(name.toLowerCase(), String.join(", ", values)));
            return new ApiResponse(response.statusCode(), Map.copyOf(lowered),
                    parse(response.body()), response.body(), method, path);
        } catch (ConnectException | HttpTimeoutException e) {
            throw unreachable(request.uri(), e);
        } catch (IOException e) {
            if (e.getCause() instanceof ConnectException) throw unreachable(request.uri(), e);
            throw new ServiceUnreachableException(method + " " + request.uri() + " failed: " + e, e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ServiceUnreachableException("interrupted while calling " + request.uri(), e);
        }
    }

    private static ServiceUnreachableException unreachable(URI uri, Exception e) {
        return new ServiceUnreachableException("no answer from " + uri + " (" + e + "). Start the"
                + " app first, e.g. VIGILANT_API_KEY=local-dev-key ./mvnw compile exec:java from the"
                + " project root, and check ACCEPTANCE_BASE_URL.", e);
    }

    private static JsonNode parse(String raw) {
        if (raw == null || raw.isBlank()) return null;
        try {
            return MAPPER.readTree(raw);
        } catch (JsonProcessingException e) {
            return null;
        }
    }

    private static String toJson(Object body) {
        try {
            return MAPPER.writeValueAsString(body);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("could not serialize request body " + body, e);
        }
    }
}
