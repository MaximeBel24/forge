package com.maxime.forge;

import java.util.ArrayList;
import java.util.List;

public class FakeRecordNotifier implements RecordNotifier {

    final List<Double> reportedOneRepMaxes = new ArrayList<>();

    @Override
    public void notifyRecord(Exercise exercise, double estimatedOneRepMax) {
        reportedOneRepMaxes.add(estimatedOneRepMax);
    }
}
