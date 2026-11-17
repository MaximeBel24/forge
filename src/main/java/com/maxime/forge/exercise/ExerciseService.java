package com.maxime.forge.exercise;

import java.util.Objects;

public class ExerciseService {

    private final ExerciseRepository exerciseRepository;

    public ExerciseService(ExerciseRepository exerciseRepository) {
        this.exerciseRepository = Objects.requireNonNull(exerciseRepository, "exerciseRepository est obligatoire");

    }

    public Exercise createExercise(String name, MuscleGroup muscleGroup) {
        Exercise exercise = new Exercise(name, muscleGroup);
        exerciseRepository.save(exercise);
        return exercise;
    }
}
