package com.tfr.vigilant.config;

import com.tfr.vigilant.queue.MessageQueue;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.time.Duration;
import java.time.format.DateTimeParseException;
import java.util.Map;
import java.util.Properties;

/**
 * The application's settings, read from {@code application.properties} on the classpath. Each key
 * can be overridden, highest precedence first, by a {@code -D} system property of the same name or
 * by an environment variable named the way Spring Boot named them: upper case, dots to
 * underscores, dashes removed ({@code VIGILANT_API_KEY}, {@code SERVER_SERVLET_CONTEXTPATH}).
 */
public record ApplicationConfig(int port, String contextPath, VigilantApiProperties api, Duration statusRetention,
                                int queueCapacity) {

    public static final String PORT = "server.port";
    public static final String CONTEXT_PATH = "server.servlet.context-path";
    public static final String API_KEY = "vigilant.api.key";
    public static final String ALLOWED_SERVICES = "vigilant.api.allowedServices";
    public static final String STATUS_RETENTION = "vigilant.status.retention";
    public static final String QUEUE_CAPACITY = "vigilant.queue.capacity";

    private static final String FILE = "application.properties";

    /** Reads the classpath file, the system properties and the environment. */
    public static ApplicationConfig load() {
        return load(classpathFile(), System.getProperties(), System.getenv());
    }

    public static ApplicationConfig load(Properties file, Properties system, Map<String, String> env) {
        Source source = new Source(file, system, env);

        VigilantApiProperties api = new VigilantApiProperties();
        source.value(API_KEY).ifPresent(api::setKey);
        source.value(ALLOWED_SERVICES).ifPresent(api::setAllowedServices);

        int port = source.value(PORT).map(ApplicationConfig::parsePort).orElse(8080);
        String contextPath = source.value(CONTEXT_PATH).map(ApplicationConfig::normalizePath).orElse("");
        Duration statusRetention = source.value(STATUS_RETENTION)
                .map(ApplicationConfig::parseRetention).orElse(Duration.ofHours(1));

        int queueCapacity = source.value(QUEUE_CAPACITY)
                .map(ApplicationConfig::parseCapacity).orElse(MessageQueue.DEFAULT_CAPACITY);

        return new ApplicationConfig(port, contextPath, api, statusRetention, queueCapacity);
    }

    /** Keys that only ever stood in for a real one: the shipped file's and the built-in default. */
    private static final java.util.Set<String> PLACEHOLDER_KEYS = java.util.Set.of("replaceme", "localDefault");

    /**
     * Fails when the API key is blank or a placeholder, so the app cannot go live with a key that
     * is in the repository. Returns this config, for chaining.
     */
    public ApplicationConfig requireRealKey() {
        String key = api.getKey();
        if (key == null || key.isBlank() || PLACEHOLDER_KEYS.contains(key)) {
            throw new IllegalStateException(API_KEY + " is not set to a real key: set "
                    + envName(API_KEY) + ", or -D" + API_KEY);
        }
        return this;
    }

    /** A copy listening on another port, e.g. 0 for any free one. */
    public ApplicationConfig withPort(int newPort) {
        return new ApplicationConfig(newPort, contextPath, api, statusRetention, queueCapacity);
    }

    static String envName(String key) {
        return key.replace("-", "").replace('.', '_').toUpperCase();
    }

    private static int parsePort(String raw) {
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(PORT + " must be a number, got '" + raw + "'", e);
        }
    }

    private static int parseCapacity(String raw) {
        int capacity;
        try {
            capacity = Integer.parseInt(raw.trim());
        } catch (NumberFormatException e) {
            capacity = 0;
        }
        if (capacity < 1) {
            throw new IllegalArgumentException(QUEUE_CAPACITY + " must be a positive whole number, got '" + raw + "'");
        }
        return capacity;
    }

    private static Duration parseRetention(String raw) {
        Duration retention;
        try {
            retention = Duration.parse(raw.trim());
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException(STATUS_RETENTION + " must be an ISO-8601 duration such as PT1H, got '"
                    + raw + "'", e);
        }
        if (retention.isNegative() || retention.isZero()) {
            throw new IllegalArgumentException(STATUS_RETENTION + " must be longer than zero, got '" + raw + "'");
        }
        return retention;
    }

    /** {@code vigilant/} or {@code /vigilant/} to {@code /vigilant}; {@code /} to the root. */
    private static String normalizePath(String raw) {
        String path = raw.trim();
        while (path.endsWith("/")) path = path.substring(0, path.length() - 1);
        if (path.isEmpty()) return "";
        return path.startsWith("/") ? path : "/" + path;
    }

    static Properties classpathFile() {
        Properties properties = new Properties();
        try (InputStream in = ApplicationConfig.class.getClassLoader().getResourceAsStream(FILE)) {
            if (in != null) properties.load(in);
        } catch (IOException e) {
            throw new UncheckedIOException("could not read " + FILE, e);
        }
        return properties;
    }

    private record Source(Properties file, Properties system, Map<String, String> env) {
        java.util.Optional<String> value(String key) {
            String value = system.getProperty(key);
            if (value == null) value = env.get(envName(key));
            if (value == null) value = file.getProperty(key);
            return java.util.Optional.ofNullable(value);
        }
    }
}
