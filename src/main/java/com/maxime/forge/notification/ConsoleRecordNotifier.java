package com.maxime.forge.notification;

import com.maxime.forge.exercise.Exercise;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

@Component
@Primary
public class ConsoleRecordNotifier implements RecordNotifier {

    @Override
    public void notifyRecord(Exercise exercise, double estimatedOneRepMax) {
        String message = "Nouveau record sur %s : 1RM estimé %.1f kg".formatted(exercise.getName(), estimatedOneRepMax);
        System.out.println(message);
    }
}
