package com.tfr.vigilant.config;

import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class VigilantApiPropertiesTest {

    @Configuration
    @EnableConfigurationProperties(VigilantApiProperties.class)
    static class PropertiesConfig {
    }

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withUserConfiguration(PropertiesConfig.class);

    @Test
    void shouldDefaultToLocalKeyAndNoServices() {
        VigilantApiProperties properties = new VigilantApiProperties();

        assertEquals("localDefault", properties.getKey());
        assertEquals(Set.of(), properties.getAllowedServices());
    }

    @Test
    void shouldSplitAllowedServicesOnCommas() {
        VigilantApiProperties properties = new VigilantApiProperties();

        properties.setAllowedServices("service1,service2");

        assertEquals(Set.of("service1", "service2"), properties.getAllowedServices());
    }

    // DocumentsCurrentBehavior: whitespace is kept. Should trim each service name.
    @Test
    void shouldKeepWhitespaceAroundServiceNames() {
        VigilantApiProperties properties = new VigilantApiProperties();

        properties.setAllowedServices("service1, service2");

        assertEquals(Set.of("service1", " service2"), properties.getAllowedServices());
    }

    @Test
    void shouldBindKeyAndAllowedServicesFromProperties() {
        contextRunner
                .withPropertyValues(
                        "vigilant.api.key=a-key",
                        "vigilant.api.allowedServices=service1,service2")
                .run(context -> {
                    VigilantApiProperties properties = context.getBean(VigilantApiProperties.class);

                    assertEquals("a-key", properties.getKey());
                    assertEquals(Set.of("service1", "service2"), properties.getAllowedServices());
                });
    }

    @Test
    void shouldBindAllowedServicesFromKebabCaseProperty() {
        contextRunner
                .withPropertyValues("vigilant.api.allowed-services=service1")
                .run(context -> {
                    VigilantApiProperties properties = context.getBean(VigilantApiProperties.class);

                    assertEquals(Set.of("service1"), properties.getAllowedServices());
                });
    }
}
