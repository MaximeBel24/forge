package com.maxime.forge.workout;

import com.maxime.forge.common.NotFoundException;
import com.maxime.forge.notification.FakeRecordNotifier;
import com.maxime.forge.exercise.Exercise;
import com.maxime.forge.exercise.ExerciseRepository;
import com.maxime.forge.exercise.ExerciseService;
import com.maxime.forge.exercise.InMemoryExerciseRepository;
import com.maxime.forge.exercise.MuscleGroup;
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

    private UUID benchPressId;
    private UUID workoutId;

    @BeforeEach
    void setup() {
        benchPressId = exerciseService.createExercise("Développé couché", MuscleGroup.CHEST).getId();
        workoutId = workoutService.startWorkout(LocalDate.now(), WorkoutType.PUSH).getId();
    }

    @Test
    void firstSetOfAnExerciseIsARecord() {
        workoutService.logSet(workoutId, benchPressId, 10, 80, 8);

        int notificationCount = recordNotifier.reportedOneRepMaxesCopy().size();

        assertEquals(1, notificationCount);
    }

    @Test
    void worseThanRecordDoesNotTriggerNotification() {
        workoutService.logSet(workoutId, benchPressId, 6, 85, 8);
        workoutService.logSet(workoutId, benchPressId, 5, 80, 8);

        int notificationCount = recordNotifier.reportedOneRepMaxesCopy().size();

        assertEquals(1, notificationCount);
    }

    @Test
    void betterSetTriggersNewRecord() {
        workoutService.logSet(workoutId, benchPressId, 8, 80, 8);
        workoutService.logSet(workoutId, benchPressId, 6, 85, 8);

        int notificationCount = recordNotifier.reportedOneRepMaxesCopy().size();
        double secondRecord = recordNotifier.reportedOneRepMaxesCopy().get(1);

        assertEquals(2, notificationCount);
        assertEquals(102.0, secondRecord, 0.01);
    }

    @Test
    void recordsAreTrackedPerExercise() {
        workoutService.logSet(workoutId, benchPressId, 5, 100, 8);

        Exercise squat = exerciseService.createExercise("Squat", MuscleGroup.LEGS);
        workoutService.logSet(workoutId, squat.getId(), 5, 60, 8);

        int notificationCount = recordNotifier.reportedOneRepMaxesCopy().size();

        assertEquals(2, notificationCount);
    }

    @Test
    void refusesUnknownExercise() {

        UUID unknowsExerciseId = UUID.randomUUID();

        NotFoundException e = assertThrows(NotFoundException.class,
                () -> workoutService.logSet(workoutId, unknowsExerciseId, 6, 60, 7));
        assertTrue(e.getMessage().contains("Exercice introuvable"));
    }

    @Test
    void refusedSetDoesNotAnnounceRecord() {
        workoutService.logSet(workoutId, benchPressId, 8, 80, 7);       // une séance vide ne peut pas être terminée : premier record
        workoutService.finishWorkout(workoutId);
        IllegalStateException e = assertThrows(IllegalStateException.class,
                () -> workoutService.logSet(workoutId, benchPressId, 6, 100, 7));
        assertTrue(e.getMessage().contains("La séance est terminée"));

        int notificationCount = recordNotifier.reportedOneRepMaxesCopy().size();

        assertEquals(1, notificationCount);
    }

    @Test
    void refusesASecondWorkoutInProgress() {
        IllegalStateException e = assertThrows(IllegalStateException.class,
                () -> workoutService.startWorkout(LocalDate.now(), WorkoutType.LEGS));
        assertTrue(e.getMessage().contains("déjà en cours"));
    }

    @Test
    void startsAnotherWorkoutOnceFinished() {
        workoutService.logSet(workoutId, benchPressId, 8, 80, 8);
        workoutService.finishWorkout(workoutId);

        assertNotNull(workoutService.startWorkout(LocalDate.now(), WorkoutType.LEGS).getId());
    }
}
