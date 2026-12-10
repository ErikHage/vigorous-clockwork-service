package com.tfr.vigilant.acceptance.dsl;

import com.tfr.vigilant.acceptance.setup.Preflight;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.extension.ExtendWith;

/** The entry every spec extends: one world per test, the DSL modules over it, and cleanup. */
@ExtendWith(Preflight.class)
public abstract class AcceptanceSpec {

    private final World world = World.create();

    protected final MessagesDsl messages = new MessagesDsl(world, world.drivers().messages());
    protected final AuthenticationDsl auth = new AuthenticationDsl(world, world.drivers().authentication());

    /** Tears down what the test created and forgets every name. */
    @AfterEach
    protected final void cleanup() {
        world.cleanup();
    }

    /** For the misuse spec: the step must be rejected with a message containing the problem. */
    protected static void expectStepRejected(Runnable step, String expectedProblem) {
        DslMisuse.expectStepRejected(step, expectedProblem);
    }
}
