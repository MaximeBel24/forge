package com.maxime.forge.exercise;

import com.maxime.forge.jdbc.ConnectionFactory;
import com.maxime.forge.jdbc.DataAccessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
public class JdbcExerciseRepositoryTest {

    @Value("${POSTGRES_USER}")
    private String user;

    @Value("${POSTGRES_PASSWORD}")
    private String password;

    private ConnectionFactory connections;
    private JdbcExerciseRepository repository;

    @BeforeEach
    void setUp() throws SQLException {
        connections = new ConnectionFactory("jdbc:postgresql://localhost:5432/forge_test", user, password);
        repository = new JdbcExerciseRepository(connections);

        try (Connection connection = connections.open();
             PreparedStatement statement = connection.prepareStatement("TRUNCATE set_entries, workout_sessions, exercises")) {
            statement.executeUpdate();
        }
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
    void findAllSortedByName() {
        repository.save(new Exercise("Squat", MuscleGroup.LEGS));
        repository.save(new Exercise("Développé couché", MuscleGroup.CHEST));

        List<Exercise> all = repository.findAll();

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
        assertEquals(1, repository.findAll().size());
    }

    @Test
    void refusesDuplicateName() {
        repository.save(new Exercise("Arm curl", MuscleGroup.ARMS));

        DataAccessException e = assertThrows(DataAccessException.class,
                () -> repository.save(new Exercise("Arm curl", MuscleGroup.ARMS)));

        SQLException cause = assertInstanceOf(SQLException.class, e.getCause());
        assertEquals("23505", cause.getSQLState());
        assertEquals(1, repository.findAll().size());
    }
}
