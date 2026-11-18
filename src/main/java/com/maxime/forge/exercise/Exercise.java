package com.maxime.forge.exercise;

import java.util.Objects;
import java.util.UUID;

public class Exercise {
    private final UUID id;
    private final String name;
    private final MuscleGroup muscleGroup;

    public Exercise(String name, MuscleGroup muscleGroup) {
        this(UUID.randomUUID(), name, muscleGroup);
    }

    public Exercise(UUID id, String name, MuscleGroup muscleGroup) {
        this.id = Objects.requireNonNull(id, "id est obligatoire");
        this.name = Objects.requireNonNull(name, "name est obligatoire");
        this.muscleGroup = Objects.requireNonNull(muscleGroup, "muscleGroup est obligatoire");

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
