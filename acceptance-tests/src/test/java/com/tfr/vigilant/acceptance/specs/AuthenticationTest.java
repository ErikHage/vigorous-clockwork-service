package com.tfr.vigilant.acceptance.specs;

import com.tfr.vigilant.acceptance.dsl.AcceptanceSpec;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class AuthenticationTest extends AcceptanceSpec {

    @Test
    @DisplayName("accepts an allowed service sending the right key")
    void acceptsAllowedServiceWithRightKey() {
        messages.enqueue("as: service", "message: authenticated", "type: LOG");
    }

    @Test
    @DisplayName("rejects a request with no credentials")
    void rejectsNoCredentials() {
        auth.checkEnqueueIsRejected("as: anonymous");
    }

    @Test
    @DisplayName("rejects an allowed service sending the wrong key")
    void rejectsWrongKey() {
        auth.checkEnqueueIsRejected("as: service", "forge: wrong key");
    }

    @Test
    @DisplayName("rejects a service it does not allow, even with the right key")
    void rejectsUnknownService() {
        auth.checkEnqueueIsRejected("as: service", "forge: unknown service");
    }

    @Test
    @DisplayName("rejects an allowed service that sends no key")
    void rejectsMissingKey() {
        auth.checkEnqueueIsRejected("as: service", "forge: no key");
    }

    @Test
    @DisplayName("rejects a status request with no credentials, even for a real message")
    void rejectsStatusWithoutCredentials() {
        messages.enqueue("as: service", "message: private", "type: LOG");

        auth.checkStatusIsRejected("as: anonymous", "message: private");
    }

    @Test
    @DisplayName("rejects a status request with the wrong key, even for a real message")
    void rejectsStatusWithWrongKey() {
        messages.enqueue("as: service", "message: private", "type: LOG");

        auth.checkStatusIsRejected("as: service", "forge: wrong key", "message: private");
    }

    @Test
    @DisplayName("rejects the right key sent without a service")
    void rejectsMissingService() {
        auth.checkEnqueueIsRejected("as: service", "forge: no service");
    }
}
