package com.maxime.forge.stats;

import java.time.LocalDate;

public record ExerciseProgress(
        LocalDate date,
        double topWeightKg,
        Double previousTopWeightKg,
        double bestSoFarKg,
        boolean personalRecord
) {
}
