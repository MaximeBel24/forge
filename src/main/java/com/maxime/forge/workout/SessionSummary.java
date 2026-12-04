package com.maxime.forge.workout;

import java.time.LocalDate;
import java.util.UUID;

public record SessionSummary(
        UUID id,
        LocalDate date,
        SessionType type,
        SessionStatus status,
        long setCount
) {
}
