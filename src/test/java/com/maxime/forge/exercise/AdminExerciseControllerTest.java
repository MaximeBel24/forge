package com.maxime.forge.exercise;

import com.maxime.forge.IntegrationTest;
import com.maxime.forge.TestAccounts;
import com.maxime.forge.account.Account;
import com.maxime.forge.account.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.startsWith;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Le catalogue commun ne se remplit que par l'admin.
@IntegrationTest
@AutoConfigureMockMvc
class AdminExerciseControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TestAccounts accounts;

    @Autowired
    private JdbcClient jdbcClient;

    private Account admin;
    private Account julien;

    @BeforeEach
    void cleanDatabase() {
        String database = jdbcClient.sql("SELECT current_database()").query(String.class).single();
        assertEquals("forge_test", database);

        jdbcClient.sql("TRUNCATE set_entries, workouts, exercises, accounts").update();
        admin = accounts.create("admin", Role.ADMIN);
        julien = accounts.create("julien", Role.USER);
    }

    private int exercisesInDatabase() {
        return jdbcClient.sql("SELECT count(*) FROM exercises").query(Integer.class).single();
    }

    private ResultActions addToCatalog(Account account, String name) throws Exception {
        return mockMvc.perform(post("/api/admin/exercises")
                .with(accounts.as(account))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"name": "%s", "muscleGroup": "LEGS"}
                        """.formatted(name)));
    }

    @Test
    void adminAddsAnExerciseEveryoneSees() throws Exception {
        addToCatalog(admin, "Fente bulgare")
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", startsWith("/api/exercises/")))
                .andExpect(jsonPath("$.personal").value(false));

        mockMvc.perform(get("/api/exercises").with(accounts.as(julien)))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name").value("Fente bulgare"));
    }

    @Test
    void refusesAUser() throws Exception {
        addToCatalog(julien, "Fente bulgare")
                .andExpect(status().isForbidden());

        assertEquals(0, exercisesInDatabase());
    }

    @Test
    void refusesADuplicateInTheCatalog() throws Exception {
        addToCatalog(admin, "Fente bulgare").andExpect(status().isCreated());

        addToCatalog(admin, "Fente bulgare")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Un exercice nommé « Fente bulgare » existe déjà"));

        assertEquals(1, exercisesInDatabase());
    }
}
