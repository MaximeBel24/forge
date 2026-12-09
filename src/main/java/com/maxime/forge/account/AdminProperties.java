package com.maxime.forge.account;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("forge.admin")
public record AdminProperties(
        String username,
        String password
) {
}
