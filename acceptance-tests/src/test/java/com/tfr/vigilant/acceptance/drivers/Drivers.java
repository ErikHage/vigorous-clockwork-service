package com.tfr.vigilant.acceptance.drivers;

import com.tfr.vigilant.acceptance.support.ApiClient;
import com.tfr.vigilant.acceptance.support.Resources.ResourceRegistry;

/** Every driver, built once over a client that carries no credentials. */
public record Drivers(MessagesDriver messages, AuthenticationDriver authentication) {

    public static Drivers create(ApiClient client, ResourceRegistry registry) {
        return new Drivers(new MessagesDriver(client, registry), new AuthenticationDriver(client));
    }
}
