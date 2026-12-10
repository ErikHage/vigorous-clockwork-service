package com.tfr.vigilant.acceptance.setup;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

/**
 * The suite's configuration. Each key is read from the environment, then a {@code -D} system
 * property, then the gitignored {@code acceptance.properties} on the test classpath.
 */
public record AcceptanceConfig(URI baseUrl, String service, String key, Duration requestTimeout) {

    public static final String BASE_URL = "ACCEPTANCE_BASE_URL";
    public static final String SERVICE = "ACCEPTANCE_SERVICE";
    public static final String KEY = "ACCEPTANCE_KEY";
    public static final String REQUEST_TIMEOUT_MS = "ACCEPTANCE_REQUEST_TIMEOUT_MS";

    private static final String PROPERTIES_FILE = "acceptance.properties";
    private static AcceptanceConfig cached;

    /** Loads the config once per run; later calls return the same instance. */
    public static synchronized AcceptanceConfig load() {
        if (cached == null) {
            cached = read(propertiesFile());
        }
        return cached;
    }

    private static AcceptanceConfig read(Properties file) {
        List<String> missing = new ArrayList<>();
        String baseUrl = lookup(BASE_URL, file, missing);
        String service = lookup(SERVICE, file, missing);
        String key = lookup(KEY, file, missing);

        if (!missing.isEmpty()) {
            throw new AcceptanceConfigException("missing config: " + String.join(", ", missing)
                    + ". Copy src/test/resources/" + PROPERTIES_FILE + ".example to "
                    + PROPERTIES_FILE + " beside it and fill it in, or set them as environment"
                    + " variables.");
        }

        String timeout = optional(REQUEST_TIMEOUT_MS, file);
        Duration requestTimeout = Duration.ofMillis(timeout == null ? 10_000 : parseTimeout(timeout));

        return new AcceptanceConfig(URI.create(stripTrailingSlash(baseUrl)), service, key, requestTimeout);
    }

    private static String lookup(String name, Properties file, List<String> missing) {
        String value = optional(name, file);
        if (value == null) {
            missing.add(name);
        }
        return value;
    }

    private static String optional(String name, Properties file) {
        String value = System.getenv(name);
        if (blank(value)) value = System.getProperty(name);
        if (blank(value)) value = file.getProperty(name);
        return blank(value) ? null : value.trim();
    }

    private static long parseTimeout(String raw) {
        try {
            return Long.parseLong(raw);
        } catch (NumberFormatException e) {
            throw new AcceptanceConfigException(REQUEST_TIMEOUT_MS + " must be a number of"
                    + " milliseconds, got '" + raw + "'");
        }
    }

    private static Properties propertiesFile() {
        Properties properties = new Properties();
        try (InputStream in = AcceptanceConfig.class.getClassLoader().getResourceAsStream(PROPERTIES_FILE)) {
            if (in != null) {
                properties.load(in);
            }
        } catch (IOException e) {
            throw new AcceptanceConfigException("could not read " + PROPERTIES_FILE + ": " + e.getMessage());
        }
        return properties;
    }

    private static boolean blank(String value) {
        return value == null || value.isBlank();
    }

    private static String stripTrailingSlash(String url) {
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }

    public static final class AcceptanceConfigException extends RuntimeException {
        public AcceptanceConfigException(String message) {
            super(message);
        }
    }
}
