package com.tfr.vigilant.acceptance.dsl;

import com.lmax.simpledsl.api.RequiredArg;

/**
 * Declarations more than one step shares. Each is a factory returning a new instance, because the
 * library's declarations are mutable.
 */
public final class Params {

    private Params() {
    }

    /** The name a spec gives something, to refer to it in a later step. */
    public static RequiredArg alias(String name) {
        return new RequiredArg(name);
    }

    /** Who makes the call. Required: a defaulted caller hides what a test depends on. */
    public static RequiredArg actor() {
        return new RequiredArg("as");
    }

    /** The message type, sent as written, so an unknown one can be sent too. */
    public static RequiredArg messageType() {
        return new RequiredArg("type");
    }

    /** What a step should do, e.g. {@code expect: accepted | is rejected}. */
    public static RequiredArg outcome(String... values) {
        return new RequiredArg("expect").setAllowedValues(values);
    }
}
