package com.tfr.vigilant.acceptance.support;

import com.tfr.vigilant.acceptance.support.Fixtures.NewMessage;

/**
 * What the drivers return, and the teardown registry.
 *
 * <p>Enqueued messages cannot be torn down: the app has no endpoint to remove one. They are
 * harmless, since the app consumes and drops every message within about five seconds, so nothing
 * is registered today. The registry is kept so the first deletable resource has a home.
 */
public final class Resources {

    private Resources() {
    }

    /** A message the app accepted, with the id it assigned. */
    public record AcceptedMessage(String messageId, NewMessage input) {
    }

    /** Something to delete after the test, newest first. */
    public record TrackedResource(String kind, String id, String label) {
    }

    @FunctionalInterface
    public interface ResourceRegistry {
        void register(TrackedResource resource);
    }
}
