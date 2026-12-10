package com.tfr.vigilant.config;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.Map;
import java.util.Properties;

/**
 * The application's settings, read from {@code application.properties} on the classpath. Each key
 * can be overridden, highest precedence first, by a {@code -D} system property of the same name or
 * by an environment variable named the way Spring Boot named them: upper case, dots to
 * underscores, dashes removed ({@code VIGILANT_API_KEY}, {@code SERVER_SERVLET_CONTEXTPATH}).
 */
public record ApplicationConfig(int port, String contextPath, VigilantApiProperties api) {

    public static final String PORT = "server.port";
    public static final String CONTEXT_PATH = "server.servlet.context-path";
    public static final String API_KEY = "vigilant.api.key";
    public static final String ALLOWED_SERVICES = "vigilant.api.allowedServices";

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

        return new ApplicationConfig(port, contextPath, api);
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
        return new ApplicationConfig(newPort, contextPath, api);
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
