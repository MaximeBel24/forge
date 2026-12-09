package com.maxime.forge.workout;

import com.maxime.forge.IntegrationTest;
import com.maxime.forge.TestAccounts;
import com.maxime.forge.account.Role;
import com.maxime.forge.exercise.ExerciseService;
import com.maxime.forge.exercise.MuscleGroup;
import com.maxime.forge.notification.FakeRecordNotifier;
import com.maxime.forge.notification.RecordNotifier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.bean.override.convention.TestBean;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

// La détection des records, avec la vraie base : le meilleur 1RM vient des séances déjà rangées.
@IntegrationTest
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

    @Autowired
    private TestAccounts accounts;

    private UUID julienId;
    private UUID benchPressId;
    private UUID squatId;

    @BeforeEach
    void cleanDatabase() {
        String database = jdbcClient.sql("SELECT current_database()").query(String.class).single();
        assertEquals("forge_test", database);

        jdbcClient.sql("TRUNCATE set_entries, workouts, exercises, accounts").update();
        julienId = accounts.create("julien", Role.USER).getId();
        reportedRecords().clear();

        benchPressId = exerciseService.createCatalogExercise("Développé couché", MuscleGroup.CHEST).getId();
        squatId = exerciseService.createCatalogExercise("Squat", MuscleGroup.LEGS).getId();
    }

    private FakeRecordNotifier reportedRecords() {
        return (FakeRecordNotifier) recordNotifier;
    }

    @Test
    void comparesWithPreviousWorkouts() {
        UUID monday = workoutService.startWorkout(julienId, LocalDate.of(2026, 11, 23), WorkoutType.PUSH).getId();
        workoutService.logSet(julienId, monday, benchPressId, 3, 95, 9);            // 104,5 kg : premier record
        workoutService.finishWorkout(julienId, monday);

        UUID thursday = workoutService.startWorkout(julienId, LocalDate.of(2026, 11, 26), WorkoutType.PUSH).getId();
        workoutService.logSet(julienId, thursday, benchPressId, 3, 95, 9);          // 104,5 kg : égal, pas un record
        workoutService.logSet(julienId, thursday, benchPressId, 3, 100, 9);         // 110,0 kg : record

        List<Double> records = reportedRecords().reportedOneRepMaxesCopy();
        assertEquals(2, records.size());
        assertEquals(104.5, records.get(0), 0.01);       // un calcul en double s'écarte parfois d'un cheveu : on compare à 0,01 près
        assertEquals(110.0, records.get(1), 0.01);
    }

    @Test
    void ignoresOtherExercises() {
        UUID workoutId = workoutService.startWorkout(julienId, LocalDate.of(2026, 11, 23), WorkoutType.PUSH).getId();
        workoutService.logSet(julienId, workoutId, squatId, 5, 140, 8);             // 163,3 kg au squat
        workoutService.logSet(julienId, workoutId, benchPressId, 8, 80, 7);         // 101,3 kg au développé couché : record quand même

        assertEquals(2, reportedRecords().reportedOneRepMaxesCopy().size());
    }

    @Test
    void ignoresOtherAccountsSets() {
        UUID claraId = accounts.create("clara", Role.USER).getId();
        UUID clarasWorkout = workoutService.startWorkout(claraId, LocalDate.of(2026, 11, 23), WorkoutType.PUSH).getId();
        workoutService.logSet(claraId, clarasWorkout, benchPressId, 3, 120, 9);    // 132,0 kg : le record de Clara

        UUID julienWorkout = workoutService.startWorkout(julienId, LocalDate.of(2026, 11, 23), WorkoutType.PUSH).getId();
        workoutService.logSet(julienId, julienWorkout, benchPressId, 8, 80, 7);    // 101,3 kg : le premier de Julien

        List<Double> records = reportedRecords().reportedOneRepMaxesCopy();
        assertEquals(2, records.size());                 // chacun son record, aucun ne cache l'autre
        assertEquals(101.3, records.get(1), 0.1);
    }
}
