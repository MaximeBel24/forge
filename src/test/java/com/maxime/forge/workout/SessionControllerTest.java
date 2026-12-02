package com.maxime.forge.workout;

import com.maxime.forge.exercise.ExerciseService;
import com.maxime.forge.exercise.MuscleGroup;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.UUID;

import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Pas de @Transactional : comme dans l'application, le controller reçoit la séance APRÈS la fin de la transaction.
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SessionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcClient jdbcClient;

    @Autowired
    private ExerciseService exerciseService;

    @Autowired
    private WorkoutService workoutService;

    @BeforeEach
    void cleanDatabase() {
        String database = jdbcClient.sql("SELECT current_database()").query(String.class).single();
        assertEquals("forge_test", database);

        jdbcClient.sql("TRUNCATE set_entries, workout_sessions, exercises").update();
    }

    @Test
    void returnsSessionWithItsSets() throws Exception {
        UUID benchPressId = exerciseService.createExercise("Développé couché", MuscleGroup.CHEST).getId();
        UUID sessionId = workoutService.startSession(LocalDate.of(2026, 11, 26), SessionType.PUSH).getId();
        workoutService.logSet(sessionId, benchPressId, 8, 80, 7);
        workoutService.logSet(sessionId, benchPressId, 3, 95, 9);

        mockMvc.perform(get("/api/sessions/{id}", sessionId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.date").value("2026-11-26"))
                .andExpect(jsonPath("$.type").value("PUSH"))
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.totalVolume").value(925.0))                // 80 × 8 + 95 × 3
                .andExpect(jsonPath("$.sets", hasSize(2)))
                .andExpect(jsonPath("$.sets[1].setNumber").value(2))
                .andExpect(jsonPath("$.sets[1].exerciseName").value("Développé couché"))
                .andExpect(jsonPath("$.sets[1].estimatedOneRepMax").value(104.5)); // arrondi au dixième
    }

    @Test
    void returns404ForUnknownSession() throws Exception {
        mockMvc.perform(get("/api/sessions/{id}", UUID.randomUUID()))
                .andExpect(status().isNotFound());
    }
}
