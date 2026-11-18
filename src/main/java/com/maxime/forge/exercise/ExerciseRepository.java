package com.maxime.forge.exercise;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ExerciseRepository {

    void save(Exercise exercise);

    Optional<Exercise> findById(UUID exerciseId);

    List<Exercise> findAll();

}
