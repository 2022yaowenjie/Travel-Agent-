package com.example.travelagent.integration.amap;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "amap")
public record AmapProperties(String baseUrl, String key) {

    public boolean configured() {
        return key != null && !key.isBlank();
    }
}
