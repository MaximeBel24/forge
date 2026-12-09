package com.maxime.forge.security;

import com.maxime.forge.IntegrationTest;
import com.maxime.forge.TestAccounts;
import com.maxime.forge.account.Account;
import com.maxime.forge.account.Role;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.web.servlet.MockMvc;

import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Les règles de SecurityConfig : qui peut entrer (401 sinon), et qui peut faire quoi (403 sinon).
@IntegrationTest
@AutoConfigureMockMvc
class SecurityRulesTest {

    private static final String MUST_LOG_IN = "Connexion requise : envoie un jeton valide dans l'en-tête Authorization.";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TestAccounts accounts;

    @Autowired
    private TokenService tokenService;

    @Autowired
    private JwtEncoder jwtEncoder;

    @Autowired
    private JdbcClient jdbcClient;

    private Account julien;
    private Account maxime;

    @BeforeEach
    void cleanDatabase() {
        String database = jdbcClient.sql("SELECT current_database()").query(String.class).single();
        assertEquals("forge_test", database);

        jdbcClient.sql("TRUNCATE set_entries, workouts, exercises, accounts").update();
        julien = accounts.create("julien", Role.USER);
        maxime = accounts.create("maxime", Role.ADMIN);
    }

    private static String bearer(String token) {
        return "Bearer " + token;
    }

    // Un jeton bien formé et bien signé par la clé donnée, avec les dates choisies par le test.
    private static String signedToken(JwtEncoder encoder, Account account, Instant issuedAt, Instant expiresAt) {
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(account.getId().toString())
                .claim("roles", List.of(account.getRole().name()))
                .issuedAt(issuedAt)
                .expiresAt(expiresAt)
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    // ---------- 401 : pas de jeton, ou un jeton que Forge n'a pas signé tel quel ----------

    @Test
    void noTokenIs401() throws Exception {
        mockMvc.perform(get("/api/exercises"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, "Bearer"))   // « envoie un jeton Bearer »
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value(MUST_LOG_IN));
    }

    @Test
    void unknownUrlWithoutTokenIsAlso401() throws Exception {
        // La sécurité passe avant le routage : sans jeton, on n'apprend même pas que l'URL n'existe pas.
        mockMvc.perform(get("/api/exercices"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void garbageTokenIs401() throws Exception {
        mockMvc.perform(get("/api/exercises").header(HttpHeaders.AUTHORIZATION, bearer("nimportequoi")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value(MUST_LOG_IN));
    }

    @Test
    void tamperedTokenIs401() throws Exception {
        // julien remplace "USER" par "ADMIN" dans la partie centrale du jeton, sans pouvoir refaire la signature.
        String[] parts = tokenService.issue(julien).token().split("\\.");
        String payload = new String(Base64.getUrlDecoder().decode(parts[1]), StandardCharsets.UTF_8);
        String forged = payload.replace("\"roles\":[\"USER\"]", "\"roles\":[\"ADMIN\"]");
        assertTrue(forged.contains("\"roles\":[\"ADMIN\"]"), payload);
        String tampered = parts[0] + "."
                + Base64.getUrlEncoder().withoutPadding().encodeToString(forged.getBytes(StandardCharsets.UTF_8))
                + "." + parts[2];

        mockMvc.perform(get("/api/admin/accounts").header(HttpHeaders.AUTHORIZATION, bearer(tampered)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void tokenSignedWithAnotherKeyIs401() throws Exception {
        byte[] otherKey = new byte[32];
        new SecureRandom().nextBytes(otherKey);
        JwtEncoder otherEncoder = new NimbusJwtEncoder(new ImmutableSecret<>(new SecretKeySpec(otherKey, "HmacSHA256")));
        String token = signedToken(otherEncoder, maxime, Instant.now(), Instant.now().plus(Duration.ofHours(1)));

        mockMvc.perform(get("/api/admin/accounts").header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void expiredTokenIs401() throws Exception {
        // Expiré depuis 2 minutes : au-delà de la tolérance d'horloge de 60 secondes.
        Instant now = Instant.now();
        String token = signedToken(jwtEncoder, julien, now.minus(Duration.ofDays(7)), now.minus(Duration.ofMinutes(2)));

        mockMvc.perform(get("/api/exercises").header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value(MUST_LOG_IN));
    }

    // ---------- 403 : connecté, mais pas le bon rôle ----------

    @Test
    void userCannotUseAdminRoutes() throws Exception {
        mockMvc.perform(get("/api/admin/accounts").with(accounts.as(julien)))
                .andExpect(status().isForbidden())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("Accès refusé : ton compte n'a pas le droit de faire ça."));
    }

    @Test
    void userCanUseTheRestOfTheApi() throws Exception {
        mockMvc.perform(get("/api/exercises").with(accounts.as(julien)))
                .andExpect(status().isOk());
    }

    @Test
    void adminCanUseAdminRoutes() throws Exception {
        mockMvc.perform(get("/api/admin/accounts").with(accounts.as(maxime)))
                .andExpect(status().isOk());
    }
}
