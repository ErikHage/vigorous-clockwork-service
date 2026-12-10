package com.tfr.vigilant.acceptance.setup;

import com.fasterxml.jackson.databind.JsonNode;
import com.tfr.vigilant.acceptance.support.ApiClient;
import com.tfr.vigilant.acceptance.support.ApiResponse;
import com.tfr.vigilant.acceptance.support.ServiceUnreachableException;
import org.junit.jupiter.api.extension.BeforeAllCallback;
import org.junit.jupiter.api.extension.ExtensionContext;

import java.util.Map;

import static org.junit.jupiter.api.extension.ExtensionContext.Namespace.GLOBAL;

/**
 * Probes the app once per run, before any test, and turns each way the suite can be misconfigured
 * into one message naming the fix. A failure is remembered, so every later test class reports the
 * same message instead of probing again.
 *
 * <p>The app has no health endpoint, so the probe uses the enqueue endpoint without sending a
 * message the app would queue: once with no credentials (expects 401), and once with the
 * configured credentials and a type the app does not know (expects 400).
 */
public final class Preflight implements BeforeAllCallback {

    private static final String PATH = "/messages/enqueue";
    private static final String PROBE_BODY = "{\"type\":\"ACC_PREFLIGHT_NOT_A_TYPE\",\"content\":\"acc-preflight\"}";

    @Override
    public void beforeAll(ExtensionContext context) {
        Outcome outcome = context.getRoot().getStore(GLOBAL)
                .computeIfAbsent(Preflight.class, key -> probe(), Outcome.class);
        if (outcome.failure() != null) {
            throw outcome.failure();
        }
    }

    private static Outcome probe() {
        try {
            AcceptanceConfig config = AcceptanceConfig.load();
            ApiClient client = new ApiClient(config.baseUrl(), config.requestTimeout());
            checkItIsThisService(config, client);
            checkCredentials(config, client);
            return new Outcome(null);
        } catch (RuntimeException e) {
            return new Outcome(new PreflightFailedException(e.getMessage(), e));
        }
    }

    private static void checkItIsThisService(AcceptanceConfig config, ApiClient client) {
        ApiResponse response;
        try {
            response = client.postRaw(PATH, PROBE_BODY, "application/json");
        } catch (ServiceUnreachableException e) {
            throw new IllegalStateException(e.getMessage(), e);
        }

        if (response.status() == 404) {
            throw new IllegalStateException(config.baseUrl() + PATH + " is not found. Check that"
                    + " ACCEPTANCE_BASE_URL includes the app's context path, e.g."
                    + " http://localhost:8080/vigilant\n  " + response.describe());
        }
        if (response.status() != 401 || !"Request Unauthorized".equals(text(response.body(), "response"))) {
            throw new IllegalStateException(config.baseUrl() + " does not answer like vigorous-clockwork-service:"
                    + " a request with no credentials should get 401 \"Request Unauthorized\".\n  "
                    + response.describe());
        }
    }

    private static void checkCredentials(AcceptanceConfig config, ApiClient client) {
        ApiResponse response = client
                .withHeaders(Map.of("vigilant-service", config.service(), "vigilant-key", config.key()))
                .postRaw(PATH, PROBE_BODY, "application/json");

        if (response.status() == 401) {
            throw new IllegalStateException("the app rejected the configured credentials."
                    + " ACCEPTANCE_SERVICE (\"" + config.service() + "\") must be listed in the app's"
                    + " vigilant.api.allowedServices, and ACCEPTANCE_KEY must equal its"
                    + " vigilant.api.key.\n  " + response.describe());
        }
        if (response.status() != 400) {
            throw new IllegalStateException("with the configured credentials, a message of unknown"
                    + " type should get 400.\n  " + response.describe());
        }
    }

    private static String text(JsonNode body, String field) {
        if (body == null || !body.isObject() || body.get(field) == null) return null;
        return body.get(field).asText();
    }

    private record Outcome(PreflightFailedException failure) {
    }

    public static final class PreflightFailedException extends RuntimeException {
        PreflightFailedException(String problem, Throwable cause) {
            super("Preflight failed: " + problem, cause);
        }
    }
}
