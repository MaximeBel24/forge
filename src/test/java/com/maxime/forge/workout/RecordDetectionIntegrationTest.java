package com.maxime.forge.workout;

import com.maxime.forge.exercise.ExerciseService;
import com.maxime.forge.exercise.MuscleGroup;
import com.maxime.forge.notification.FakeRecordNotifier;
import com.maxime.forge.notification.RecordNotifier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.convention.TestBean;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

// La détection des records, avec la vraie base : le meilleur 1RM vient des séances déjà rangées.
@SpringBootTest
@ActiveProfiles("test")
class RecordDetectionIntegrationTest {

    @Autowired
    private JdbcClient jdbcClient;

    @Autowired
    private WorkoutService workoutService;

    @Autowired
    private ExerciseService exerciseService;

    // Remplace le notificateur de l'application par le faux des tests unitaires, qui note les records annoncés.
    @TestBean
    private RecordNotifier recordNotifier;

    static RecordNotifier recordNotifier() {
        return new FakeRecordNotifier();
    }

    private UUID benchPressId;
    private UUID squatId;

    @BeforeEach
    void cleanDatabase() {
        String database = jdbcClient.sql("SELECT current_database()").query(String.class).single();
        assertEquals("forge_test", database);

        jdbcClient.sql("TRUNCATE set_entries, workout_sessions, exercises").update();
        reportedRecords().clear();

        benchPressId = exerciseService.createExercise("Développé couché", MuscleGroup.CHEST).getId();
        squatId = exerciseService.createExercise("Squat", MuscleGroup.LEGS).getId();
    }

    private FakeRecordNotifier reportedRecords() {
        return (FakeRecordNotifier) recordNotifier;
    }

    @Test
    void comparesWithPreviousSessions() {
        UUID monday = workoutService.startSession(LocalDate.of(2026, 11, 23), SessionType.PUSH).getId();
        workoutService.logSet(monday, benchPressId, 3, 95, 9);            // 104,5 kg : premier record
        workoutService.finishSession(monday);

        UUID thursday = workoutService.startSession(LocalDate.of(2026, 11, 26), SessionType.PUSH).getId();
        workoutService.logSet(thursday, benchPressId, 3, 95, 9);          // 104,5 kg : égal, pas un record
        workoutService.logSet(thursday, benchPressId, 3, 100, 9);         // 110,0 kg : record

        List<Double> records = reportedRecords().reportedOneRepMaxesCopy();
        assertEquals(2, records.size());
        assertEquals(104.5, records.get(0), 0.01);       // un calcul en double s'écarte parfois d'un cheveu : on compare à 0,01 près
        assertEquals(110.0, records.get(1), 0.01);
    }

    @Test
    void ignoresOtherExercises() {
        UUID sessionId = workoutService.startSession(LocalDate.of(2026, 11, 23), SessionType.PUSH).getId();
        workoutService.logSet(sessionId, squatId, 5, 140, 8);             // 163,3 kg au squat
        workoutService.logSet(sessionId, benchPressId, 8, 80, 7);         // 101,3 kg au développé couché : record quand même

        assertEquals(2, reportedRecords().reportedOneRepMaxesCopy().size());
    }
}
