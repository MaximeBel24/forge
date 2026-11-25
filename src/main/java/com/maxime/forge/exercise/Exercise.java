package com.maxime.forge.exercise;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "exercises")
public class Exercise {

    @Id
    private UUID id;

    private String name;

    @Enumerated(EnumType.STRING)
    private MuscleGroup muscleGroup;

    protected Exercise() {

    }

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
