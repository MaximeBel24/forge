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
@IntegrationTest
@AutoConfigureMockMvc
class ExerciseControllerTest {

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

    private UUID squatId;

    @BeforeEach
    void cleanDatabase() {
        String database = jdbcClient.sql("SELECT current_database()").query(String.class).single();
        assertEquals("forge_test", database);

        jdbcClient.sql("TRUNCATE set_entries, workouts, exercises, accounts").update();
        julien = accounts.create("julien", Role.USER);
        clara = accounts.create("clara", Role.USER);

        // Le catalogue : deux exercices que tout le monde voit.
        squatId = exerciseService.createCatalogExercise("Squat", MuscleGroup.LEGS).getId();
        exerciseService.createCatalogExercise("Développé couché", MuscleGroup.CHEST);
    }

    private int exercisesInDatabase() {
        return jdbcClient.sql("SELECT count(*) FROM exercises").query(Integer.class).single();
    }

    private ResultActions createExercise(Account account, String name, String muscleGroup) throws Exception {
        return mockMvc.perform(post("/api/exercises")
                .with(accounts.as(account))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"name": "%s", "muscleGroup": "%s"}
                        """.formatted(name, muscleGroup)));
    }

    @Test
    void listsCatalogExercisesSortedByName() throws Exception {
        mockMvc.perform(get("/api/exercises").with(accounts.as(julien)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].name").value("Développé couché"))
                .andExpect(jsonPath("$[1].name").value("Squat"))
                .andExpect(jsonPath("$[1].muscleGroup").value("LEGS"))
                .andExpect(jsonPath("$[1].personal").value(false));
    }

    @Test
    void listsOwnExercisesAmongTheCatalog() throws Exception {
        exerciseService.createPersonalExercise(julien.getId(), "Hip thrust", MuscleGroup.LEGS);
        exerciseService.createPersonalExercise(clara.getId(), "Face pull", MuscleGroup.SHOULDERS);

        // Julien voit le catalogue et son exercice ; celui de Clara n'apparaît pas.
        mockMvc.perform(get("/api/exercises").with(accounts.as(julien)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[1].name").value("Hip thrust"))
                .andExpect(jsonPath("$[1].personal").value(true));
    }

    @Test
    void searchesExercisesByName() throws Exception {
        mockMvc.perform(get("/api/exercises").with(accounts.as(julien)).param("search", "squ"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name").value("Squat"));
    }

    @Test
    void searchSkipsOtherAccountsExercises() throws Exception {
        exerciseService.createPersonalExercise(clara.getId(), "Squat bulgare", MuscleGroup.LEGS);

        mockMvc.perform(get("/api/exercises").with(accounts.as(julien)).param("search", "squat"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name").value("Squat"));
    }

    @Test
    void returnsOneExercise() throws Exception {
        mockMvc.perform(get("/api/exercises/{id}", squatId).with(accounts.as(julien)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(squatId.toString()))
                .andExpect(jsonPath("$.name").value("Squat"));
    }

    @Test
    void returns404ForUnknownExercise() throws Exception {
        mockMvc.perform(get("/api/exercises/{id}", UUID.randomUUID()).with(accounts.as(julien)))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))  // le format ProblemDetail
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.detail", startsWith("Exercice introuvable")));
    }

    @Test
    void returns404ForAnotherAccountsExercise() throws Exception {
        UUID facePullId = exerciseService.createPersonalExercise(clara.getId(), "Face pull", MuscleGroup.SHOULDERS).getId();

        // Même réponse qu'un identifiant inconnu : Julien n'apprend même pas que l'exercice existe.
        mockMvc.perform(get("/api/exercises/{id}", facePullId).with(accounts.as(julien)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Exercice introuvable : " + facePullId));
    }

    @Test
    void createsPersonalExercise() throws Exception {
        createExercise(julien, "Traction lestée", "BACK")
                .andExpect(status().isCreated())                                    // 201
                .andExpect(header().string("Location", startsWith("/api/exercises/")))
                .andExpect(jsonPath("$.name").value("Traction lestée"))
                .andExpect(jsonPath("$.muscleGroup").value("BACK"))
                .andExpect(jsonPath("$.personal").value(true));

        assertEquals(3, exercisesInDatabase());
        mockMvc.perform(get("/api/exercises").with(accounts.as(clara)))
                .andExpect(jsonPath("$", hasSize(2)));                              // Clara ne le voit pas
    }

    @Test
    void refusesBlankName() throws Exception {
        createExercise(julien, "   ", "BACK")
                .andExpect(status().isBadRequest())                                 // 400, avant même le service
                .andExpect(jsonPath("$.errors.name").exists());                     // le champ fautif est désigné

        assertEquals(2, exercisesInDatabase());
    }

    @Test
    void refusesMissingMuscleGroup() throws Exception {
        mockMvc.perform(post("/api/exercises")
                        .with(accounts.as(julien))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Traction"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.muscleGroup").exists());

        assertEquals(2, exercisesInDatabase());
    }

    @Test
    void refusesANameTakenByTheCatalog() throws Exception {
        createExercise(julien, "Squat", "LEGS")
                .andExpect(status().isConflict())                                   // 409
                .andExpect(jsonPath("$.detail").value("Un exercice nommé « Squat » existe déjà"));

        assertEquals(2, exercisesInDatabase());
    }

    @Test
    void refusesTheSameNameTwiceForOneAccount() throws Exception {
        createExercise(julien, "Hip thrust", "LEGS").andExpect(status().isCreated());

        createExercise(julien, "Hip thrust", "LEGS")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Un exercice nommé « Hip thrust » existe déjà"));

        assertEquals(3, exercisesInDatabase());
    }

    @Test
    void acceptsTheSameNameForTwoAccounts() throws Exception {
        createExercise(julien, "Hip thrust", "LEGS").andExpect(status().isCreated());
        createExercise(clara, "Hip thrust", "LEGS").andExpect(status().isCreated());

        assertEquals(4, exercisesInDatabase());
    }

    @Test
    void rejectsMalformedJson() throws Exception {
        mockMvc.perform(post("/api/exercises")
                        .with(accounts.as(julien))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"Gainage\", "))                       // un JSON coupé
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
    }
}
