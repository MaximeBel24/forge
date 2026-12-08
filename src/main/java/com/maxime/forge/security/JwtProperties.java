package com.maxime.forge.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties("forge.jwt")
public record JwtProperties(
        String secret,
        Duration lifetime
) {
}
