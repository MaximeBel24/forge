package com.maxime.forge;

public class OneRepMax {

    public static double estimate(double weightKg, int reps) {

        if (reps == 1) {
            return weightKg;
        } else {
            return weightKg * (1 + reps / 30.0);
        }

    }
}
