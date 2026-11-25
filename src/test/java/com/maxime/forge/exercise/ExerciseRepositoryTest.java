package com.maxime.forge.exercise;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.ActiveProfiles;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
public class ExerciseRepositoryTest {

    @Autowired
    private JdbcClient jdbcClient;

    @Autowired
    private ExerciseRepository repository;

    @BeforeEach
    void cleanDatabase() {
        String database = jdbcClient.sql("SELECT current_database()").query(String.class).single();
        assertEquals("forge_test", database);

        jdbcClient.sql("TRUNCATE set_entries, workout_sessions, exercises").update();
    }

    @Test
    void savesAndFindsById() {
        Exercise exercise = new Exercise("Traction", MuscleGroup.BACK);
        repository.save(exercise);

        Exercise found = repository.findById(exercise.getId()).orElseThrow();

        assertEquals(exercise.getId(), found.getId());
        assertEquals("Traction", found.getName());
        assertEquals(MuscleGroup.BACK, found.getMuscleGroup());
    }

    @Test
    void returnsEmptyForUnknownId() {
        Optional<Exercise> notFound = repository.findById(UUID.randomUUID());
        assertTrue(notFound.isEmpty());
    }

    @Test
    void findsAllSortedByName() {
        repository.save(new Exercise("Squat", MuscleGroup.LEGS));
        repository.save(new Exercise("Développé couché", MuscleGroup.CHEST));

        List<Exercise> all = repository.findAllByOrderByNameAsc();

        List<String> names = all.stream().map(Exercise::getName).toList();
        assertEquals(List.of("Développé couché", "Squat"), names);
    }

    @Test
    void updatesExistingExercise() {
        Exercise original = new Exercise("Développé incliné", MuscleGroup.CHEST);
        repository.save(original);

        Exercise renamed = new Exercise(original.getId(), "Développé incliné aux haltères", MuscleGroup.CHEST);
        repository.save(renamed);

        assertEquals("Développé incliné aux haltères", repository.findById(original.getId()).orElseThrow().getName());
        assertEquals(1, repository.findAllByOrderByNameAsc().size());
    }

    @Test
    void refusesDuplicateName() {
        repository.save(new Exercise("Arm curl", MuscleGroup.ARMS));

        DataIntegrityViolationException e = assertThrows(DataIntegrityViolationException.class,
                () -> repository.save(new Exercise("Arm curl", MuscleGroup.ARMS)));

        SQLException cause = assertInstanceOf(SQLException.class, e.getMostSpecificCause());
        assertEquals("23505", cause.getSQLState());
        assertEquals(1, repository.findAllByOrderByNameAsc().size());
    }

    @Test
    void findsByName() {
        repository.save(new Exercise("Squat", MuscleGroup.LEGS));

        Exercise found = repository.findByName("Squat").orElseThrow();

        assertEquals(MuscleGroup.LEGS, found.getMuscleGroup());
        assertTrue(repository.findByName("Inconnu").isEmpty());
    }

    @Test
    void refusesBlankName() {
        DataIntegrityViolationException e = assertThrows(DataIntegrityViolationException.class,
                () -> repository.save(new Exercise("   ", MuscleGroup.ARMS)));

        SQLException cause = assertInstanceOf(SQLException.class, e.getMostSpecificCause());
        assertEquals("23514", cause.getSQLState());
    }

    @Test
    void appliesAllMigrations() {
        Integer applied = jdbcClient.sql("SELECT count(*) FROM flyway_schema_history WHERE version = '2' AND success")
                .query(Integer.class)
                .single();

        assertEquals(1, applied);
    }

    @Test
    void searchesByNameIgnoringCase() {
        repository.save(new Exercise("Développé incliné", MuscleGroup.CHEST));
        repository.save(new Exercise("Squat", MuscleGroup.LEGS));
        repository.save(new Exercise("Développé couché", MuscleGroup.CHEST));

        List<String> found = repository.findByNameContainingIgnoreCaseOrderByNameAsc("développé").stream()
                .map(Exercise::getName)
                .toList();

        assertEquals(List.of("Développé couché", "Développé incliné"), found);
        assertEquals(1, repository.findByNameContainingIgnoreCaseOrderByNameAsc("SQUAT").size());
    }

    @Test
    void searchTreatsInputAsPlainText() {
        repository.save(new Exercise("Squat", MuscleGroup.LEGS));

        // Une tentative d'injection SQL, puis le joker de LIKE : tous deux cherchés comme du simple texte.
        assertTrue(repository.findByNameContainingIgnoreCaseOrderByNameAsc("' OR '1'='1").isEmpty());
        assertTrue(repository.findByNameContainingIgnoreCaseOrderByNameAsc("%").isEmpty());
    }
}
