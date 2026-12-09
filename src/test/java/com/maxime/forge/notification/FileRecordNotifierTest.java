package com.maxime.forge.notification;

import com.maxime.forge.exercise.Exercise;
import com.maxime.forge.exercise.MuscleGroup;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class FileRecordNotifierTest {

    @TempDir
    private Path tempDir;

    @Test
    void appendsOneLinePerRecord() throws IOException {
        Path file = tempDir.resolve("records.log");
        FileRecordNotifier notifier = new FileRecordNotifier(file);

        Exercise benchPress = Exercise.inCatalog("Développé couché", MuscleGroup.CHEST);

        notifier.notifyRecord(benchPress, 101.0);
        notifier.notifyRecord(benchPress, 104.0);

        List<String> lines = Files.readAllLines(file);
        assertEquals(2, lines.size());
        assertTrue(lines.get(1).endsWith("104.0"));
        assertTrue(lines.get(1).contains("Développé couché"));
    }
}
