package com.tfr.vigilant.acceptance.support;

import com.tfr.vigilant.acceptance.drivers.Drivers;
import com.tfr.vigilant.acceptance.setup.AcceptanceConfig;
import com.tfr.vigilant.acceptance.support.Resources.ResourceRegistry;
import com.tfr.vigilant.acceptance.support.Resources.TrackedResource;

import java.util.ArrayDeque;
import java.util.Deque;

/** The plumbing: config, the client, the drivers, the teardown registry and the identities. */
public final class TestContext {

    private final AcceptanceConfig config;
    private final Drivers drivers;
    private final Deque<TrackedResource> created = new ArrayDeque<>();

    private TestContext(AcceptanceConfig config) {
        this.config = config;
        ResourceRegistry registry = created::push;
        this.drivers = Drivers.create(new ApiClient(config.baseUrl(), config.requestTimeout()), registry);
    }

    public static TestContext create() {
        return new TestContext(AcceptanceConfig.load());
    }

    public Drivers drivers() {
        return drivers;
    }

    /** The configured allowed service, with the app's key. */
    public Actor service() {
        return new Actor(config.service(), config.key());
    }

    /**
     * Deletes what the test created, newest first, best effort, never masking the test's own
     * failure. No resource kind can be deleted yet (see {@link Resources}), so nothing is
     * registered and there is nothing to do; add the delete here with the first one.
     */
    public void cleanup() {
        created.clear();
    }
}
