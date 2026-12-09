package com.maxime.forge.stats;

import java.time.LocalDate;

public record WeeklyVolume(
        LocalDate weekStart,
        long workouts,
        double volumeKg,
        double movingAverageKg
) {
}
