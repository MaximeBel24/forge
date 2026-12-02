package com.maxime.forge.workout;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record StartSessionRequest(
        @NotNull LocalDate date,
        @NotNull SessionType type
) {
}
