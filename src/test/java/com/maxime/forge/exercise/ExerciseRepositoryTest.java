package com.maxime.forge.exercise;

import com.maxime.forge.IntegrationTest;
import com.maxime.forge.TestAccounts;
import com.maxime.forge.account.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;

import java.sql.SQLException;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@IntegrationTest
public class ExerciseRepositoryTest {

    @Autowired
    private JdbcClient jdbcClient;

    @Autowired
    private ExerciseRepository repository;

    @Autowired
    private TestAccounts accounts;

    private UUID julienId;
    private UUID claraId;

    @BeforeEach
    void cleanDatabase() {
        String database = jdbcClient.sql("SELECT current_database()").query(String.class).single();
        assertEquals("forge_test", database);

        jdbcClient.sql("TRUNCATE set_entries, workouts, exercises, accounts").update();
        julienId = accounts.create("julien", Role.USER).getId();
        claraId = accounts.create("clara", Role.USER).getId();
    }

    private List<String> names(List<Exercise> exercises) {
        return exercises.stream().map(Exercise::getName).toList();
    }

    @Test
    void savesAndFindsCatalogExercise() {
        Exercise exercise = repository.save(Exercise.inCatalog("Traction", MuscleGroup.BACK));

        Exercise found = repository.findVisibleById(exercise.getId(), julienId).orElseThrow();

        assertEquals("Traction", found.getName());
        assertEquals(MuscleGroup.BACK, found.getMuscleGroup());
        assertFalse(found.isPersonal());
    }

    @Test
    void returnsEmptyForUnknownId() {
        assertTrue(repository.findVisibleById(UUID.randomUUID(), julienId).isEmpty());
    }

    @Test
    void personalExerciseIsVisibleToItsOwnerOnly() {
        Exercise mine = repository.save(Exercise.personal(julienId, "Hip thrust", MuscleGroup.LEGS));

        assertTrue(repository.findVisibleById(mine.getId(), julienId).orElseThrow().isPersonal());
        assertTrue(repository.findVisibleById(mine.getId(), claraId).isEmpty());
    }

    @Test
    void listsCatalogAndOwnExercisesSortedByName() {
        repository.save(Exercise.inCatalog("Squat", MuscleGroup.LEGS));
        repository.save(Exercise.inCatalog("Développé couché", MuscleGroup.CHEST));
        repository.save(Exercise.personal(julienId, "Hip thrust", MuscleGroup.LEGS));
        repository.save(Exercise.personal(claraId, "Face pull", MuscleGroup.SHOULDERS));

        assertEquals(List.of("Développé couché", "Hip thrust", "Squat"), names(repository.findAllVisible(julienId)));
        assertEquals(List.of("Développé couché", "Face pull", "Squat"), names(repository.findAllVisible(claraId)));
    }

    @Test
    void refusesDuplicateNameInCatalog() {
        repository.save(Exercise.inCatalog("Arm curl", MuscleGroup.ARMS));

        // Deux owner_id vides : sans NULLS NOT DISTINCT, PostgreSQL les jugerait différents et laisserait passer.
        DataIntegrityViolationException e = assertThrows(DataIntegrityViolationException.class,
                () -> repository.save(Exercise.inCatalog("Arm curl", MuscleGroup.ARMS)));

        SQLException cause = assertInstanceOf(SQLException.class, e.getMostSpecificCause());
        assertEquals("23505", cause.getSQLState());
        assertEquals(1, repository.findAllVisible(julienId).size());
    }

    @Test
    void refusesDuplicateNameForTheSameAccount() {
        repository.save(Exercise.personal(julienId, "Hip thrust", MuscleGroup.LEGS));

        DataIntegrityViolationException e = assertThrows(DataIntegrityViolationException.class,
                () -> repository.save(Exercise.personal(julienId, "Hip thrust", MuscleGroup.LEGS)));

        SQLException cause = assertInstanceOf(SQLException.class, e.getMostSpecificCause());
        assertEquals("23505", cause.getSQLState());
    }

    @Test
    void acceptsTheSameNameForTwoAccounts() {
        repository.save(Exercise.personal(julienId, "Hip thrust", MuscleGroup.LEGS));
        repository.save(Exercise.personal(claraId, "Hip thrust", MuscleGroup.LEGS));

        assertEquals(List.of("Hip thrust"), names(repository.findAllVisible(julienId)));
        assertEquals(List.of("Hip thrust"), names(repository.findAllVisible(claraId)));
    }

    @Test
    void databaseAcceptsAPersonalExerciseNamedLikeTheCatalog() {
        repository.save(Exercise.inCatalog("Squat", MuscleGroup.LEGS));

        // (vide, Squat) et (julien, Squat) sont deux couples différents : la base laisse passer.
        // C'est ExerciseService qui refuse ce doublon, avant même d'écrire.
        repository.save(Exercise.personal(julienId, "Squat", MuscleGroup.LEGS));

        assertEquals(List.of("Squat", "Squat"), names(repository.findAllVisible(julienId)));
    }

    @Test
    void tellsWhereANameIsTaken() {
        repository.save(Exercise.inCatalog("Squat", MuscleGroup.LEGS));
        repository.save(Exercise.personal(julienId, "Hip thrust", MuscleGroup.LEGS));

        assertTrue(repository.existsByOwnerIdIsNullAndName("Squat"));
        assertFalse(repository.existsByOwnerIdIsNullAndName("Hip thrust"));
        assertTrue(repository.existsByOwnerIdAndName(julienId, "Hip thrust"));
        assertFalse(repository.existsByOwnerIdAndName(claraId, "Hip thrust"));
    }

    @Test
    void refusesBlankName() {
        DataIntegrityViolationException e = assertThrows(DataIntegrityViolationException.class,
                () -> repository.save(Exercise.inCatalog("   ", MuscleGroup.ARMS)));

        SQLException cause = assertInstanceOf(SQLException.class, e.getMostSpecificCause());
        assertEquals("23514", cause.getSQLState());
    }

    @Test
    void appliesAllMigrations() {
        Integer applied = jdbcClient.sql("SELECT count(*) FROM flyway_schema_history WHERE version = '7' AND success")
                .query(Integer.class)
                .single();

        assertEquals(1, applied);
    }

    @Test
    void searchesVisibleExercisesIgnoringCase() {
        repository.save(Exercise.inCatalog("Développé incliné", MuscleGroup.CHEST));
        repository.save(Exercise.inCatalog("Squat", MuscleGroup.LEGS));
        repository.save(Exercise.personal(julienId, "Développé couché", MuscleGroup.CHEST));
        repository.save(Exercise.personal(claraId, "Développé militaire", MuscleGroup.SHOULDERS));

        assertEquals(List.of("Développé couché", "Développé incliné"),
                names(repository.searchVisible(julienId, "développé")));
        assertEquals(List.of("Squat"), names(repository.searchVisible(julienId, "SQUAT")));
    }

    @Test
    void searchTreatsInputAsPlainText() {
        repository.save(Exercise.inCatalog("Squat", MuscleGroup.LEGS));

        // Une tentative d'injection SQL, puis les deux jokers de LIKE : tous cherchés comme du simple texte.
        assertTrue(repository.searchVisible(julienId, "' OR '1'='1").isEmpty());
        assertTrue(repository.searchVisible(julienId, "%").isEmpty());
        assertTrue(repository.searchVisible(julienId, "_").isEmpty());
    }
}
