package com.tfr.vigilant.acceptance.dsl;

import com.tfr.vigilant.acceptance.drivers.Assertions;

/** Checks that a wrongly called step is rejected before anything reaches the app. */
public final class DslMisuse {

    private DslMisuse() {
    }

    public static void expectStepRejected(Runnable step, String expectedProblem) {
        IllegalArgumentException rejection = null;
        try {
            step.run();
        } catch (IllegalArgumentException e) {
            rejection = e;
        }
        Assertions.expectRejectedBeforeTheService(rejection, expectedProblem);
    }
}
