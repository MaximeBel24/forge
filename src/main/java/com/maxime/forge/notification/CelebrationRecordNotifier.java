package com.maxime.forge.notification;

import com.maxime.forge.exercise.Exercise;

public class CelebrationRecordNotifier implements RecordNotifier {
    @Override
    public void notifyRecord(Exercise exercise, double estimatedOneRepMax) {
        String message = "*** RECORD *** %s : %.1f kg".formatted(exercise.getName(), estimatedOneRepMax);
        System.out.println(message);
    }
}
