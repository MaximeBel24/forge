package com.maxime.forge;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.UUID;

public class Main {

    public static void main(String[] args) {

        ExerciseRepository exerciseRepository = new InMemoryExerciseRepository();
        SessionRepository sessionRepository = new InMemorySessionRepository();
        RecordNotifier recordNotifier = new FileRecordNotifier(Path.of("records.log"));

        ExerciseService exerciseService = new ExerciseService(exerciseRepository);
        Exercise benchPress = exerciseService.createExercise("Développé couché", MuscleGroup.CHEST);
        exerciseService.createExercise("Squat", MuscleGroup.LEGS);

        // Expérience 2 (module 1, étape 4) : casser le partage.
        // Un second repository donne à WorkoutService son propre classeur, vide : l'exercice rangé
        // par ExerciseService y est introuvable, et le premier logSet lève "Exercice introuvable".
        // L'injection de dépendances ne l'empêche pas : c'est au point d'assemblage (ce Main)
        // de fournir UNE SEULE instance, partagée par tous les services.
        // ExerciseRepository exerciseRepository2 = new InMemoryExerciseRepository();
        // WorkoutService workoutService = new WorkoutService(sessionRepository, exerciseRepository2, recordNotifier);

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
