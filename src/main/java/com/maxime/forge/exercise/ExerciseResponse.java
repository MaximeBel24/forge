package com.maxime.forge.exercise;

import java.util.UUID;

public record ExerciseResponse(UUID id, String name, MuscleGroup muscleGroup, boolean personal) {

    public static ExerciseResponse from(Exercise exercise) {
        return new ExerciseResponse(
                exercise.getId(),
                exercise.getName(),
                exercise.getMuscleGroup(),
                exercise.isPersonal()
        );
    }
}
