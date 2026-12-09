package com.maxime.forge.workout;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

public record WorkoutResponse(
        UUID id,
        LocalDate date,
        WorkoutType type,
        WorkoutStatus status,
        double totalVolume,
        List<SetResponse> sets
) {
    public static WorkoutResponse from(Workout workout) {

        List<SetEntry> sets = workout.getSets();
        List<SetResponse> setResponses = new ArrayList<>();

        for (int i = 0; i < sets.size(); i++) {
            SetEntry set = sets.get(i);
            setResponses.add(SetResponse.from(i + 1, set));
        }

        return new WorkoutResponse(
                workout.getId(),
                workout.getDate(),
                workout.getType(),
                workout.getStatus(),
                workout.totalVolume(),
                setResponses
        );
    }
}
