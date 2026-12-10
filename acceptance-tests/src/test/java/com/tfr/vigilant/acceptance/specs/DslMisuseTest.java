package com.tfr.vigilant.acceptance.specs;

import com.tfr.vigilant.acceptance.dsl.AcceptanceSpec;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class DslMisuseTest extends AcceptanceSpec {

    @Test
    @DisplayName("rejects a misspelled parameter")
    void misspelledParameter() {
        expectStepRejected(
                () -> messages.enqueue("as: service", "message: m", "tpye: LOG"),
                "Unexpected argument tpye: LOG");
    }

    @Test
    @DisplayName("rejects a missing required parameter")
    void missingRequiredParameter() {
        expectStepRejected(
                () -> messages.enqueue("as: service", "message: m"),
                "Missing value for parameter: type");
    }

    @Test
    @DisplayName("rejects a value outside the allowed set")
    void valueOutsideAllowedSet() {
        expectStepRejected(
                () -> auth.checkEnqueueIsRejected("as: service", "forge: expired key"),
                "forge parameter value 'expired key' must be one of");
    }

    @Test
    @DisplayName("rejects an argument without a name")
    void argumentWithoutName() {
        expectStepRejected(
                () -> messages.checkMissingTypeIsRejected("as: service", "LOG"),
                "Unexpected ambiguous argument LOG");
    }

    @Test
    @DisplayName("rejects a check for bad credentials made with good ones")
    void goodCredentialsInARejectionCheck() {
        expectStepRejected(
                () -> auth.checkEnqueueIsRejected("as: service"),
                "has good credentials");
    }

    @Test
    @DisplayName("rejects forging credentials for a caller that sends none")
    void forgingAnonymous() {
        expectStepRejected(
                () -> auth.checkEnqueueIsRejected("as: anonymous", "forge: wrong key"),
                "nothing to forge");
    }
}
