package com.maxime.forge.workout;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record StartWorkoutRequest(
        @NotNull LocalDate date,
        @NotNull WorkoutType type
) {
}
