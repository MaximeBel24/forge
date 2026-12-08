package com.maxime.forge.security;

import org.junit.jupiter.api.Test;

import javax.crypto.SecretKey;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Une clé absente ou trop courte doit arrêter le démarrage, avec un message qui dit quoi faire.
class TokenConfigTest {

    private final TokenConfig tokenConfig = new TokenConfig();

    private static String randomBase64Key(int bytes) {
        byte[] key = new byte[bytes];
        new SecureRandom().nextBytes(key);
        return Base64.getEncoder().encodeToString(key);
    }

    @Test
    void refusesAnEmptySecret() {
        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> tokenConfig.jwtSigningKey(new JwtProperties("", Duration.ofDays(7))));
        assertTrue(error.getMessage().startsWith("La clé FORGE_JWT_SECRET est vide"), error.getMessage());
    }

    @Test
    void refusesASecretShorterThan256Bits() {
        // 31 octets : juste sous la limite. Et pas 16, le nombre de l'exemple : le message doit donner le vrai nombre.
        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> tokenConfig.jwtSigningKey(new JwtProperties(randomBase64Key(31), Duration.ofDays(7))));
        assertEquals("La clé FORGE_JWT_SECRET est trop courte : 31 octets, il en faut au moins 32 (256 bits) pour HS256",
                error.getMessage());
    }

    @Test
    void acceptsA256BitSecret() {
        SecretKey key = tokenConfig.jwtSigningKey(new JwtProperties(randomBase64Key(32), Duration.ofDays(7)));

        assertEquals("HmacSHA256", key.getAlgorithm());
        assertEquals(32, key.getEncoded().length);
    }
}
