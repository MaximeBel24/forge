package com.maxime.forge.workout;

import com.maxime.forge.common.NotFoundException;
import com.maxime.forge.exercise.Exercise;
import com.maxime.forge.exercise.ExerciseRepository;
import com.maxime.forge.exercise.ExerciseService;
import com.maxime.forge.exercise.InMemoryExerciseRepository;
import com.maxime.forge.exercise.MuscleGroup;
import com.maxime.forge.notification.FakeRecordNotifier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

public class WorkoutServiceTest {

    private final ExerciseRepository exerciseRepository = new InMemoryExerciseRepository();
    private final WorkoutRepository workoutRepository = new InMemoryWorkoutRepository();
    private final FakeRecordNotifier recordNotifier = new FakeRecordNotifier();
    private final ExerciseService exerciseService = new ExerciseService(exerciseRepository);
    private final WorkoutService workoutService = new WorkoutService(workoutRepository, exerciseRepository, recordNotifier);

    // En mémoire, pas de table accounts : deux identifiants suffisent à faire deux comptes.
    private final UUID julienId = UUID.randomUUID();
    private final UUID claraId = UUID.randomUUID();

    private UUID benchPressId;
    private UUID workoutId;

    @BeforeEach
    void setup() {
        benchPressId = exerciseService.createCatalogExercise("Développé couché", MuscleGroup.CHEST).getId();
        workoutId = workoutService.startWorkout(julienId, LocalDate.now(), WorkoutType.PUSH).getId();
    }

    @Test
    void firstSetOfAnExerciseIsARecord() {
        workoutService.logSet(julienId, workoutId, benchPressId, 10, 80, 8);

        int notificationCount = recordNotifier.reportedOneRepMaxesCopy().size();

        assertEquals(1, notificationCount);
    }

    @Test
    void worseThanRecordDoesNotTriggerNotification() {
        workoutService.logSet(julienId, workoutId, benchPressId, 6, 85, 8);
        workoutService.logSet(julienId, workoutId, benchPressId, 5, 80, 8);

        int notificationCount = recordNotifier.reportedOneRepMaxesCopy().size();

        assertEquals(1, notificationCount);
    }

    @Test
    void betterSetTriggersNewRecord() {
        workoutService.logSet(julienId, workoutId, benchPressId, 8, 80, 8);
        workoutService.logSet(julienId, workoutId, benchPressId, 6, 85, 8);

        int notificationCount = recordNotifier.reportedOneRepMaxesCopy().size();
        double secondRecord = recordNotifier.reportedOneRepMaxesCopy().get(1);

        assertEquals(2, notificationCount);
        assertEquals(102.0, secondRecord, 0.01);
    }

    @Test
    void recordsAreTrackedPerExercise() {
        workoutService.logSet(julienId, workoutId, benchPressId, 5, 100, 8);

        Exercise squat = exerciseService.createCatalogExercise("Squat", MuscleGroup.LEGS);
        workoutService.logSet(julienId, workoutId, squat.getId(), 5, 60, 8);

        int notificationCount = recordNotifier.reportedOneRepMaxesCopy().size();

        assertEquals(2, notificationCount);
    }

    @Test
    void recordsAreTrackedPerAccount() {
        UUID claraWorkoutId = workoutService.startWorkout(claraId, LocalDate.now(), WorkoutType.PUSH).getId();
        workoutService.logSet(claraId, claraWorkoutId, benchPressId, 5, 120, 9);

        // Clara pousse plus lourd, mais c'est la première série de Julien : un record pour lui.
        workoutService.logSet(julienId, workoutId, benchPressId, 8, 80, 8);

        assertEquals(2, recordNotifier.reportedOneRepMaxesCopy().size());
    }

    @Test
    void refusesUnknownExercise() {

        UUID unknowsExerciseId = UUID.randomUUID();

        NotFoundException e = assertThrows(NotFoundException.class,
                () -> workoutService.logSet(julienId, workoutId, unknowsExerciseId, 6, 60, 7));
        assertTrue(e.getMessage().contains("Exercice introuvable"));
    }

    @Test
    void refusesAnotherAccountsPersonalExercise() {
        UUID facePullId = exerciseService.createPersonalExercise(claraId, "Face pull", MuscleGroup.SHOULDERS).getId();

        NotFoundException e = assertThrows(NotFoundException.class,
                () -> workoutService.logSet(julienId, workoutId, facePullId, 12, 20, 7));
        assertEquals("Exercice introuvable : " + facePullId, e.getMessage());
    }

    @Test
    void refusesAnotherAccountsWorkout() {
        NotFoundException e = assertThrows(NotFoundException.class,
                () -> workoutService.logSet(claraId, workoutId, benchPressId, 8, 80, 8));
        assertEquals("Séance introuvable : " + workoutId, e.getMessage());
        assertTrue(workoutService.getWorkout(julienId, workoutId).getSets().isEmpty());
    }

    @Test
    void refusedSetDoesNotAnnounceRecord() {
        workoutService.logSet(julienId, workoutId, benchPressId, 8, 80, 7);       // une séance vide ne peut pas être terminée : premier record
        workoutService.finishWorkout(julienId, workoutId);
        IllegalStateException e = assertThrows(IllegalStateException.class,
                () -> workoutService.logSet(julienId, workoutId, benchPressId, 6, 100, 7));
        assertTrue(e.getMessage().contains("La séance est terminée"));

        int notificationCount = recordNotifier.reportedOneRepMaxesCopy().size();

        assertEquals(1, notificationCount);
    }

    @Test
    void refusesASecondWorkoutInProgress() {
        IllegalStateException e = assertThrows(IllegalStateException.class,
                () -> workoutService.startWorkout(julienId, LocalDate.now(), WorkoutType.LEGS));
        assertTrue(e.getMessage().contains("déjà en cours"));
    }

    @Test
    void anotherAccountStartsItsOwnWorkout() {
        // La séance en cours de Julien ne bloque pas Clara.
        assertNotNull(workoutService.startWorkout(claraId, LocalDate.now(), WorkoutType.LEGS).getId());
    }

    @Test
    void startsAnotherWorkoutOnceFinished() {
        workoutService.logSet(julienId, workoutId, benchPressId, 8, 80, 8);
        workoutService.finishWorkout(julienId, workoutId);

        assertNotNull(workoutService.startWorkout(julienId, LocalDate.now(), WorkoutType.LEGS).getId());
    }
}
