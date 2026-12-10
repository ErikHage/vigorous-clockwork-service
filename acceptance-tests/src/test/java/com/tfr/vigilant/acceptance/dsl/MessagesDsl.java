package com.tfr.vigilant.acceptance.dsl;

import com.lmax.simpledsl.api.DslParams;
import com.lmax.simpledsl.api.OptionalArg;
import com.lmax.simpledsl.api.RequiredArg;
import com.tfr.vigilant.acceptance.drivers.MessagesDriver;
import com.tfr.vigilant.acceptance.support.Actor;
import com.tfr.vigilant.acceptance.support.Fixtures.NewMessage;
import com.tfr.vigilant.acceptance.support.Resources.AcceptedMessage;

import java.time.Duration;
import java.util.List;

import static com.tfr.vigilant.acceptance.dsl.Params.actor;
import static com.tfr.vigilant.acceptance.dsl.Params.alias;
import static com.tfr.vigilant.acceptance.dsl.Params.messageType;
import static com.tfr.vigilant.acceptance.support.Fixtures.FIXTURE_PREFIX;
import static com.tfr.vigilant.acceptance.support.Fixtures.aMessage;
import static com.tfr.vigilant.acceptance.support.Fixtures.uniqueSuffix;

public final class MessagesDsl {

    private final World world;
    private final MessagesDriver messages;

    public MessagesDsl(World world, MessagesDriver messages) {
        this.world = world;
        this.messages = messages;
    }

    /** {@code as}, {@code message} (the alias), {@code type}; {@code content} is generated when omitted. */
    public void enqueue(String... args) {
        DslParams params = DslParams.create(args,
                actor(), alias("message"), messageType(), new OptionalArg("content"));
        Actor caller = world.actorFor(params.value("as"));

        NewMessage input = aMessage(params.value("message"), params.value("type"));
        if (params.hasValue("content")) input = input.withContent(params.value("content"));

        world.nameMessage(params.value("message"), messages.enqueueReturnsMessageId(caller, input));
    }

    /** As {@link #enqueue}, with {@code field} (a name the app does not know) added to the body. */
    public void enqueueWithUnknownField(String... args) {
        DslParams params = DslParams.create(args,
                actor(), alias("message"), messageType(), new RequiredArg("field"));
        Actor caller = world.actorFor(params.value("as"));

        NewMessage input = aMessage(params.value("message"), params.value("type"));
        world.nameMessage(params.value("message"), messages.enqueueWithUnknownFieldReturnsMessageId(
                caller, input, params.value("field"), FIXTURE_PREFIX + "-ignored"));
    }

    /** {@code messages}: the aliases, comma separated. Makes no call. */
    public void checkIdsDistinct(String... args) {
        DslParams params = DslParams.create(args,
                new RequiredArg("messages").setAllowMultipleValues());

        List<AcceptedMessage> named = params.valuesAsList("messages").stream()
                .map(world::messageNamed)
                .toList();
        messages.messageIdsAreDistinct(named);
    }

    /** {@code as}, {@code type}: a type the app does not know. */
    public void checkUnknownTypeIsRejected(String... args) {
        DslParams params = DslParams.create(args, actor(), messageType());
        Actor caller = world.actorFor(params.value("as"));

        messages.enqueueOfUnknownTypeIsRejectedAsBadRequest(caller, aMessage("unknown-type", params.value("type")));
    }

    /** {@code as}. A body with no {@code type} field. */
    public void checkMissingTypeIsRejected(String... args) {
        DslParams params = DslParams.create(args, actor());
        Actor caller = world.actorFor(params.value("as"));

        messages.enqueueWithoutTypeIsRejectedAsBadRequest(caller, aMessage("missing-type", "LOG"));
    }

    /** {@code as}, {@code message}: an alias enqueued earlier. Waits up to 15s, as the consumer runs every 5s. */
    public void checkProcessed(String... args) {
        DslParams params = DslParams.create(args, actor(), alias("message"));
        Actor caller = world.actorFor(params.value("as"));

        messages.statusBecomesProcessed(caller, world.messageNamed(params.value("message")), Duration.ofSeconds(15));
    }

    /** {@code as}. Asks for the status of an id the app never issued. */
    public void checkUnknownMessageIsNotFound(String... args) {
        DslParams params = DslParams.create(args, actor());
        Actor caller = world.actorFor(params.value("as"));

        messages.statusOfUnknownMessageIsNotFound(caller, FIXTURE_PREFIX + "-never-issued-" + uniqueSuffix());
    }

    /** {@code as}, {@code type}. A body with a {@code type} and no {@code content} field. */
    public void checkMissingContentIsRejected(String... args) {
        DslParams params = DslParams.create(args, actor(), messageType());
        Actor caller = world.actorFor(params.value("as"));

        messages.enqueueWithoutContentIsRejectedAsBadRequest(caller, aMessage("missing-content", params.value("type")));
    }

    /** {@code as}, {@code body: not json | missing}. */
    public void checkMalformedBodyIsRejected(String... args) {
        DslParams params = DslParams.create(args,
                actor(), new RequiredArg("body").setAllowedValues("not json", "missing"));
        Actor caller = world.actorFor(params.value("as"));

        switch (params.value("body")) {
            case "missing" -> messages.enqueueWithoutBodyIsRejectedAsBadRequest(caller);
            default -> messages.enqueueOfMalformedJsonIsRejectedAsBadRequest(caller);
        }
    }

    /** {@code as}. A good message, sent as {@code text/plain}. */
    public void checkWrongContentTypeIsRejected(String... args) {
        DslParams params = DslParams.create(args, actor());
        Actor caller = world.actorFor(params.value("as"));

        messages.enqueueAsPlainTextIsRejectedAsUnsupportedMediaType(caller, aMessage("plain-text", "LOG"));
    }
}
