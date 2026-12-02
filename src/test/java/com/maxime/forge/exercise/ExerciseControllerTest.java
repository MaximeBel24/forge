package com.maxime.forge.exercise;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.startsWith;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Des requêtes HTTP simulées (MockMvc) sur l'application complète, avec la vraie base de test.
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ExerciseControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcClient jdbcClient;

    @Autowired
    private ExerciseService exerciseService;

    private UUID squatId;

    @BeforeEach
    void cleanDatabase() {
        String database = jdbcClient.sql("SELECT current_database()").query(String.class).single();
        assertEquals("forge_test", database);

        jdbcClient.sql("TRUNCATE set_entries, workout_sessions, exercises").update();

        squatId = exerciseService.createExercise("Squat", MuscleGroup.LEGS).getId();
        exerciseService.createExercise("Développé couché", MuscleGroup.CHEST);
    }

    private int exercisesInDatabase() {
        return jdbcClient.sql("SELECT count(*) FROM exercises").query(Integer.class).single();
    }

    @Test
    void listsExercisesSortedByName() throws Exception {
        mockMvc.perform(get("/api/exercises"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].name").value("Développé couché"))
                .andExpect(jsonPath("$[1].name").value("Squat"))
                .andExpect(jsonPath("$[1].muscleGroup").value("LEGS"));
    }

    @Test
    void searchesExercisesByName() throws Exception {
        mockMvc.perform(get("/api/exercises").param("search", "squ"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name").value("Squat"));
    }

    @Test
    void returnsOneExercise() throws Exception {
        mockMvc.perform(get("/api/exercises/{id}", squatId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(squatId.toString()))
                .andExpect(jsonPath("$.name").value("Squat"));
    }

    @Test
    void returns404ForUnknownExercise() throws Exception {
        mockMvc.perform(get("/api/exercises/{id}", UUID.randomUUID()))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))  // le format ProblemDetail
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.detail", startsWith("Exercice introuvable")));
    }

    @Test
    void createsExercise() throws Exception {
        mockMvc.perform(post("/api/exercises")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Traction", "muscleGroup": "BACK"}
                                """))
                .andExpect(status().isCreated())                                    // 201
                .andExpect(header().string("Location", startsWith("/api/exercises/")))
                .andExpect(jsonPath("$.name").value("Traction"))
                .andExpect(jsonPath("$.muscleGroup").value("BACK"));

        assertEquals(3, exercisesInDatabase());
    }

    @Test
    void refusesBlankName() throws Exception {
        mockMvc.perform(post("/api/exercises")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "   ", "muscleGroup": "BACK"}
                                """))
                .andExpect(status().isBadRequest())                                 // 400, avant même le service
                .andExpect(jsonPath("$.errors.name").exists());                     // le champ fautif est désigné

        assertEquals(2, exercisesInDatabase());
    }

    @Test
    void refusesMissingMuscleGroup() throws Exception {
        mockMvc.perform(post("/api/exercises")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Traction"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.muscleGroup").exists());

        assertEquals(2, exercisesInDatabase());
    }

    @Test
    void refusesDuplicateName() throws Exception {
        mockMvc.perform(post("/api/exercises")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Squat", "muscleGroup": "LEGS"}
                                """))
                .andExpect(status().isConflict())                                   // 409
                .andExpect(jsonPath("$.detail").value("Un exercice nommé « Squat » existe déjà"));

        assertEquals(2, exercisesInDatabase());
    }

    @Test
    void rejectsMalformedJson() throws Exception {
        mockMvc.perform(post("/api/exercises")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"Gainage\", "))                       // un JSON coupé
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
    }
}
