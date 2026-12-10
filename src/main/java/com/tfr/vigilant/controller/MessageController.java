package com.tfr.vigilant.controller;

import com.tfr.vigilant.config.VigilantApiProperties;
import com.tfr.vigilant.model.exception.InvalidMessageException;
import com.tfr.vigilant.model.exception.UnauthorizedException;
import com.tfr.vigilant.model.message.Message;
import com.tfr.vigilant.model.message.MessageResponse;
import com.tfr.vigilant.model.message.MessageStatus;
import com.tfr.vigilant.model.message.MessageType;
import com.tfr.vigilant.queue.MessageQueue;
import com.tfr.vigilant.server.ErrorResponses;
import com.tfr.vigilant.utils.Constants;
import com.tfr.vigilant.utils.UuidUtils;
import io.vertx.core.buffer.Buffer;
import io.vertx.core.json.DecodeException;
import io.vertx.core.json.Json;
import io.vertx.core.json.JsonArray;
import io.vertx.core.json.JsonObject;
import io.vertx.ext.web.RoutingContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.Optional;

public class MessageController {
    private final Logger logger = LoggerFactory.getLogger(this.getClass());

    private final MessageQueue messageQueue;
    private final UuidUtils uuidUtils;
    private final VigilantApiProperties apiProperties;

    public MessageController(MessageQueue messageQueue,
                             UuidUtils uuidUtils,
                             VigilantApiProperties apiProperties) {
        this.messageQueue = messageQueue;
        this.uuidUtils = uuidUtils;
        this.apiProperties = apiProperties;
    }

    /** {@code POST /messages/enqueue}. The router has already checked the content type. */
    public void acceptMessage(RoutingContext ctx) {
        logger.debug("endpoint: /vigilant/messages/enqueue");

        // As with Spring, an unreadable body is rejected before the credentials are looked at.
        Optional<MessageFields> fields = readBody(ctx.body().buffer());
        if (fields.isEmpty()) {
            ErrorResponses.send(ctx, 400);
            return;
        }

        try {
            assertApiKey(ctx);
            Message message = parseRequest(fields.get());
            // Checked last, so a caller only hears the queue is full about a message it could send.
            if (!messageQueue.offer(message)) {
                ctx.response().putHeader("Retry-After", RETRY_AFTER_SECONDS);
                respond(ctx, 503, new MessageResponse("NA", QUEUE_FULL));
                return;
            }
            respond(ctx, 202, new MessageResponse(message.messageId(), "message received and queued"));
        } catch (UnauthorizedException ex) {
            respond(ctx, 401, new MessageResponse("NA", "Request Unauthorized"));
        } catch (InvalidMessageException ex) {
            respond(ctx, 400, new MessageResponse("NA", ex.getMessage()));
        } catch (Exception ex) {
            // The reason stays in the log: an exception's message can say more than a caller should see.
            logger.error("Unexpected error while accepting a message", ex);
            respond(ctx, 500, new MessageResponse("NA", "Unexpected error"));
        }
    }

    /**
     * {@code GET /messages/:id}. Credentials are checked first, so an id says nothing to a caller
     * without them, whether or not it exists.
     */
    public void getStatus(RoutingContext ctx) {
        String messageId = ctx.pathParam("id");
        try {
            assertApiKey(ctx);
        } catch (UnauthorizedException ex) {
            respond(ctx, 401, new MessageResponse("NA", "Request Unauthorized"));
            return;
        }

        MessageStatus status = messageQueue.getMessageStatus(messageId);
        if (status == null) {
            respond(ctx, 404, new MessageResponse(messageId, "Message not found"));
            return;
        }
        ctx.response()
                .setStatusCode(200)
                .putHeader("Content-Type", Constants.APPLICATION_JSON)
                .end(new JsonObject()
                        .put("messageId", messageId)
                        .put("status", status.name())
                        .encode());
    }

    private void assertApiKey(RoutingContext ctx) throws UnauthorizedException {
        assertApiKey(Optional.ofNullable(ctx.request().getHeader("vigilant-service")),
                Optional.ofNullable(ctx.request().getHeader("vigilant-key")));
    }

    private void assertApiKey(Optional<String> service, Optional<String> key) throws UnauthorizedException {
        if (service.isEmpty() || key.isEmpty()) {
            throw new UnauthorizedException();
        }
        // Both checks always run, so the time taken does not say which one failed.
        boolean knownService = apiProperties.getAllowedServices().contains(service.get());
        boolean rightKey = keysMatch(apiProperties.getKey(), key.get());
        if (!(knownService & rightKey)) {
            throw new UnauthorizedException();
        }
    }

    /**
     * Compares the keys in time that does not depend on where they differ. Both are hashed first,
     * so the time does not depend on the configured key's length either.
     */
    private static boolean keysMatch(String expected, String given) {
        return MessageDigest.isEqual(sha256(expected), sha256(given));
    }

    private static byte[] sha256(String value) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("every JDK has SHA-256", e);
        }
    }

    static final String INVALID_TYPE = "Invalid message type provided";
    static final String CONTENT_REQUIRED = "Message content is required";
    static final String QUEUE_FULL = "Queue full, try again later";
    /** The consumer runs every five seconds, so that is when there may be room again. */
    static final String RETRY_AFTER_SECONDS = "5";

    /** Checks the type, then the content. An empty content is allowed; a missing one is not. */
    private Message parseRequest(MessageFields fields) throws InvalidMessageException {
        MessageType messageType = messageType(fields.type());
        String content = fields.content();
        if (content == null) {
            throw new InvalidMessageException(CONTENT_REQUIRED);
        }
        Instant receivedAt = Instant.now();
        String messageId = uuidUtils.getUuid();

        Message message = new Message(messageId, messageType, content, receivedAt);

        logger.debug("Queueing message: " + message);

        return message;
    }

    private static MessageType messageType(String name) throws InvalidMessageException {
        if (name == null) {
            throw new InvalidMessageException(INVALID_TYPE);
        }
        try {
            return MessageType.valueOf(name);
        } catch (IllegalArgumentException e) {
            throw new InvalidMessageException(INVALID_TYPE);
        }
    }

    private static void respond(RoutingContext ctx, int status, MessageResponse body) {
        ctx.response()
                .setStatusCode(status)
                .putHeader("Content-Type", Constants.APPLICATION_JSON)
                .end(new JsonObject()
                        .put("messageId", body.messageId())
                        .put("response", body.response())
                        .encode());
    }

    /**
     * The body as Spring's Jackson binding read it: a JSON object whose {@code type} and
     * {@code content} are strings, numbers or booleans (read as text) or absent; other fields
     * ignored. Empty if the body is missing, not JSON, not an object, or either field is an
     * object or array.
     */
    private static Optional<MessageFields> readBody(Buffer buffer) {
        if (buffer == null || buffer.length() == 0) return Optional.empty();

        Object decoded;
        try {
            decoded = Json.decodeValue(buffer);
        } catch (DecodeException e) {
            return Optional.empty();
        }
        if (!(decoded instanceof JsonObject json)) return Optional.empty();

        Object type = json.getValue("type");
        Object content = json.getValue("content");
        if (!isScalar(type) || !isScalar(content)) return Optional.empty();

        return Optional.of(new MessageFields(asText(type), asText(content)));
    }

    private static boolean isScalar(Object value) {
        return !(value instanceof JsonObject) && !(value instanceof JsonArray);
    }

    private static String asText(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private record MessageFields(String type, String content) {
    }
}
