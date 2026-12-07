package com.maxime.forge.workout;

import org.springframework.data.domain.Slice;

import java.util.List;

public record WorkoutListResponse(List<WorkoutSummary> workouts, int page, boolean hasNext) {

    public static WorkoutListResponse from(Slice<WorkoutSummary> slice) {
        return new WorkoutListResponse(
                slice.getContent(),
                slice.getNumber(),
                slice.hasNext()
        );
    }
}
