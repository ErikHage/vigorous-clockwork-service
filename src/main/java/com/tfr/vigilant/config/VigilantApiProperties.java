package com.tfr.vigilant.config;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

public class VigilantApiProperties {

    private String key = "localDefault";
    private Set<String> allowedServices = Set.of();

    public String getKey() {
        return key;
    }

    public void setKey(String key) {
        this.key = key;
    }

    public Set<String> getAllowedServices() {
        return allowedServices;
    }

    /** Comma separated; each name is trimmed, and empty entries are dropped. */
    public void setAllowedServices(String allowedServices) {
        this.allowedServices = Arrays.stream(allowedServices.split(","))
                .map(String::trim)
                .filter(name -> !name.isEmpty())
                .collect(Collectors.toUnmodifiableSet());
    }
}
