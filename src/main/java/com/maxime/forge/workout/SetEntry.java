package com.maxime.forge.workout;

import com.maxime.forge.exercise.Exercise;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;

@Embeddable
public record SetEntry(
        @ManyToOne
        @JoinColumn(name = "exercise_id")
        Exercise exercise,
        int reps,
        @Column(columnDefinition = "numeric(6,2)")
        double weightKg,
        @Column(columnDefinition = "numeric(3,1)")
        double rpe
) {

    public SetEntry {
        if (exercise == null) {
            throw new IllegalArgumentException("l'exercice est obligatoire");
        }
        if (reps < 1) {
            throw new IllegalArgumentException("le nombre de répétitions doit être supérieur ou égal à 1 : " + reps);
        }
        if (weightKg < 0) {
            throw new IllegalArgumentException("La charge ne peut être négative : " + weightKg);
        }
        if (rpe < 1 || rpe > 10) {
            throw new IllegalArgumentException("Le rpe doit être compris entre 1 et 10 : " + rpe);
        }
    }

    public double estimatedOneRepMax() {
        return OneRepMax.estimate(weightKg, reps);
    }

}
