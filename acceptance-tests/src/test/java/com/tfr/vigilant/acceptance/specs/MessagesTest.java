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
    @DisplayName("reports a message as processed once it has been handled")
    void reportsMessageProcessed() {
        messages.enqueue("as: service", "message: entry", "type: LOG");

        messages.checkProcessed("as: service", "message: entry");
    }

    @Test
    @DisplayName("does not know a message id it never issued")
    void doesNotKnowUnissuedId() {
        messages.checkUnknownMessageIsNotFound("as: service");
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

    @Test
    @DisplayName("rejects a message with no type")
    void rejectsMissingType() {
        messages.checkMissingTypeIsRejected("as: service");
    }

    @Test
    @DisplayName("rejects a message with no content")
    void rejectsMissingContent() {
        messages.checkMissingContentIsRejected("as: service", "type: LOG");
    }

    @Test
    @DisplayName("accepts a message whose content is empty")
    void acceptsEmptyContent() {
        messages.enqueue("as: service", "message: blank", "type: LOG", "content: ");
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
