package com.maxime.forge.notification;

import com.maxime.forge.exercise.Exercise;

public interface RecordNotifier {
    void notifyRecord(Exercise exercise, double estimatedOneRepMax);
}
