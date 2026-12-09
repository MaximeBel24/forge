package com.maxime.forge.stats;

import java.util.List;
import java.util.UUID;

public record ExerciseProgression(
        UUID exerciseId,
        String exerciseName,
        List<ExerciseProgress> workouts
) {
}
