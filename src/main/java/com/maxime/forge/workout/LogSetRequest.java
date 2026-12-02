package com.maxime.forge.workout;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record LogSetRequest(
        @NotNull UUID exerciseId,
        @NotNull @Min(1) Integer reps,
        @NotNull @DecimalMin("0.0") Double weightKg,
        @NotNull @DecimalMin("1.0") @DecimalMax("10.0") Double rpe
) {
}
