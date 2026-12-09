package com.maxime.forge.workout;

import java.time.LocalDate;
import java.util.UUID;

public record WorkoutSummary(
        UUID id,
        LocalDate date,
        WorkoutType type,
        WorkoutStatus status,
        long setCount
) {
}
