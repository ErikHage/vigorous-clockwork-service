package com.tfr.vigilant.acceptance.dsl;

import com.tfr.vigilant.acceptance.drivers.Drivers;
import com.tfr.vigilant.acceptance.support.Actor;
import com.tfr.vigilant.acceptance.support.Resources.AcceptedMessage;
import com.tfr.vigilant.acceptance.support.TestContext;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** What the test has named so far, and who it can act as. */
public final class World {

    /** The configured allowed service, sending the app's key. */
    public static final String SERVICE = "service";
    /** No credentials at all. */
    public static final String ANONYMOUS = "anonymous";
    public static final List<String> RESERVED_ACTORS = List.of(SERVICE, ANONYMOUS);

    private final TestContext testContext;
    private final Map<String, AcceptedMessage> messagesByAlias = new HashMap<>();

    private World(TestContext testContext) {
        this.testContext = testContext;
    }

    public static World create() {
        return new World(TestContext.create());
    }

    public Drivers drivers() {
        return testContext.drivers();
    }

    public Actor actorFor(String as) {
        if (as.equals(SERVICE)) return testContext.service();
        if (as.equals(ANONYMOUS)) return Actor.ANONYMOUS;
        throw new IllegalStateException("no caller called \"" + as + "\" -- this app has no logins,"
                + " so use one of: " + String.join(", ", RESERVED_ACTORS));
    }

    public void nameMessage(String alias, AcceptedMessage message) {
        messagesByAlias.put(alias, message);
    }

    public AcceptedMessage messageNamed(String alias) {
        AcceptedMessage message = messagesByAlias.get(alias);
        if (message == null) {
            throw new IllegalStateException("no message called \"" + alias + "\" in this test --"
                    + " enqueue one first with enqueue('as: service', 'message: " + alias + "', ...)");
        }
        return message;
    }

    /** Forgets every name and tears down what the test created, in one call. */
    public void cleanup() {
        messagesByAlias.clear();
        testContext.cleanup();
    }
}
