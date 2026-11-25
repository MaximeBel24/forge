package com.maxime.forge.notification;

import com.maxime.forge.exercise.Exercise;

import java.util.ArrayList;
import java.util.List;

public class FakeRecordNotifier implements RecordNotifier {

    private final List<Double> reportedOneRepMaxes = new ArrayList<>();

    @Override
    public void notifyRecord(Exercise exercise, double estimatedOneRepMax) {
        reportedOneRepMaxes.add(estimatedOneRepMax);
    }

    public List<Double> reportedOneRepMaxesCopy() {
        return List.copyOf(reportedOneRepMaxes);
    }

    public void clear() {
        reportedOneRepMaxes.clear();
    }
}
