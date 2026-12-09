package com.maxime.forge.account;

import com.maxime.forge.IntegrationTest;
import com.maxime.forge.TestAccounts;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.startsWith;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// L'admin crée les comptes de ses amis : il n'y a pas d'inscription.
@IntegrationTest
@AutoConfigureMockMvc
class AdminAccountControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TestAccounts accounts;

    @Autowired
    private JdbcClient jdbcClient;

    private Account maxime;

    @BeforeEach
    void cleanDatabase() {
        String database = jdbcClient.sql("SELECT current_database()").query(String.class).single();
        assertEquals("forge_test", database);

        jdbcClient.sql("TRUNCATE set_entries, workouts, exercises, accounts").update();
        maxime = accounts.create("maxime", Role.ADMIN);
    }

    private int accountsInDatabase() {
        return jdbcClient.sql("SELECT count(*) FROM accounts").query(Integer.class).single();
    }

    @Test
    void adminCreatesAnAccount() throws Exception {
        mockMvc.perform(post("/api/admin/accounts").with(accounts.as(maxime))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username": "julien", "password": "mot-de-passe-de-julien", "role": "USER"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", startsWith("/api/admin/accounts/")))
                .andExpect(jsonPath("$.username").value("julien"))
                .andExpect(jsonPath("$.role").value("USER"))
                .andExpect(jsonPath("$.password").doesNotExist())                    // ni le mot de passe…
                .andExpect(jsonPath("$.passwordHash").doesNotExist());               // … ni son empreinte

        assertEquals(2, accountsInDatabase());
    }

    @Test
    void theNewAccountCanLogIn() throws Exception {
        mockMvc.perform(post("/api/admin/accounts").with(accounts.as(maxime))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username": "julien", "password": "mot-de-passe-de-julien", "role": "USER"}
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username": "julien", "password": "mot-de-passe-de-julien"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isString());
    }

    @Test
    void listsAccountsSortedByUsername() throws Exception {
        accounts.create("sarah", Role.USER);
        accounts.create("julien", Role.USER);

        mockMvc.perform(get("/api/admin/accounts").with(accounts.as(maxime)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].username").value("julien"))
                .andExpect(jsonPath("$[1].username").value("maxime"))
                .andExpect(jsonPath("$[1].role").value("ADMIN"))
                .andExpect(jsonPath("$[2].username").value("sarah"))
                .andExpect(jsonPath("$[0].passwordHash").doesNotExist());
    }

    @Test
    void returnsOneAccount() throws Exception {
        Account julien = accounts.create("julien", Role.USER);

        mockMvc.perform(get("/api/admin/accounts/{id}", julien.getId()).with(accounts.as(maxime)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(julien.getId().toString()))
                .andExpect(jsonPath("$.username").value("julien"));
    }

    @Test
    void returns404ForUnknownAccount() throws Exception {
        mockMvc.perform(get("/api/admin/accounts/{id}", UUID.randomUUID()).with(accounts.as(maxime)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail", startsWith("Compte introuvable")));
    }

    @Test
    void refusesDuplicateUsername() throws Exception {
        accounts.create("julien", Role.USER);

        mockMvc.perform(post("/api/admin/accounts").with(accounts.as(maxime))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username": "julien", "password": "un-autre-mot-de-passe", "role": "USER"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Un compte nommé « julien » existe déjà"));

        assertEquals(2, accountsInDatabase());
    }

    @Test
    void refusesShortPasswordAndMissingRole() throws Exception {
        mockMvc.perform(post("/api/admin/accounts").with(accounts.as(maxime))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username": "julien", "password": "court"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.password").exists())                   // 12 caractères minimum
                .andExpect(jsonPath("$.errors.role").exists());

        assertEquals(1, accountsInDatabase());
    }
}
