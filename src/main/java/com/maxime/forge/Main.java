package com.maxime.forge;

import java.time.LocalDate;
import java.util.UUID;

public class Main {

    public static void main(String[] args) {

        ExerciseRepository exerciseRepository = new InMemoryExerciseRepository();
        SessionRepository sessionRepository = new InMemorySessionRepository();
        RecordNotifier recordNotifier = new ConsoleRecordNotifier();

        ExerciseService exerciseService = new ExerciseService(exerciseRepository);
        Exercise benchPress = exerciseService.createExercise("Développé couché", MuscleGroup.CHEST);
        exerciseService.createExercise("Squat", MuscleGroup.LEGS);

        WorkoutService workoutService = new WorkoutService(sessionRepository, exerciseRepository, recordNotifier);
        WorkoutSession session = workoutService.startSession(LocalDate.now(), SessionType.PUSH);

        UUID sessionId = session.getId();
        UUID exerciseId = benchPress.getId();

        workoutService.logSet(sessionId, exerciseId, 8, 80, 7);
        workoutService.logSet(sessionId, exerciseId, 6, 85, 8);
        workoutService.logSet(sessionId, exerciseId, 3, 90, 9);

        workoutService.finishSession(sessionId);

        try {
            workoutService.logSet(sessionId, exerciseId, 3, 90, 9);
        } catch (IllegalStateException e) {
            System.out.println(e.getMessage());
        }
    }
}
