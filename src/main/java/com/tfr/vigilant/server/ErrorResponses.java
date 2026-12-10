package com.tfr.vigilant.server;

import io.vertx.core.json.JsonObject;
import io.vertx.ext.web.RoutingContext;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Map;

/**
 * Error replies for requests rejected before the controller's own logic, in the shape Spring Boot
 * gave them: {@code {"timestamp", "status", "error", "path"}}. Kept so clients see no difference.
 */
public final class ErrorResponses {

    private static final DateTimeFormatter TIMESTAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSSxxx");

    private static final Map<Integer, String> REASONS = Map.of(
            400, "Bad Request",
            404, "Not Found",
            405, "Method Not Allowed",
            415, "Unsupported Media Type",
            500, "Internal Server Error");

    private ErrorResponses() {
    }

    public static void send(RoutingContext ctx, int status) {
        JsonObject body = new JsonObject()
                .put("timestamp", OffsetDateTime.now(ZoneOffset.UTC).format(TIMESTAMP))
                .put("status", status)
                .put("error", REASONS.getOrDefault(status, "Error"))
                .put("path", ctx.request().path());

        ctx.response()
                .setStatusCode(status)
                .putHeader("Content-Type", "application/json")
                .end(body.encode());
    }

    /** 406: Spring sent no body, since it could not produce one the client accepts. */
    public static void sendNotAcceptable(RoutingContext ctx) {
        ctx.response().setStatusCode(406).end();
    }
}
