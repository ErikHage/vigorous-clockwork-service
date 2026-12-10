package com.tfr.vigilant.config;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.Map;
import java.util.Properties;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ApplicationConfigTest {

    private static Properties properties(String... keyValues) {
        Properties properties = new Properties();
        for (int i = 0; i < keyValues.length; i += 2) {
            properties.setProperty(keyValues[i], keyValues[i + 1]);
        }
        return properties;
    }

    @Test
    void shouldReadTheShippedApplicationProperties() {
        ApplicationConfig config = ApplicationConfig.load(
                ApplicationConfig.classpathFile(), new Properties(), Map.of());

        assertEquals(8080, config.port());
        assertEquals("/vigilant", config.contextPath());
        assertEquals("replaceme", config.api().getKey());
        assertEquals(Set.of("service1", "service2"), config.api().getAllowedServices());
    }

    @Test
    void shouldDefaultWhenNothingIsSet() {
        ApplicationConfig config = ApplicationConfig.load(properties(), new Properties(), Map.of());

        assertEquals(8080, config.port());
        assertEquals("", config.contextPath());
        assertEquals("localDefault", config.api().getKey());
        assertEquals(Set.of(), config.api().getAllowedServices());
    }

    @Test
    void shouldReadKeyAndAllowedServicesFromTheFile() {
        ApplicationConfig config = ApplicationConfig.load(
                properties("vigilant.api.key", "a-key", "vigilant.api.allowedServices", "service1,service2"),
                new Properties(), Map.of());

        assertEquals("a-key", config.api().getKey());
        assertEquals(Set.of("service1", "service2"), config.api().getAllowedServices());
    }

    @Test
    void shouldLetTheEnvironmentOverrideTheFileWithBootStyleNames() {
        ApplicationConfig config = ApplicationConfig.load(
                properties("vigilant.api.key", "from-file", "server.port", "8080",
                        "server.servlet.context-path", "/vigilant"),
                new Properties(),
                Map.of("VIGILANT_API_KEY", "from-env",
                        "VIGILANT_API_ALLOWEDSERVICES", "service9",
                        "SERVER_PORT", "9090",
                        "SERVER_SERVLET_CONTEXTPATH", "/other"));

        assertEquals("from-env", config.api().getKey());
        assertEquals(Set.of("service9"), config.api().getAllowedServices());
        assertEquals(9090, config.port());
        assertEquals("/other", config.contextPath());
    }

    @Test
    void shouldLetSystemPropertiesOverrideTheEnvironment() {
        ApplicationConfig config = ApplicationConfig.load(
                properties("vigilant.api.key", "from-file"),
                properties("vigilant.api.key", "from-system"),
                Map.of("VIGILANT_API_KEY", "from-env"));

        assertEquals("from-system", config.api().getKey());
    }

    @Test
    void shouldNormalizeTheContextPath() {
        assertEquals("/vigilant", contextPathFor("vigilant/"));
        assertEquals("/vigilant", contextPathFor("/vigilant/"));
        assertEquals("", contextPathFor("/"));
    }

    @Test
    void shouldRejectAPortThatIsNotANumber() {
        IllegalArgumentException thrown = assertThrows(IllegalArgumentException.class, () ->
                ApplicationConfig.load(properties("server.port", "eighty"), new Properties(), Map.of()));

        assertEquals("server.port must be a number, got 'eighty'", thrown.getMessage());
    }

    @Test
    void shouldNameEnvironmentVariablesTheWayBootDid() {
        assertEquals("SERVER_SERVLET_CONTEXTPATH", ApplicationConfig.envName("server.servlet.context-path"));
        assertEquals("VIGILANT_API_ALLOWEDSERVICES", ApplicationConfig.envName("vigilant.api.allowedServices"));
    }

    private static String contextPathFor(String raw) {
        return ApplicationConfig.load(properties("server.servlet.context-path", raw), new Properties(), Map.of())
                .contextPath();
    }

    @Test
    void shouldRefuseAPlaceholderKey() {
        for (String placeholder : new String[] {"replaceme", "localDefault", "", "   "}) {
            ApplicationConfig config = ApplicationConfig.load(
                    properties(ApplicationConfig.API_KEY, placeholder), new Properties(), Map.of());

            IllegalStateException e = assertThrows(IllegalStateException.class, config::requireRealKey,
                    "key '" + placeholder + "'");
            assertEquals("vigilant.api.key is not set to a real key: set VIGILANT_API_KEY, or -Dvigilant.api.key",
                    e.getMessage());
        }
    }

    @Test
    void shouldRefuseTheBuiltInDefaultWhenNoKeyIsConfigured() {
        ApplicationConfig config = ApplicationConfig.load(new Properties(), new Properties(), Map.of());

        assertThrows(IllegalStateException.class, config::requireRealKey);
    }

    @Test
    void shouldAcceptAKeyFromTheEnvironmentOverThePlaceholder() {
        ApplicationConfig config = ApplicationConfig.load(
                ApplicationConfig.classpathFile(), new Properties(), Map.of("VIGILANT_API_KEY", "a-real-key"));

        assertEquals(config, config.requireRealKey());
    }

    @Test
    void shouldKeepStatusesForAnHourByDefault() {
        ApplicationConfig config = ApplicationConfig.load(new Properties(), new Properties(), Map.of());

        assertEquals(Duration.ofHours(1), config.statusRetention());
    }

    @Test
    void shouldReadTheStatusRetention() {
        ApplicationConfig config = ApplicationConfig.load(new Properties(), new Properties(),
                Map.of("VIGILANT_STATUS_RETENTION", "PT15M"));

        assertEquals(Duration.ofMinutes(15), config.statusRetention());
    }

    @Test
    void shouldRejectAStatusRetentionThatIsNotADuration() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> ApplicationConfig.load(
                properties(ApplicationConfig.STATUS_RETENTION, "1 hour"), new Properties(), Map.of()));
        assertEquals("vigilant.status.retention must be an ISO-8601 duration such as PT1H, got '1 hour'",
                e.getMessage());
    }

    @Test
    void shouldRejectAStatusRetentionThatIsNotPositive() {
        for (String raw : new String[] {"PT0S", "-PT1H"}) {
            IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> ApplicationConfig.load(
                    properties(ApplicationConfig.STATUS_RETENTION, raw), new Properties(), Map.of()));
            assertEquals("vigilant.status.retention must be longer than zero, got '" + raw + "'", e.getMessage());
        }
    }

    @Test
    void shouldCapTheQueueAtTenThousandByDefault() {
        ApplicationConfig config = ApplicationConfig.load(new Properties(), new Properties(), Map.of());

        assertEquals(10_000, config.queueCapacity());
    }

    @Test
    void shouldReadTheQueueCapacity() {
        ApplicationConfig config = ApplicationConfig.load(new Properties(), new Properties(),
                Map.of("VIGILANT_QUEUE_CAPACITY", " 250 "));

        assertEquals(250, config.queueCapacity());
    }

    @Test
    void shouldRejectAQueueCapacityThatIsNotAPositiveWholeNumber() {
        for (String raw : new String[] {"0", "-1", "ten", "1.5", ""}) {
            IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> ApplicationConfig.load(
                    properties(ApplicationConfig.QUEUE_CAPACITY, raw), new Properties(), Map.of()));
            assertEquals("vigilant.queue.capacity must be a positive whole number, got '" + raw + "'", e.getMessage());
        }
    }
}
