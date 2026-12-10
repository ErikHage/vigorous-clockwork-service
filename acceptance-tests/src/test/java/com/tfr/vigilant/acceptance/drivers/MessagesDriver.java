package com.tfr.vigilant.acceptance.drivers;

import com.tfr.vigilant.acceptance.support.Actor;
import com.tfr.vigilant.acceptance.support.ApiClient;
import com.tfr.vigilant.acceptance.support.ApiResponse;
import com.tfr.vigilant.acceptance.support.Fixtures.NewMessage;
import com.tfr.vigilant.acceptance.support.Resources.AcceptedMessage;
import com.tfr.vigilant.acceptance.support.Resources.ResourceRegistry;
import com.tfr.vigilant.acceptance.support.StatusCodes;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static com.tfr.vigilant.acceptance.drivers.Assertions.expectBodyField;
import static com.tfr.vigilant.acceptance.drivers.Assertions.expectContentType;
import static com.tfr.vigilant.acceptance.drivers.Assertions.expectNonEmptyStringField;
import static com.tfr.vigilant.acceptance.drivers.Assertions.expectStatus;
import static com.tfr.vigilant.acceptance.drivers.Assertions.expectThat;
import static com.tfr.vigilant.acceptance.drivers.Enqueue.ACCEPTED_RESPONSE;
import static com.tfr.vigilant.acceptance.drivers.Enqueue.CONTENT_REQUIRED_RESPONSE;
import static com.tfr.vigilant.acceptance.drivers.Enqueue.INVALID_TYPE_RESPONSE;
import static com.tfr.vigilant.acceptance.drivers.Enqueue.JSON;
import static com.tfr.vigilant.acceptance.drivers.Enqueue.NO_MESSAGE_ID;
import static com.tfr.vigilant.acceptance.drivers.Enqueue.PATH;

public final class MessagesDriver {

    private final ApiClient client;
    @SuppressWarnings("unused") // enqueued messages cannot be deleted: see Resources
    private final ResourceRegistry registry;

    public MessagesDriver(ApiClient client, ResourceRegistry registry) {
        this.client = client;
        this.registry = registry;
    }

    private ApiClient as(Actor caller) {
        return Enqueue.as(client, caller);
    }

    /** Arranger: enqueues, asserts it was accepted, returns the id the app assigned. */
    public AcceptedMessage enqueueReturnsMessageId(Actor caller, NewMessage input) {
        String what = "enqueueing a " + input.type() + " message \"" + input.content() + "\"";
        return expectAccepted(as(caller).post(PATH, input), input, what);
    }

    /** Arranger: as above, with a field the app does not know about added to the body. */
    public AcceptedMessage enqueueWithUnknownFieldReturnsMessageId(Actor caller, NewMessage input,
                                                                   String field, String value) {
        String what = "enqueueing a " + input.type() + " message with an unknown field \"" + field + "\"";
        Map<String, String> body = new LinkedHashMap<>();
        body.put("type", input.type());
        body.put("content", input.content());
        body.put(field, value);
        return expectAccepted(as(caller).post(PATH, body), input, what);
    }

    public void enqueueOfUnknownTypeIsRejectedAsBadRequest(Actor caller, NewMessage input) {
        String what = "enqueueing a message of unknown type \"" + input.type() + "\"";
        ApiResponse response = as(caller).post(PATH, input);

        expectStatus(response, StatusCodes.BAD_REQUEST, what);
        expectContentType(response, JSON, what);
        expectBodyField(response, "messageId", NO_MESSAGE_ID, what);
        expectBodyField(response, "response", INVALID_TYPE_RESPONSE, what);
    }

    /** A missing type is rejected like an unknown one. */
    public void enqueueWithoutTypeIsRejectedAsBadRequest(Actor caller, NewMessage input) {
        String what = "enqueueing a message with no type";
        ApiResponse response = as(caller).post(PATH, input.withType(null));

        expectStatus(response, StatusCodes.BAD_REQUEST, what);
        expectContentType(response, JSON, what);
        expectBodyField(response, "messageId", NO_MESSAGE_ID, what);
        expectBodyField(response, "response", INVALID_TYPE_RESPONSE, what);
    }

    public void enqueueWithoutContentIsRejectedAsBadRequest(Actor caller, NewMessage input) {
        String what = "enqueueing a " + input.type() + " message with no content";
        Map<String, String> body = new LinkedHashMap<>();
        body.put("type", input.type());
        ApiResponse response = as(caller).post(PATH, body);

        expectStatus(response, StatusCodes.BAD_REQUEST, what);
        expectContentType(response, JSON, what);
        expectBodyField(response, "messageId", NO_MESSAGE_ID, what);
        expectBodyField(response, "response", CONTENT_REQUIRED_RESPONSE, what);
    }

    public void enqueueOfMalformedJsonIsRejectedAsBadRequest(Actor caller) {
        String what = "enqueueing a body that is not JSON";
        ApiResponse response = as(caller).postRaw(PATH, "{\"type\": \"LOG\", ", JSON);
        expectStatus(response, StatusCodes.BAD_REQUEST, what);
    }

    public void enqueueWithoutBodyIsRejectedAsBadRequest(Actor caller) {
        String what = "enqueueing with no body";
        ApiResponse response = as(caller).postRaw(PATH, null, JSON);
        expectStatus(response, StatusCodes.BAD_REQUEST, what);
    }

    public void enqueueAsPlainTextIsRejectedAsUnsupportedMediaType(Actor caller, NewMessage input) {
        String what = "enqueueing a message sent as text/plain";
        ApiResponse response = as(caller).postRaw(PATH,
                "{\"type\":\"" + input.type() + "\",\"content\":\"" + input.content() + "\"}", "text/plain");
        expectStatus(response, StatusCodes.UNSUPPORTED_MEDIA_TYPE, what);
    }

    /** No two accepted messages share an id. Makes no call. */
    public void messageIdsAreDistinct(List<AcceptedMessage> messages) {
        Set<String> seen = new HashSet<>();
        List<String> ids = messages.stream().map(AcceptedMessage::messageId).toList();
        boolean distinct = ids.stream().allMatch(seen::add);
        expectThat(distinct, "distinct message ids", ids.toString(),
                "comparing the ids of " + messages.size() + " accepted messages");
    }

    private AcceptedMessage expectAccepted(ApiResponse response, NewMessage input, String what) {
        expectStatus(response, StatusCodes.ACCEPTED, what);
        expectContentType(response, JSON, what);
        expectBodyField(response, "response", ACCEPTED_RESPONSE, what);
        String messageId = expectNonEmptyStringField(response, "messageId", what);
        expectThat(!NO_MESSAGE_ID.equals(messageId), "a real message id", messageId, what);
        return new AcceptedMessage(messageId, input);
    }
}
