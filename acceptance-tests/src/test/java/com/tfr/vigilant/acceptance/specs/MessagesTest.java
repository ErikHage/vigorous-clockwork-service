package com.tfr.vigilant.acceptance.specs;

import com.tfr.vigilant.acceptance.dsl.AcceptanceSpec;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class MessagesTest extends AcceptanceSpec {

    @Test
    @DisplayName("accepts a high-priority test message")
    void acceptsHighPriorityTestMessage() {
        messages.enqueue("as: service", "message: urgent", "type: TEST_HP", "content: hello");
    }

    @Test
    @DisplayName("accepts a low-priority test message")
    void acceptsLowPriorityTestMessage() {
        messages.enqueue("as: service", "message: routine", "type: TEST_LP", "content: hello");
    }

    @Test
    @DisplayName("accepts a log message")
    void acceptsLogMessage() {
        messages.enqueue("as: service", "message: entry", "type: LOG", "content: hello");
    }

    @Test
    @DisplayName("gives every accepted message its own id")
    void givesEachMessageItsOwnId() {
        messages.enqueue("as: service", "message: first", "type: LOG");
        messages.enqueue("as: service", "message: second", "type: LOG");

        messages.checkIdsDistinct("messages: first, second");
    }

    @Test
    @DisplayName("ignores fields it does not know")
    void ignoresUnknownFields() {
        messages.enqueueWithUnknownField("as: service", "message: extra", "type: LOG", "field: priority");
    }

    @Test
    @DisplayName("rejects a message type it does not know")
    void rejectsUnknownType() {
        messages.checkUnknownTypeIsRejected("as: service", "type: NOT_A_TYPE");
    }

    @Test
    @DisplayName("matches message types case-sensitively")
    void rejectsLowerCaseType() {
        messages.checkUnknownTypeIsRejected("as: service", "type: log");
    }

    // DocumentsCurrentBehavior: replies 500. Should be 400, like an unknown type.
    @Test
    @DisplayName("rejects a message with no type")
    void rejectsMissingType() {
        messages.checkMissingTypeIsRejected("as: service");
    }

    @Test
    @DisplayName("rejects a body that is not JSON")
    void rejectsMalformedJson() {
        messages.checkMalformedBodyIsRejected("as: service", "body: not json");
    }

    @Test
    @DisplayName("rejects a request with no body")
    void rejectsMissingBody() {
        messages.checkMalformedBodyIsRejected("as: service", "body: missing");
    }

    @Test
    @DisplayName("rejects a message not sent as JSON")
    void rejectsWrongContentType() {
        messages.checkWrongContentTypeIsRejected("as: service");
    }
}
