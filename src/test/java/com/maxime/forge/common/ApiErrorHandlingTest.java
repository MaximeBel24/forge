package com.maxime.forge.common;

import com.maxime.forge.IntegrationTest;
import com.maxime.forge.TestAccounts;
import com.maxime.forge.account.Account;
import com.maxime.forge.account.Role;
import com.maxime.forge.exercise.ExerciseService;
import com.maxime.forge.exercise.MuscleGroup;
import com.maxime.forge.notification.RecordNotifier;
import com.maxime.forge.workout.WorkoutService;
import com.maxime.forge.workout.WorkoutType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Les erreurs qui ne viennent pas d'une règle métier : une panne inattendue, une URL ou un verbe inconnus.
@IntegrationTest
@AutoConfigureMockMvc
class ApiErrorHandlingTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TestAccounts accounts;

    private Account julien;

    @Autowired
    private JdbcClient jdbcClient;

    @Autowired
    private ExerciseService exerciseService;

    @Autowired
    private WorkoutService workoutService;

    // Un notificateur en panne, avec un message technique qui ne doit JAMAIS arriver chez le client.
    @TestBean
    private RecordNotifier recordNotifier;

    static RecordNotifier recordNotifier() {
        return (exercise, estimatedOneRepMax) -> {
            throw new RuntimeException("connexion au serveur de mails perdue");
        };
    }

    @BeforeEach
    void cleanDatabase() {
        String database = jdbcClient.sql("SELECT current_database()").query(String.class).single();
        assertEquals("forge_test", database);

        jdbcClient.sql("TRUNCATE set_entries, workouts, exercises, accounts").update();
        julien = accounts.create("julien", Role.USER);
    }

    @Test
    void hidesUnexpectedErrors() throws Exception {
        UUID benchPressId = exerciseService.createCatalogExercise("Développé couché", MuscleGroup.CHEST).getId();
        UUID workoutId = workoutService.startWorkout(julien.getId(), LocalDate.of(2026, 12, 2), WorkoutType.PUSH).getId();

        // La première série est un record : le notificateur en panne lève une RuntimeException.
        mockMvc.perform(post("/api/workouts/{id}/sets", workoutId)
                        .with(accounts.as(julien))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"exerciseId": "%s", "reps": 3, "weightKg": 95, "rpe": 9}
                                """.formatted(benchPressId)))
                .andExpect(status().isInternalServerError())                         // 500
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("Une erreur inattendue est survenue."))
                .andExpect(content().string(not(containsString("mails"))));          // aucun détail technique
    }

    @Test
    void unknownUrlIsAProblemDetail() throws Exception {
        mockMvc.perform(get("/api/exercices").with(accounts.as(julien)))                                       // une faute de frappe
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void wrongMethodIsAProblemDetail() throws Exception {
        mockMvc.perform(delete("/api/exercises").with(accounts.as(julien)))
                .andExpect(status().isMethodNotAllowed())                            // 405
                .andExpect(header().string("Allow", containsString("GET")))
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
    }
}
