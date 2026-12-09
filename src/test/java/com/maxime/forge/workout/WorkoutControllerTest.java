package com.maxime.forge.workout;

import com.maxime.forge.IntegrationTest;
import com.maxime.forge.TestAccounts;
import com.maxime.forge.account.Account;
import com.maxime.forge.account.Role;
import com.maxime.forge.exercise.ExerciseService;
import com.maxime.forge.exercise.MuscleGroup;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.startsWith;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Pas de @Transactional : comme dans l'application, le controller reçoit la séance APRÈS la fin de la transaction.
@IntegrationTest
@AutoConfigureMockMvc
class WorkoutControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TestAccounts accounts;

    private Account julien;
    private Account clara;

    @Autowired
    private JdbcClient jdbcClient;

    @Autowired
    private ExerciseService exerciseService;

    @Autowired
    private WorkoutService workoutService;

    private UUID benchPressId;

    @BeforeEach
    void cleanDatabase() {
        String database = jdbcClient.sql("SELECT current_database()").query(String.class).single();
        assertEquals("forge_test", database);

        jdbcClient.sql("TRUNCATE set_entries, workouts, exercises, accounts").update();
        julien = accounts.create("julien", Role.USER);
        clara = accounts.create("clara", Role.USER);

        benchPressId = exerciseService.createCatalogExercise("Développé couché", MuscleGroup.CHEST).getId();
    }

    private UUID startPushWorkout() {
        return workoutService.startWorkout(julien.getId(), LocalDate.of(2026, 11, 26), WorkoutType.PUSH).getId();
    }

    private String setJson(String reps, String weightKg, String rpe) {
        return """
                {"exerciseId": "%s", "reps": %s, "weightKg": %s, "rpe": %s}
                """.formatted(benchPressId, reps, weightKg, rpe);
    }

    private int setsInDatabase() {
        return jdbcClient.sql("SELECT count(*) FROM set_entries").query(Integer.class).single();
    }

    @Test
    void returnsWorkoutWithItsSets() throws Exception {
        UUID workoutId = startPushWorkout();
        workoutService.logSet(julien.getId(), workoutId, benchPressId, 8, 80, 7);
        workoutService.logSet(julien.getId(), workoutId, benchPressId, 3, 95, 9);

        mockMvc.perform(get("/api/workouts/{id}", workoutId).with(accounts.as(julien)))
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
    void returns404ForUnknownWorkout() throws Exception {
        mockMvc.perform(get("/api/workouts/{id}", UUID.randomUUID()).with(accounts.as(julien)))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail", startsWith("Séance introuvable")));
    }

    @Test
    void startsWorkout() throws Exception {
        mockMvc.perform(post("/api/workouts")
                        .with(accounts.as(julien))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"date": "2026-12-02", "type": "PULL"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", startsWith("/api/workouts/")))
                .andExpect(jsonPath("$.date").value("2026-12-02"))
                .andExpect(jsonPath("$.type").value("PULL"))
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.sets", hasSize(0)));
    }

    @Test
    void refusesWorkoutWithoutType() throws Exception {
        mockMvc.perform(post("/api/workouts")
                        .with(accounts.as(julien))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"date": "2026-12-02"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.type").exists());
    }

    @Test
    void logsSet() throws Exception {
        UUID workoutId = startPushWorkout();

        mockMvc.perform(post("/api/workouts/{id}/sets", workoutId)
                        .with(accounts.as(julien))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(setJson("3", "95", "9")))
                .andExpect(status().isOk())                                          // la séance à jour
                .andExpect(jsonPath("$.sets", hasSize(1)))
                .andExpect(jsonPath("$.sets[0].setNumber").value(1))
                .andExpect(jsonPath("$.sets[0].estimatedOneRepMax").value(104.5));

        assertEquals(1, setsInDatabase());
    }

    @Test
    void refusesInvalidSets() throws Exception {
        UUID workoutId = startPushWorkout();

        // Zéro répétition, un RPE de 11, puis une charge absente : trois 400, chacun désigne son champ.
        mockMvc.perform(post("/api/workouts/{id}/sets", workoutId)
                        .with(accounts.as(julien))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(setJson("0", "95", "9")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.reps").exists());
        mockMvc.perform(post("/api/workouts/{id}/sets", workoutId)
                        .with(accounts.as(julien))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(setJson("3", "95", "11")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.rpe").exists());
        mockMvc.perform(post("/api/workouts/{id}/sets", workoutId)
                        .with(accounts.as(julien))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"exerciseId": "%s", "reps": 3, "rpe": 9}
                                """.formatted(benchPressId)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.weightKg").exists());

        assertEquals(0, setsInDatabase());
    }

    @Test
    void refusesSetForUnknownExercise() throws Exception {
        UUID workoutId = startPushWorkout();

        mockMvc.perform(post("/api/workouts/{id}/sets", workoutId)
                        .with(accounts.as(julien))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"exerciseId": "%s", "reps": 3, "weightKg": 95, "rpe": 9}
                                """.formatted(UUID.randomUUID())))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail", startsWith("Exercice introuvable")));
    }

    @Test
    void finishesWorkout() throws Exception {
        UUID workoutId = startPushWorkout();
        workoutService.logSet(julien.getId(), workoutId, benchPressId, 8, 80, 7);

        mockMvc.perform(post("/api/workouts/{id}/finish", workoutId).with(accounts.as(julien)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FINISHED"))
                .andExpect(jsonPath("$.sets", hasSize(1)));                          // les séries sont chargées
    }

    @Test
    void refusesSetOnFinishedWorkout() throws Exception {
        UUID workoutId = startPushWorkout();
        workoutService.logSet(julien.getId(), workoutId, benchPressId, 8, 80, 7);
        workoutService.finishWorkout(julien.getId(), workoutId);

        mockMvc.perform(post("/api/workouts/{id}/sets", workoutId)
                        .with(accounts.as(julien))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(setJson("3", "95", "9")))
                .andExpect(status().isConflict())                                    // 409 : une règle métier
                .andExpect(jsonPath("$.detail").value("La séance est terminée, impossible d'ajouter une série"));
    }

    @Test
    void refusesFinishingTwice() throws Exception {
        UUID workoutId = startPushWorkout();
        workoutService.logSet(julien.getId(), workoutId, benchPressId, 8, 80, 7);
        workoutService.finishWorkout(julien.getId(), workoutId);

        mockMvc.perform(post("/api/workouts/{id}/finish", workoutId).with(accounts.as(julien)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("La séance est déjà terminée."));
    }

    @Test
    void refusesASecondWorkoutInProgress() throws Exception {
        startPushWorkout();

        mockMvc.perform(post("/api/workouts")
                        .with(accounts.as(julien))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"date": "2026-12-03", "type": "PULL"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Une séance est déjà en cours : termine-la avant d'en démarrer une autre."));
    }

    @Test
    void refusesFinishingAnEmptyWorkout() throws Exception {
        UUID workoutId = startPushWorkout();

        mockMvc.perform(post("/api/workouts/{id}/finish", workoutId).with(accounts.as(julien)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Impossible de terminer une séance sans série."));
    }

    @Test
    void listsWorkouts() throws Exception {
        UUID workoutId = startPushWorkout();
        workoutService.logSet(julien.getId(), workoutId, benchPressId, 8, 80, 7);
        workoutService.logSet(julien.getId(), workoutId, benchPressId, 6, 85, 8);

        mockMvc.perform(get("/api/workouts").with(accounts.as(julien)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.workouts", hasSize(1)))
                .andExpect(jsonPath("$.workouts[0].id").value(workoutId.toString()))
                .andExpect(jsonPath("$.workouts[0].setCount").value(2))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.hasNext").value(false));
    }

    @Test
    void refusesInvalidPages() throws Exception {
        mockMvc.perform(get("/api/workouts").with(accounts.as(julien)).param("size", "500")).andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/workouts").with(accounts.as(julien)).param("size", "0")).andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/workouts").with(accounts.as(julien)).param("page", "-1")).andExpect(status().isBadRequest());
    }

    @Test
    void replacesSet() throws Exception {
        UUID workoutId = startPushWorkout();
        workoutService.logSet(julien.getId(), workoutId, benchPressId, 8, 80, 7);

        mockMvc.perform(put("/api/workouts/{id}/sets/{n}", workoutId, 1)
                        .with(accounts.as(julien))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(setJson("6", "82.5", "8")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sets", hasSize(1)))
                .andExpect(jsonPath("$.sets[0].reps").value(6))
                .andExpect(jsonPath("$.sets[0].weightKg").value(82.5));
    }

    @Test
    void refusesInvalidReplacement() throws Exception {
        UUID workoutId = startPushWorkout();
        workoutService.logSet(julien.getId(), workoutId, benchPressId, 8, 80, 7);

        mockMvc.perform(put("/api/workouts/{id}/sets/{n}", workoutId, 1)
                        .with(accounts.as(julien))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(setJson("0", "82.5", "8")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.reps").exists());
    }

    @Test
    void removesSet() throws Exception {
        UUID workoutId = startPushWorkout();
        workoutService.logSet(julien.getId(), workoutId, benchPressId, 8, 80, 7);
        workoutService.logSet(julien.getId(), workoutId, benchPressId, 6, 85, 8);

        mockMvc.perform(delete("/api/workouts/{id}/sets/{n}", workoutId, 1).with(accounts.as(julien)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sets", hasSize(1)))
                .andExpect(jsonPath("$.sets[0].setNumber").value(1))                 // renumérotée
                .andExpect(jsonPath("$.sets[0].weightKg").value(85.0));

        assertEquals(1, setsInDatabase());
    }

    @Test
    void returns404ForUnknownSet() throws Exception {
        UUID workoutId = startPushWorkout();

        mockMvc.perform(delete("/api/workouts/{id}/sets/{n}", workoutId, 7).with(accounts.as(julien)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Série introuvable : 7"));
    }

    @Test
    void refusesChangingAFinishedWorkout() throws Exception {
        UUID workoutId = startPushWorkout();
        workoutService.logSet(julien.getId(), workoutId, benchPressId, 8, 80, 7);
        workoutService.finishWorkout(julien.getId(), workoutId);

        mockMvc.perform(delete("/api/workouts/{id}/sets/{n}", workoutId, 1).with(accounts.as(julien)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("La séance est terminée, impossible de modifier une série"));
        assertEquals(1, setsInDatabase());
    }

    // ---------- Chacun ses séances ----------

    @Test
    void hidesAnotherAccountsWorkout() throws Exception {
        UUID workoutId = startPushWorkout();                                         // la séance de Julien
        workoutService.logSet(julien.getId(), workoutId, benchPressId, 8, 80, 7);

        // Clara a l'identifiant, mais pour elle la séance n'existe pas : 404, comme un identifiant inconnu.
        mockMvc.perform(get("/api/workouts/{id}", workoutId).with(accounts.as(clara)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Séance introuvable : " + workoutId));
    }

    @Test
    void refusesChangesToAnotherAccountsWorkout() throws Exception {
        UUID workoutId = startPushWorkout();
        workoutService.logSet(julien.getId(), workoutId, benchPressId, 8, 80, 7);

        mockMvc.perform(post("/api/workouts/{id}/sets", workoutId)
                        .with(accounts.as(clara))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(setJson("3", "95", "9")))
                .andExpect(status().isNotFound());
        mockMvc.perform(put("/api/workouts/{id}/sets/{n}", workoutId, 1)
                        .with(accounts.as(clara))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(setJson("6", "82.5", "8")))
                .andExpect(status().isNotFound());
        mockMvc.perform(delete("/api/workouts/{id}/sets/{n}", workoutId, 1).with(accounts.as(clara)))
                .andExpect(status().isNotFound());
        mockMvc.perform(post("/api/workouts/{id}/finish", workoutId).with(accounts.as(clara)))
                .andExpect(status().isNotFound());

        // Rien n'a bougé : une série, de 8 répétitions, dans une séance toujours en cours.
        assertEquals(List.of("8"), jdbcClient.sql("SELECT reps::text FROM set_entries").query(String.class).list());
        assertEquals("IN_PROGRESS", jdbcClient.sql("SELECT status FROM workouts").query(String.class).single());
    }

    @Test
    void listsOnlyOwnWorkouts() throws Exception {
        startPushWorkout();
        UUID clarasWorkoutId = workoutService.startWorkout(clara.getId(), LocalDate.of(2026, 11, 27), WorkoutType.LEGS).getId();

        mockMvc.perform(get("/api/workouts").with(accounts.as(clara)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.workouts", hasSize(1)))
                .andExpect(jsonPath("$.workouts[0].id").value(clarasWorkoutId.toString()));
    }

    @Test
    void startsAWorkoutWhileAnotherAccountTrains() throws Exception {
        startPushWorkout();                                                          // Julien a une séance en cours

        mockMvc.perform(post("/api/workouts")
                        .with(accounts.as(clara))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"date": "2026-11-26", "type": "LEGS"}
                                """))
                .andExpect(status().isCreated());
    }

    @Test
    void refusesAnotherAccountsPersonalExercise() throws Exception {
        UUID workoutId = startPushWorkout();
        UUID facePullId = exerciseService.createPersonalExercise(clara.getId(), "Face pull", MuscleGroup.SHOULDERS).getId();

        mockMvc.perform(post("/api/workouts/{id}/sets", workoutId)
                        .with(accounts.as(julien))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"exerciseId": "%s", "reps": 12, "weightKg": 20, "rpe": 7}
                                """.formatted(facePullId)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Exercice introuvable : " + facePullId));
    }

    @Test
    void logsASetWithOwnPersonalExercise() throws Exception {
        UUID workoutId = startPushWorkout();
        UUID hipThrustId = exerciseService.createPersonalExercise(julien.getId(), "Hip thrust", MuscleGroup.LEGS).getId();

        mockMvc.perform(post("/api/workouts/{id}/sets", workoutId)
                        .with(accounts.as(julien))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"exerciseId": "%s", "reps": 10, "weightKg": 100, "rpe": 8}
                                """.formatted(hipThrustId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sets[0].exerciseName").value("Hip thrust"));
    }
}
