package com.tfr.vigilant.acceptance.dsl;

import com.lmax.simpledsl.api.DslParams;
import com.lmax.simpledsl.api.OptionalArg;
import com.lmax.simpledsl.api.SimpleDslArg;
import com.tfr.vigilant.acceptance.drivers.AuthenticationDriver;
import com.tfr.vigilant.acceptance.support.Actor;
import com.tfr.vigilant.acceptance.support.ForgedCredentials;

import static com.tfr.vigilant.acceptance.dsl.Params.actor;
import static com.tfr.vigilant.acceptance.dsl.Params.alias;
import static com.tfr.vigilant.acceptance.support.Fixtures.aMessage;

public final class AuthenticationDsl {

    private final World world;
    private final AuthenticationDriver authentication;

    public AuthenticationDsl(World world, AuthenticationDriver authentication) {
        this.world = world;
        this.authentication = authentication;
    }

    /**
     * {@code as}; {@code forge: wrong key | unknown service | no key | no service}, what is wrong
     * with the caller's credentials. {@code as: anonymous} sends none, so takes no {@code forge}.
     */
    public void checkEnqueueIsRejected(String... args) {
        DslParams params = DslParams.create(args, actor(), forge());

        authentication.enqueueIsRejectedAsUnauthorized(forgedCaller(params), aMessage("rejected", "LOG"));
    }

    /**
     * As {@link #checkEnqueueIsRejected}, for reading the status of {@code message}, an alias
     * enqueued earlier: the app must not say whether the id exists.
     */
    public void checkStatusIsRejected(String... args) {
        DslParams params = DslParams.create(args, actor(), forge(), alias("message"));

        authentication.statusIsRejectedAsUnauthorized(forgedCaller(params), world.messageNamed(params.value("message")));
    }

    private static SimpleDslArg forge() {
        return new OptionalArg("forge").setAllowedValues("wrong key", "unknown service", "no key", "no service");
    }

    private Actor forgedCaller(DslParams params) {
        String as = params.value("as");
        Actor caller = world.actorFor(as);

        if (as.equals(World.ANONYMOUS) && params.hasValue("forge")) {
            throw new IllegalArgumentException("as: anonymous sends no credentials, so there is nothing to forge");
        }
        if (!as.equals(World.ANONYMOUS) && !params.hasValue("forge")) {
            throw new IllegalArgumentException("as: " + as + " has good credentials -- say what is wrong"
                    + " with them in forge: wrong key | unknown service | no key | no service");
        }

        return !params.hasValue("forge") ? caller : switch (params.value("forge")) {
            case "wrong key" -> ForgedCredentials.withWrongKey(caller);
            case "unknown service" -> ForgedCredentials.withUnknownService(caller);
            case "no key" -> ForgedCredentials.withoutKey(caller);
            default -> ForgedCredentials.withoutService(caller);
        };
    }
}
