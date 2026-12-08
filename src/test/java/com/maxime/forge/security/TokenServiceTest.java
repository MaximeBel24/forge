package com.maxime.forge.security;

import com.maxime.forge.IntegrationTest;
import com.maxime.forge.account.Account;
import com.maxime.forge.account.Role;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;

import java.time.Duration;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

// Ce que contient un jeton signé par Forge, relu par le décodeur de l'application.
@IntegrationTest
class TokenServiceTest {

    @Autowired
    private TokenService tokenService;

    @Autowired
    private JwtDecoder jwtDecoder;

    @Test
    void tokenCarriesTheAccount() {
        Account julien = new Account("julien", "{bcrypt}pas-utile-ici", Role.USER);  // le jeton n'a pas besoin de la base

        TokenResponse response = tokenService.issue(julien);
        Jwt jwt = jwtDecoder.decode(response.token());                              // vérifie aussi la signature

        assertEquals("HS256", jwt.getHeaders().get("alg"));
        assertEquals(julien.getId().toString(), jwt.getSubject());                 // « sub » : qui est connecté
        assertEquals("julien", jwt.getClaimAsString("username"));
        assertEquals(List.of("USER"), jwt.getClaimAsStringList("roles"));
    }

    @Test
    void tokenLastsSevenDays() {
        Account maxime = new Account("maxime", "{bcrypt}pas-utile-ici", Role.ADMIN);

        TokenResponse response = tokenService.issue(maxime);
        Jwt jwt = jwtDecoder.decode(response.token());

        assertEquals(Duration.ofDays(7), Duration.between(jwt.getIssuedAt(), jwt.getExpiresAt()));
        assertEquals(jwt.getExpiresAt(), response.expiresAt().truncatedTo(ChronoUnit.SECONDS));
    }
}
