package com.maxime.forge.workout;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class OneRepMaxTest {

    @Test
    @DisplayName("1 répétition : le 1RM est la charge soulevée")
    void returnsLiftedWeightForSingleRep() {
        // Arrange
        double weightKg = 100.0;
        int reps = 1;

        // Act
        double result = OneRepMax.estimate(weightKg, reps);

        // Assert
        assertEquals(100.0, result);
    }

    @Test
    @DisplayName("8 répétitions : formule d'Epley, 80 kg → 101,3 kg")
    void appliesEpleyFormulaFor8Reps() {
        // Arrange
        double weightKg = 80.0;
        int reps = 8;

        // Act
        double result = OneRepMax.estimate(weightKg, reps);

        // Assert
        assertEquals(101.33, result, 0.01);
    }

    @Test
    @DisplayName("6 répétitions : formule d'Epley, 85 kg → 102 kg")
    void appliesEpleyFormulaFor6Reps() {
        // Arrange
        double weightKg = 85.0;
        int reps = 6;

        // Act
        double result = OneRepMax.estimate(weightKg, reps);

        // Assert
        assertEquals(102.0, result, 0.01);
    }

}
