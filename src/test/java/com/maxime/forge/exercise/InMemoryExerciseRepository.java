package com.maxime.forge.exercise;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public class InMemoryExerciseRepository implements ExerciseRepository {

    private final Map<UUID, Exercise> exercises = new HashMap<>();

    @Override
    public void save(Exercise exercise) {
        exercises.put(exercise.getId(), exercise);
    }

    @Override
    public Optional<Exercise> findById(UUID id) {
        return Optional.ofNullable(exercises.get(id));
    }

    @Override
    public List<Exercise> findAll() {
        return new ArrayList<>(exercises.values());
    }
}
