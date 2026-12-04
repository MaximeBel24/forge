package com.maxime.forge.workout;

import com.maxime.forge.IntegrationTest;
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
class SessionControllerTest {

    @Autowired
    private MockMvc mockMvc;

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

        jdbcClient.sql("TRUNCATE set_entries, workout_sessions, exercises").update();

        benchPressId = exerciseService.createExercise("Développé couché", MuscleGroup.CHEST).getId();
    }

    private UUID startPushSession() {
        return workoutService.startSession(LocalDate.of(2026, 11, 26), SessionType.PUSH).getId();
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
    void returnsSessionWithItsSets() throws Exception {
        UUID sessionId = startPushSession();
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
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail", startsWith("Séance introuvable")));
    }

    @Test
    void startsSession() throws Exception {
        mockMvc.perform(post("/api/sessions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"date": "2026-12-02", "type": "PULL"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", startsWith("/api/sessions/")))
                .andExpect(jsonPath("$.date").value("2026-12-02"))
                .andExpect(jsonPath("$.type").value("PULL"))
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.sets", hasSize(0)));
    }

    @Test
    void refusesSessionWithoutType() throws Exception {
        mockMvc.perform(post("/api/sessions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"date": "2026-12-02"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.type").exists());
    }

    @Test
    void logsSet() throws Exception {
        UUID sessionId = startPushSession();

        mockMvc.perform(post("/api/sessions/{id}/sets", sessionId)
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
        UUID sessionId = startPushSession();

        // Zéro répétition, un RPE de 11, puis une charge absente : trois 400, chacun désigne son champ.
        mockMvc.perform(post("/api/sessions/{id}/sets", sessionId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(setJson("0", "95", "9")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.reps").exists());
        mockMvc.perform(post("/api/sessions/{id}/sets", sessionId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(setJson("3", "95", "11")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.rpe").exists());
        mockMvc.perform(post("/api/sessions/{id}/sets", sessionId)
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
        UUID sessionId = startPushSession();

        mockMvc.perform(post("/api/sessions/{id}/sets", sessionId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"exerciseId": "%s", "reps": 3, "weightKg": 95, "rpe": 9}
                                """.formatted(UUID.randomUUID())))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail", startsWith("Exercice introuvable")));
    }

    @Test
    void finishesSession() throws Exception {
        UUID sessionId = startPushSession();
        workoutService.logSet(sessionId, benchPressId, 8, 80, 7);

        mockMvc.perform(post("/api/sessions/{id}/finish", sessionId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FINISHED"))
                .andExpect(jsonPath("$.sets", hasSize(1)));                          // les séries sont chargées
    }

    @Test
    void refusesSetOnFinishedSession() throws Exception {
        UUID sessionId = startPushSession();
        workoutService.logSet(sessionId, benchPressId, 8, 80, 7);
        workoutService.finishSession(sessionId);

        mockMvc.perform(post("/api/sessions/{id}/sets", sessionId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(setJson("3", "95", "9")))
                .andExpect(status().isConflict())                                    // 409 : une règle métier
                .andExpect(jsonPath("$.detail").value("La séance est terminée, impossible d'ajouter une série"));
    }

    @Test
    void refusesFinishingTwice() throws Exception {
        UUID sessionId = startPushSession();
        workoutService.logSet(sessionId, benchPressId, 8, 80, 7);
        workoutService.finishSession(sessionId);

        mockMvc.perform(post("/api/sessions/{id}/finish", sessionId))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("La séance est déjà terminée."));
    }

    @Test
    void refusesASecondSessionInProgress() throws Exception {
        startPushSession();

        mockMvc.perform(post("/api/sessions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"date": "2026-12-03", "type": "PULL"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Une séance est déjà en cours : termine-la avant d'en démarrer une autre."));
    }

    @Test
    void refusesFinishingAnEmptySession() throws Exception {
        UUID sessionId = startPushSession();

        mockMvc.perform(post("/api/sessions/{id}/finish", sessionId))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Impossible de terminer une séance sans série."));
    }

    @Test
    void listsSessions() throws Exception {
        UUID sessionId = startPushSession();
        workoutService.logSet(sessionId, benchPressId, 8, 80, 7);
        workoutService.logSet(sessionId, benchPressId, 6, 85, 8);

        mockMvc.perform(get("/api/sessions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sessions", hasSize(1)))
                .andExpect(jsonPath("$.sessions[0].id").value(sessionId.toString()))
                .andExpect(jsonPath("$.sessions[0].setCount").value(2))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.hasNext").value(false));
    }

    @Test
    void refusesInvalidPages() throws Exception {
        mockMvc.perform(get("/api/sessions").param("size", "500")).andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/sessions").param("size", "0")).andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/sessions").param("page", "-1")).andExpect(status().isBadRequest());
    }

    @Test
    void replacesSet() throws Exception {
        UUID sessionId = startPushSession();
        workoutService.logSet(sessionId, benchPressId, 8, 80, 7);

        mockMvc.perform(put("/api/sessions/{id}/sets/{n}", sessionId, 1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(setJson("6", "82.5", "8")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sets", hasSize(1)))
                .andExpect(jsonPath("$.sets[0].reps").value(6))
                .andExpect(jsonPath("$.sets[0].weightKg").value(82.5));
    }

    @Test
    void refusesInvalidReplacement() throws Exception {
        UUID sessionId = startPushSession();
        workoutService.logSet(sessionId, benchPressId, 8, 80, 7);

        mockMvc.perform(put("/api/sessions/{id}/sets/{n}", sessionId, 1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(setJson("0", "82.5", "8")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.reps").exists());
    }

    @Test
    void removesSet() throws Exception {
        UUID sessionId = startPushSession();
        workoutService.logSet(sessionId, benchPressId, 8, 80, 7);
        workoutService.logSet(sessionId, benchPressId, 6, 85, 8);

        mockMvc.perform(delete("/api/sessions/{id}/sets/{n}", sessionId, 1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sets", hasSize(1)))
                .andExpect(jsonPath("$.sets[0].setNumber").value(1))                 // renumérotée
                .andExpect(jsonPath("$.sets[0].weightKg").value(85.0));

        assertEquals(1, setsInDatabase());
    }

    @Test
    void returns404ForUnknownSet() throws Exception {
        UUID sessionId = startPushSession();

        mockMvc.perform(delete("/api/sessions/{id}/sets/{n}", sessionId, 7))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Série introuvable : 7"));
    }

    @Test
    void refusesChangingAFinishedSession() throws Exception {
        UUID sessionId = startPushSession();
        workoutService.logSet(sessionId, benchPressId, 8, 80, 7);
        workoutService.finishSession(sessionId);

        mockMvc.perform(delete("/api/sessions/{id}/sets/{n}", sessionId, 1))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("La séance est terminée, impossible de modifier une série"));
        assertEquals(1, setsInDatabase());
    }
}
