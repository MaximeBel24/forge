package com.maxime.forge.workout;

import com.maxime.forge.exercise.Exercise;

import java.util.UUID;

public record SetResponse(
        int setNumber,
        UUID exerciseId,
        String exerciseName,
        int reps,
        double weightKg,
        double rpe,
        double estimatedOneRepMax
) {

    public static SetResponse from(int setNumber, SetEntry set) {
        return new SetResponse(
                setNumber,
                set.exercise().getId(),
                set.exercise().getName(),
                set.reps(),
                set.weightKg(),
                set.rpe(),
                Math.round(set.estimatedOneRepMax() * 10) / 10.0
        );
    }
}
