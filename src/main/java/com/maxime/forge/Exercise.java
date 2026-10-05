package com.maxime.forge;

import java.util.UUID;

public class Exercise {
    private final UUID id;
    private final String name;
    private final MuscleGroup muscleGroup;

    public Exercise(String name, MuscleGroup muscleGroup) {
        this.id = UUID.randomUUID();
        this.name = name;
        this.muscleGroup = muscleGroup;
    }

    public UUID getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public MuscleGroup getMuscleGroup() {
        return muscleGroup;
    }
}
