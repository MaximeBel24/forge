package com.maxime.forge.workout;

import com.maxime.forge.exercise.Exercise;
import com.maxime.forge.exercise.MuscleGroup;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertEquals;

public class SetEntryTest {

    private final Exercise bench = Exercise.inCatalog("Développé couché", MuscleGroup.CHEST);

    @Test
    void refusesZeroReps() {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> new SetEntry(bench, 0, 80, 8));
        assertTrue(exception.getMessage().contains("répétitions"));
    }

    @Test
    void refusesRpeAboveTen() {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> new SetEntry(bench, 10, 80, 10.5));
        assertTrue(exception.getMessage().contains("rpe"));
    }

    @Test
    void acceptsRpeOfTen() {
        SetEntry set = assertDoesNotThrow(() -> new SetEntry(bench, 10, 80, 10));
        assertEquals(10, set.rpe(), 0.001);
    }

    @Test
    void computesEstimatedOneRepMax() {
        SetEntry set = new SetEntry(bench, 8, 80, 10);

        double result = set.estimatedOneRepMax();

        assertEquals(101.33, result, 0.01);
    }

}
