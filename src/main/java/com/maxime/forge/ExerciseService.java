package com.maxime.forge;

public class ExerciseService {

    private final ExerciseRepository exerciseRepository = new ExerciseRepository();

    public Exercise createExercise(String name, MuscleGroup muscleGroup) {
        Exercise exercise = new Exercise(name, muscleGroup);
        exerciseRepository.save(exercise);
        return exercise;
    }
}
