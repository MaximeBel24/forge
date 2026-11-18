package com.maxime.forge.exercise;

import com.maxime.forge.jdbc.ConnectionFactory;
import com.maxime.forge.jdbc.DataAccessException;
import org.springframework.stereotype.Repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

@Repository
public class JdbcExerciseRepository implements ExerciseRepository {

    private final ConnectionFactory connections;

    public JdbcExerciseRepository(ConnectionFactory connections) {
        this.connections = Objects.requireNonNull(connections, "connections est obligatoire");
    }

    @Override
    public void save(Exercise exercise) {
        Objects.requireNonNull(exercise, "exercise est obligatoire");
        String sql = """
                INSERT INTO exercises (id, name, muscle_group)
                VALUES (?, ?, ?)
                ON CONFLICT (id) DO UPDATE
                SET name = EXCLUDED.name,
                    muscle_group = EXCLUDED.muscle_group
                """;
        try (Connection connection = connections.open();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setObject(1, exercise.getId());
            statement.setString(2, exercise.getName());
            statement.setString(3, exercise.getMuscleGroup().name());

            statement.executeUpdate();

        } catch (SQLException e) {
            throw new DataAccessException("Impossible d'enregistrer l'exercice " + exercise.getId(), e);
        }
    }

    @Override
    public Optional<Exercise> findById(UUID exerciseId) {
        String sql = """
                SELECT id, name, muscle_group
                FROM exercises
                WHERE id = ?
                """;
        try (Connection connection = connections.open();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setObject(1, exerciseId);

            try (ResultSet rows = statement.executeQuery()) {
                if (rows.next()) {
                    return Optional.of(toExercise(rows));
                }
                return Optional.empty();
            }

        } catch (SQLException e) {
            throw new DataAccessException("Impossible de lire l'exercice " + exerciseId, e);
        }
    }

    @Override
    public List<Exercise> findAll() {
        String sql = """
                SELECT id, name, muscle_group
                FROM exercises
                ORDER BY name
                """;
        try (Connection connection = connections.open();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rows = statement.executeQuery()) {

            List<Exercise> exercises = new ArrayList<>();
            while (rows.next()) {
                exercises.add(toExercise(rows));
            }
            return exercises;

        } catch (SQLException e) {
            throw new DataAccessException("Impossible de lire les exercices ", e);
        }
    }

    private Exercise toExercise(ResultSet rows) throws SQLException {
        UUID id = rows.getObject("id", UUID.class);
        String name = rows.getString("name");
        String muscleGroupText = rows.getString("muscle_group");
        MuscleGroup muscleGroup = MuscleGroup.valueOf(muscleGroupText);
        return new Exercise(id, name, muscleGroup);
    }
}
