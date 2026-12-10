package com.tfr.vigilant.acceptance.support;

import static com.tfr.vigilant.acceptance.support.Fixtures.FIXTURE_PREFIX;
import static com.tfr.vigilant.acceptance.support.Fixtures.uniqueSuffix;

/** Credentials derived from a real caller, each wrong in exactly one way. */
public final class ForgedCredentials {

    private ForgedCredentials() {
    }

    public static Actor withWrongKey(Actor real) {
        return new Actor(real.service(), real.key() + "-" + uniqueSuffix());
    }

    public static Actor withUnknownService(Actor real) {
        return new Actor(FIXTURE_PREFIX + "-unknown-service-" + uniqueSuffix(), real.key());
    }

    public static Actor withoutKey(Actor real) {
        return new Actor(real.service(), null);
    }

    public static Actor withoutService(Actor real) {
        return new Actor(null, real.key());
    }
}
