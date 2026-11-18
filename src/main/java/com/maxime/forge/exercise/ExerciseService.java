package com.maxime.forge.exercise;

import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

@Service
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

    public List<Exercise> listExercises() {
        return exerciseRepository.findAll();
    }
}
