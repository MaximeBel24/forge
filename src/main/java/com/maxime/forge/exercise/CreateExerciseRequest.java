package com.maxime.forge.exercise;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateExerciseRequest(
        @NotBlank @Size(max = 100) String name,
        @NotNull MuscleGroup muscleGroup
) {
}
