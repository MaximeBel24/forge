package com.maxime.forge.workout;

import com.maxime.forge.exercise.Exercise;
import com.maxime.forge.exercise.ExerciseRepository;
import com.maxime.forge.notification.RecordNotifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

@Service
@Transactional
public class WorkoutService {

    private final SessionRepository sessionRepository;
    private final ExerciseRepository exerciseRepository;
    private final RecordNotifier recordNotifier;

    public WorkoutService(
            SessionRepository sessionRepository,
            ExerciseRepository exerciseRepository,
            RecordNotifier recordNotifier
    ) {

        this.sessionRepository = Objects.requireNonNull(sessionRepository, "sessionRepository est obligatoire");
        this.exerciseRepository = Objects.requireNonNull(exerciseRepository, "exerciseRepository est obligatoire");
        this.recordNotifier = Objects.requireNonNull(recordNotifier, "recordNotifier est obligatoire");

    }

    public WorkoutSession startSession(LocalDate date, SessionType type) {
        WorkoutSession session = new WorkoutSession(date, type);
        return sessionRepository.save(session);
    }

    public WorkoutSession logSet(UUID sessionId, UUID exerciseId, int reps, double weightKg, double rpe) {

        WorkoutSession session = findSessionOrThrow(sessionId);

        Exercise exercise = exerciseRepository.findById(exerciseId)
                .orElseThrow(() -> new IllegalArgumentException("Exercice introuvable : " + exerciseId));

        SetEntry set = new SetEntry(exercise, reps, weightKg, rpe);

        double bestOneRepMax = findBestOneRepMax(exerciseId);

        session.addSet(set);
        WorkoutSession savedSession = sessionRepository.save(session);

        double setOneRepMax = set.estimatedOneRepMax();

        if (setOneRepMax > bestOneRepMax) {
            recordNotifier.notifyRecord(exercise, setOneRepMax);
        }

        return savedSession;

    }

    public WorkoutSession finishSession(UUID sessionId) {

        WorkoutSession session = findSessionOrThrow(sessionId);

        session.finish();

        return sessionRepository.save(session);
    }

    @Transactional(readOnly = true)
    public Optional<WorkoutSession> findSession(UUID sessionId) {
        return sessionRepository.findWithSetsById(sessionId);
    }

    private WorkoutSession findSessionOrThrow(UUID sessionId) {
        return sessionRepository.findWithSetsById(sessionId)
                .orElseThrow(() -> new IllegalArgumentException("Séance introuvable : " + sessionId));
    }

    private double findBestOneRepMax(UUID exerciseId) {
        double bestOneRepMax = 0;

        for (SetEntry set : sessionRepository.findSetsByExerciseId(exerciseId)) {
            double setOneRepMax = set.estimatedOneRepMax();
            if (setOneRepMax > bestOneRepMax) {
                bestOneRepMax = setOneRepMax;
            }
        }

        return bestOneRepMax;
    }
}