package com.maxime.forge.security;

import com.jayway.jsonpath.JsonPath;
import com.maxime.forge.IntegrationTest;
import com.maxime.forge.TestAccounts;
import com.maxime.forge.account.Account;
import com.maxime.forge.account.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Se connecter : un identifiant et un mot de passe contre un jeton, puis le jeton contre son compte.
@IntegrationTest
@AutoConfigureMockMvc
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TestAccounts accounts;

    @Autowired
    private JdbcClient jdbcClient;

    private Account julien;

    @BeforeEach
    void cleanDatabase() {
        String database = jdbcClient.sql("SELECT current_database()").query(String.class).single();
        assertEquals("forge_test", database);

        jdbcClient.sql("TRUNCATE set_entries, workouts, exercises, accounts").update();
        julien = accounts.create("julien", Role.USER);                              // mot de passe : TestAccounts.PASSWORD
    }

    private String loginJson(String username, String password) {
        return """
                {"username": "%s", "password": "%s"}
                """.formatted(username, password);
    }

    @Test
    void loginGivesATokenThatOpensTheApi() throws Exception {
        String body = mockMvc.perform(post("/api/auth/login")                        // sans jeton : la route est ouverte
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson("julien", TestAccounts.PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isString())
                .andExpect(jsonPath("$.expiresAt").isString())
                .andReturn().getResponse().getContentAsString();
        String token = JsonPath.read(body, "$.token");

        // Le jeton reçu, renvoyé tel quel dans l'en-tête, comme le fera l'application mobile.
        mockMvc.perform(get("/api/auth/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("julien"));
    }

    @Test
    void wrongPasswordIs401() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson("julien", "pas-le-bon-mot-de-passe")))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("Identifiant ou mot de passe incorrect."));
    }

    @Test
    void unknownUserGetsExactlyTheSameAnswer() throws Exception {
        // Même statut, même message : la réponse ne dit pas quels identifiants existent.
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson("personne", "pas-le-bon-mot-de-passe")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Identifiant ou mot de passe incorrect."));
    }

    @Test
    void refusesBlankFields() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson("", "")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.username").exists())
                .andExpect(jsonPath("$.errors.password").exists());
    }

    @Test
    void meReturnsTheAccountOfTheToken() throws Exception {
        mockMvc.perform(get("/api/auth/me").with(accounts.as(julien)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(julien.getId().toString()))
                .andExpect(jsonPath("$.username").value("julien"))
                .andExpect(jsonPath("$.role").value("USER"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }
}
