package com.maxime.forge.exercise;

import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

@Service
public class ExerciseService {

    private final ExerciseRepository exerciseRepository;

    public ExerciseService(ExerciseRepository exerciseRepository) {
        this.exerciseRepository = Objects.requireNonNull(exerciseRepository, "exerciseRepository est obligatoire");

    }

    public Exercise createExercise(String name, MuscleGroup muscleGroup) {
        Exercise exercise = new Exercise(name, muscleGroup);
        return exerciseRepository.save(exercise);
    }

    public List<Exercise> listExercises() {
        return exerciseRepository.findAllByOrderByNameAsc();
    }

    public Optional<Exercise> findExercise(UUID exerciseId) { return exerciseRepository.findById(exerciseId); }

    public Optional<Exercise> findByName(String name) {
        return exerciseRepository.findByName(name);
    }

    public List<Exercise> searchExercises(String text) {
        return exerciseRepository.findByNameContainingIgnoreCaseOrderByNameAsc(text);
    }

}
