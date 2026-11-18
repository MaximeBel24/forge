package com.maxime.forge.exercise;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

@Repository
public class JdbcExerciseRepository implements ExerciseRepository {

    private final JdbcClient jdbcClient;

    public JdbcExerciseRepository(JdbcClient jdbcClient) {
        this.jdbcClient = Objects.requireNonNull(jdbcClient, "jdbcClient est obligatoire");
    }

    @Override
    public void save(Exercise exercise) {
        Objects.requireNonNull(exercise, "exercise est obligatoire");
        jdbcClient.sql("""
                        INSERT INTO exercises (id, name, muscle_group)
                        VALUES (:id, :name, :muscle_group)
                        ON CONFLICT (id) DO UPDATE
                        SET name = EXCLUDED.name,
                            muscle_group = EXCLUDED.muscle_group
                        """)
                .param("id", exercise.getId())
                .param("name", exercise.getName())
                .param("muscle_group", exercise.getMuscleGroup().name())
                .update();
    }

    @Override
    public Optional<Exercise> findById(UUID exerciseId) {
        return jdbcClient.sql("""
                        SELECT id, name, muscle_group
                        FROM exercises
                        WHERE id = :id
                        """)
                .param("id", exerciseId)
                .query(this::toExercise)
                .optional();
    }

    @Override
    public List<Exercise> findAll() {
        return jdbcClient.sql("""
                        SELECT id, name, muscle_group
                        FROM exercises
                        ORDER BY name
                        """)
                .query(this::toExercise)
                .list();

    }

    private Exercise toExercise(ResultSet rows, int rowNumber) throws SQLException {
        UUID id = rows.getObject("id", UUID.class);
        String name = rows.getString("name");
        MuscleGroup muscleGroup = MuscleGroup.valueOf(rows.getString("muscle_group"));
        return new Exercise(id, name, muscleGroup);
    }
}
