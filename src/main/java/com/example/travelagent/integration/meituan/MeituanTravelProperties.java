package com.example.travelagent.integration.meituan;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "travel.meituan")
public record MeituanTravelProperties(
        boolean enabled,
        String token,
        String cliPackage,
        String channel,
        Duration timeout,
        int maxOutputCharacters
) {
    public MeituanTravelProperties {
        cliPackage = cliPackage == null || cliPackage.isBlank()
                ? "@meituan-travel/ht-ai@latest" : cliPackage.trim();
        channel = channel == null || channel.isBlank()
                ? "meituan-developer" : channel.trim();
        timeout = timeout == null ? Duration.ofSeconds(150) : timeout;
        maxOutputCharacters = maxOutputCharacters < 1 ? 60_000 : maxOutputCharacters;
    }

    public boolean configured() {
        return enabled && token != null && !token.isBlank();
    }
}
