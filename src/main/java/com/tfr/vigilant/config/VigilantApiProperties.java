package com.tfr.vigilant.config;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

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

    public void setAllowedServices(String allowedServices) {
        String[] split = allowedServices.split(",");
        this.allowedServices = new HashSet<>(Arrays.asList(split));
    }
}
