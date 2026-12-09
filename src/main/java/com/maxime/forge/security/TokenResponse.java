package com.maxime.forge.security;

import java.time.Instant;

public record TokenResponse(
        String token,
        Instant expiresAt
) {
}
