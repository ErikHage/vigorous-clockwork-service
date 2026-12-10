package com.tfr.vigilant.acceptance.drivers;

import com.tfr.vigilant.acceptance.support.Actor;
import com.tfr.vigilant.acceptance.support.ApiClient;

import java.util.HashMap;
import java.util.Map;

/** The enqueue endpoint and how a caller's credentials are sent, shared by the drivers. */
final class Enqueue {

    static final String PATH = "/messages/enqueue";
    static final String JSON = "application/json";

    static final String ACCEPTED_RESPONSE = "message received and queued";
    static final String UNAUTHORIZED_RESPONSE = "Request Unauthorized";
    static final String INVALID_TYPE_RESPONSE = "Invalid message type provided";
    static final String CONTENT_REQUIRED_RESPONSE = "Message content is required";
    static final String NO_MESSAGE_ID = "NA";

    private Enqueue() {
    }

    /** Binds the caller's credentials; a missing one is not sent at all. */
    static ApiClient as(ApiClient client, Actor caller) {
        Map<String, String> headers = new HashMap<>();
        headers.put("vigilant-service", caller.service());
        headers.put("vigilant-key", caller.key());
        return client.withHeaders(headers);
    }
}
