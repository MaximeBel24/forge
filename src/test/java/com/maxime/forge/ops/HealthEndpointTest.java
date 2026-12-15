package com.maxime.forge.ops;

import com.maxime.forge.IntegrationTest;
import com.maxime.forge.TestAccounts;
import com.maxime.forge.account.Account;
import com.maxime.forge.account.Role;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Le point de santé : ce que Docker, Caddy ou AWS interrogent pour savoir si Forge tourne.
// Ouvert sans jeton, mais il ne dit rien d'autre que « UP » ou « DOWN ».
@IntegrationTest
@AutoConfigureMockMvc
class HealthEndpointTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TestAccounts accounts;

    @Autowired
    private JdbcClient jdbcClient;

    @Test
    void healthIsOpenWithoutToken() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.components").doesNotExist());            // aucun détail : ni la base, ni le disque
    }

    @Test
    void livenessAndReadinessAreOpen() throws Exception {
        mockMvc.perform(get("/actuator/health/liveness"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
        mockMvc.perform(get("/actuator/health/readiness"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void otherEndpointsStayClosed() throws Exception {
        mockMvc.perform(get("/actuator/env"))                                    // sans jeton : la sécurité répond avant tout
                .andExpect(status().isUnauthorized());

        String database = jdbcClient.sql("SELECT current_database()").query(String.class).single();
        assertEquals("forge_test", database);
        jdbcClient.sql("TRUNCATE set_entries, workouts, exercises, accounts").update();
        Account maxime = accounts.create("maxime", Role.ADMIN);

        mockMvc.perform(get("/actuator/env").with(accounts.as(maxime)))          // même l'admin : l'endpoint n'est pas exposé
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/actuator/beans").with(accounts.as(maxime)))
                .andExpect(status().isNotFound());
    }
}
