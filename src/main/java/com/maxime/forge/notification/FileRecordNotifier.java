package com.maxime.forge.notification;

import com.maxime.forge.exercise.Exercise;
import lombok.RequiredArgsConstructor;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDate;
import java.util.Locale;

@RequiredArgsConstructor
public class FileRecordNotifier implements RecordNotifier {

    private final Path file;

    @Override
    public void notifyRecord(Exercise exercise, double estimatedOneRepMax) {

        String line = LocalDate.now() + " ; " + exercise.getName() + " ; " + String.format(Locale.ROOT, "%.1f", estimatedOneRepMax) + System.lineSeparator();
        try {
            Files.writeString(file, line, StandardOpenOption.CREATE, StandardOpenOption.APPEND);

        } catch (IOException e) {
            throw new UncheckedIOException("Écriture impossible dans " + file, e);
        }
    }
}
