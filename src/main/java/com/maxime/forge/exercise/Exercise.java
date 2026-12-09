package com.maxime.forge.exercise;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.Objects;
import java.util.UUID;

@Entity
@Getter
@Table(name = "exercises")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Exercise {

    @Id
    private UUID id;

    private UUID ownerId;

    private String name;

    @Enumerated(EnumType.STRING)
    private MuscleGroup muscleGroup;

    private Exercise(UUID ownerId, String name, MuscleGroup muscleGroup) {
        this.id = UUID.randomUUID();
        this.ownerId = ownerId;
        this.name = Objects.requireNonNull(name, "name est obligatoire");
        this.muscleGroup = Objects.requireNonNull(muscleGroup, "muscleGroup est obligatoire");
    }

    public static Exercise inCatalog(String name, MuscleGroup muscleGroup) {
        return new Exercise(null, name, muscleGroup);
    }

    public static Exercise personal(UUID ownerId, String name, MuscleGroup muscleGroup) {
        return new Exercise(Objects.requireNonNull(ownerId, "ownerId est obligatoire"), name, muscleGroup);
    }

    public boolean isPersonal() {
        return ownerId != null;
    }
}
