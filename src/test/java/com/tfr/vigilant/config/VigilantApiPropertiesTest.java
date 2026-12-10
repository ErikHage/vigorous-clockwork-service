package com.tfr.vigilant.config;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class VigilantApiPropertiesTest {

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

    @Test
    void shouldTrimServiceNames() {
        VigilantApiProperties properties = new VigilantApiProperties();

        properties.setAllowedServices(" service1 , service2");

        assertEquals(Set.of("service1", "service2"), properties.getAllowedServices());
    }

    @Test
    void shouldDropEmptyServiceNames() {
        VigilantApiProperties properties = new VigilantApiProperties();

        properties.setAllowedServices("service1,, ,service2,");

        assertEquals(Set.of("service1", "service2"), properties.getAllowedServices());
    }
}
