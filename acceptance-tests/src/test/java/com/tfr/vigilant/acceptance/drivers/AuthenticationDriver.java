package com.tfr.vigilant.acceptance.drivers;

import com.tfr.vigilant.acceptance.support.Actor;
import com.tfr.vigilant.acceptance.support.ApiClient;
import com.tfr.vigilant.acceptance.support.ApiResponse;
import com.tfr.vigilant.acceptance.support.Fixtures.NewMessage;
import com.tfr.vigilant.acceptance.support.Resources.AcceptedMessage;
import com.tfr.vigilant.acceptance.support.StatusCodes;

import static com.tfr.vigilant.acceptance.drivers.Assertions.expectBodyField;
import static com.tfr.vigilant.acceptance.drivers.Assertions.expectContentType;
import static com.tfr.vigilant.acceptance.drivers.Assertions.expectStatus;
import static com.tfr.vigilant.acceptance.drivers.Enqueue.JSON;
import static com.tfr.vigilant.acceptance.drivers.Enqueue.NO_MESSAGE_ID;
import static com.tfr.vigilant.acceptance.drivers.Enqueue.PATH;
import static com.tfr.vigilant.acceptance.drivers.Enqueue.STATUS_PATH;
import static com.tfr.vigilant.acceptance.drivers.Enqueue.UNAUTHORIZED_RESPONSE;

public final class AuthenticationDriver {

    private final ApiClient client;

    public AuthenticationDriver(ApiClient client) {
        this.client = client;
    }

    public void enqueueIsRejectedAsUnauthorized(Actor caller, NewMessage input) {
        String what = "enqueueing a " + input.type() + " message as " + describe(caller);
        ApiResponse response = Enqueue.as(client, caller).post(PATH, input);

        expectStatus(response, StatusCodes.UNAUTHORIZED, what);
        expectContentType(response, JSON, what);
        expectBodyField(response, "messageId", NO_MESSAGE_ID, what);
        expectBodyField(response, "response", UNAUTHORIZED_RESPONSE, what);
    }

    public void statusIsRejectedAsUnauthorized(Actor caller, AcceptedMessage message) {
        String what = "reading the status of message " + message.messageId() + " as " + describe(caller);
        ApiResponse response = Enqueue.as(client, caller).get(STATUS_PATH + message.messageId());

        expectStatus(response, StatusCodes.UNAUTHORIZED, what);
        expectContentType(response, JSON, what);
        expectBodyField(response, "messageId", NO_MESSAGE_ID, what);
        expectBodyField(response, "response", UNAUTHORIZED_RESPONSE, what);
    }

    private static String describe(Actor caller) {
        return "service " + (caller.service() == null ? "(none)" : "\"" + caller.service() + "\"")
                + " with " + (caller.key() == null ? "no key" : "a key");
    }
}
