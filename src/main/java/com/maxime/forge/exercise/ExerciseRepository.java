package com.maxime.forge.exercise;

import org.springframework.data.repository.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ExerciseRepository extends Repository<Exercise, UUID> {

    Exercise save(Exercise exercise);

    Optional<Exercise> findById(UUID exerciseId);

    Optional<Exercise> findByName(String name);

    List<Exercise> findAllByOrderByNameAsc();

    List<Exercise> findByNameContainingIgnoreCaseOrderByNameAsc(String text);


}
