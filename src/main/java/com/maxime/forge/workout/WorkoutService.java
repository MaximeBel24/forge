package com.maxime.forge.workout;

import com.maxime.forge.common.NotFoundException;
import com.maxime.forge.exercise.Exercise;
import com.maxime.forge.exercise.ExerciseRepository;
import com.maxime.forge.notification.RecordNotifier;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Objects;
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
        if (sessionRepository.existsByStatus(SessionStatus.IN_PROGRESS)) {
            throw new IllegalStateException("Une séance est déjà en cours : termine-la avant d'en démarrer une autre.");
        }
        WorkoutSession session = new WorkoutSession(date, type);
        return sessionRepository.save(session);
    }

    public WorkoutSession logSet(UUID sessionId, UUID exerciseId, int reps, double weightKg, double rpe) {

        WorkoutSession session = getSession(sessionId);

        Exercise exercise = getExercise(exerciseId);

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

        WorkoutSession session = getSession(sessionId);

        session.finish();

        return sessionRepository.save(session);
    }

    @Transactional(readOnly = true)
    public WorkoutSession getSession(UUID sessionId) {
        return sessionRepository.findWithSetsById(sessionId)
                .orElseThrow(() -> new NotFoundException("Séance introuvable : " + sessionId));
    }

    public WorkoutSession replaceSet(UUID sessionId, int setNumber, UUID exerciseId, int reps, double weightKg, double rpe) {
        WorkoutSession session = getSession(sessionId);
        SetEntry set = new SetEntry(getExercise(exerciseId), reps, weightKg, rpe);
        session.replaceSet(setNumber, set);
        return sessionRepository.save(session);
    }

    public WorkoutSession removeSet(UUID sessionId, int setNumber) {
        WorkoutSession session = getSession(sessionId);
        session.removeSet(setNumber);
        return sessionRepository.save(session);
    }

    @Transactional(readOnly = true)
    public Slice<SessionSummary> listSessions(int page, int size) {
        return sessionRepository.findSummaries(PageRequest.of(page, size));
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

    private Exercise getExercise(UUID exerciseId) {
        return exerciseRepository.findById(exerciseId)
                .orElseThrow(() -> new NotFoundException("Exercice introuvable : " + exerciseId));
    }
}