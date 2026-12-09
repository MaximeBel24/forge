package com.maxime.forge.stats;

import com.maxime.forge.IntegrationTest;
import com.maxime.forge.TestAccounts;
import com.maxime.forge.account.Account;
import com.maxime.forge.account.Role;
import com.maxime.forge.exercise.ExerciseService;
import com.maxime.forge.exercise.MuscleGroup;
import com.maxime.forge.workout.WorkoutService;
import com.maxime.forge.workout.WorkoutType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.UUID;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@IntegrationTest
@AutoConfigureMockMvc
class StatsControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TestAccounts accounts;

    private Account julien;

    @Autowired
    private WorkoutService workoutService;

    @Autowired
    private ExerciseService exerciseService;

    @Autowired
    private JdbcClient jdbcClient;

    private UUID benchPressId;

    @BeforeEach
    void cleanDatabase() {
        jdbcClient.sql("TRUNCATE set_entries, workouts, exercises, accounts").update();
        julien = accounts.create("julien", Role.USER);
        benchPressId = exerciseService.createCatalogExercise("Développé couché", MuscleGroup.CHEST).getId();
    }

    private void finishedWorkout(LocalDate date, int reps, double weightKg) {
        UUID workoutId = workoutService.startWorkout(julien.getId(), date, WorkoutType.PUSH).getId();
        workoutService.logSet(julien.getId(), workoutId, benchPressId, reps, weightKg, 8);
        workoutService.finishWorkout(julien.getId(), workoutId);
    }

    // ---------- GET /api/stats/weekly-volume ----------

    @Test
    void returnsWeeklyVolume() throws Exception {
        finishedWorkout(LocalDate.of(2026, 11, 3), 10, 100);
        finishedWorkout(LocalDate.of(2026, 11, 18), 10, 50);

        mockMvc.perform(get("/api/stats/weekly-volume").with(accounts.as(julien)).param("from", "2026-11-02").param("to", "2026-11-22"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.weeks", hasSize(3)))
                .andExpect(jsonPath("$.weeks[0].weekStart").value("2026-11-02"))
                .andExpect(jsonPath("$.weeks[0].workouts").value(1))
                .andExpect(jsonPath("$.weeks[0].volumeKg").value(1000.0))
                .andExpect(jsonPath("$.weeks[1].volumeKg").value(0.0))
                .andExpect(jsonPath("$.weeks[2].volumeKg").value(500.0))
                .andExpect(jsonPath("$.weeks[2].movingAverageKg").value(500.0));      // (1 000 + 0 + 500) / 3
    }

    @Test
    void refusesPeriodThatEndsBeforeItStarts() throws Exception {
        mockMvc.perform(get("/api/stats/weekly-volume").with(accounts.as(julien)).param("from", "2026-11-30").param("to", "2026-11-02"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("La date de début doit précéder la date de fin."));
    }

    @Test
    void refusesMissingDate() throws Exception {
        mockMvc.perform(get("/api/stats/weekly-volume").with(accounts.as(julien)).param("from", "2026-11-02"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void refusesDateThatDoesNotExist() throws Exception {
        mockMvc.perform(get("/api/stats/weekly-volume").with(accounts.as(julien)).param("from", "2026-11-02").param("to", "2026-11-31"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
    }

    // ---------- GET /api/stats/exercises/{exerciseId}/progression ----------

    @Test
    void returnsProgressionOfAnExercise() throws Exception {
        finishedWorkout(LocalDate.of(2026, 10, 6), 5, 80);
        finishedWorkout(LocalDate.of(2026, 10, 13), 5, 82.5);

        mockMvc.perform(get("/api/stats/exercises/{id}/progression", benchPressId).with(accounts.as(julien)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.exerciseId").value(benchPressId.toString()))
                .andExpect(jsonPath("$.exerciseName").value("Développé couché"))
                .andExpect(jsonPath("$.workouts", hasSize(2)))
                .andExpect(jsonPath("$.workouts[0].date").value("2026-10-06"))
                .andExpect(jsonPath("$.workouts[0].topWeightKg").value(80.0))
                .andExpect(jsonPath("$.workouts[0].previousTopWeightKg").value(nullValue()))
                .andExpect(jsonPath("$.workouts[1].previousTopWeightKg").value(80.0))
                .andExpect(jsonPath("$.workouts[1].bestSoFarKg").value(82.5))
                .andExpect(jsonPath("$.workouts[1].personalRecord").value(true));
    }

    @Test
    void returns404ForUnknownExercise() throws Exception {
        mockMvc.perform(get("/api/stats/exercises/{id}/progression", UUID.randomUUID()).with(accounts.as(julien)))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail", startsWith("Exercice introuvable")));
    }

    @Test
    void returns404ForAnotherAccountsPersonalExercise() throws Exception {
        Account clara = accounts.create("clara", Role.USER);
        UUID facePullId = exerciseService.createPersonalExercise(clara.getId(), "Face pull", MuscleGroup.SHOULDERS).getId();

        mockMvc.perform(get("/api/stats/exercises/{id}/progression", facePullId).with(accounts.as(julien)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Exercice introuvable : " + facePullId));
    }
}
