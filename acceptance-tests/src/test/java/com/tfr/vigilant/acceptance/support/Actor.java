package com.tfr.vigilant.acceptance.support;

/**
 * Who makes a call: the {@code vigilant-service} and {@code vigilant-key} it sends. A
 * {@code null} field is not sent at all.
 */
public record Actor(String service, String key) {
    public static final Actor ANONYMOUS = new Actor(null, null);
}
