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

    private final WorkoutRepository workoutRepository;
    private final ExerciseRepository exerciseRepository;
    private final RecordNotifier recordNotifier;

    public WorkoutService(
            WorkoutRepository workoutRepository,
            ExerciseRepository exerciseRepository,
            RecordNotifier recordNotifier
    ) {

        this.workoutRepository = Objects.requireNonNull(workoutRepository, "workoutRepository est obligatoire");
        this.exerciseRepository = Objects.requireNonNull(exerciseRepository, "exerciseRepository est obligatoire");
        this.recordNotifier = Objects.requireNonNull(recordNotifier, "recordNotifier est obligatoire");

    }

    public Workout startWorkout(LocalDate date, WorkoutType type) {
        if (workoutRepository.existsByStatus(WorkoutStatus.IN_PROGRESS)) {
            throw new IllegalStateException("Une séance est déjà en cours : termine-la avant d'en démarrer une autre.");
        }
        Workout workout = new Workout(date, type);
        return workoutRepository.save(workout);
    }

    public Workout logSet(UUID workoutId, UUID exerciseId, int reps, double weightKg, double rpe) {

        Workout workout = getWorkout(workoutId);

        Exercise exercise = getExercise(exerciseId);

        SetEntry set = new SetEntry(exercise, reps, weightKg, rpe);

        double bestOneRepMax = findBestOneRepMax(exerciseId);

        workout.addSet(set);
        Workout savedWorkout = workoutRepository.save(workout);

        double setOneRepMax = set.estimatedOneRepMax();

        if (setOneRepMax > bestOneRepMax) {
            recordNotifier.notifyRecord(exercise, setOneRepMax);
        }

        return savedWorkout;
    }

    public Workout finishWorkout(UUID workoutId) {

        Workout workout = getWorkout(workoutId);

        workout.finish();

        return workoutRepository.save(workout);
    }

    @Transactional(readOnly = true)
    public Workout getWorkout(UUID workoutId) {
        return workoutRepository.findWithSetsById(workoutId)
                .orElseThrow(() -> new NotFoundException("Séance introuvable : " + workoutId));
    }

    public Workout replaceSet(UUID workoutId, int setNumber, UUID exerciseId, int reps, double weightKg, double rpe) {
        Workout workout = getWorkout(workoutId);
        SetEntry set = new SetEntry(getExercise(exerciseId), reps, weightKg, rpe);
        workout.replaceSet(setNumber, set);
        return workoutRepository.save(workout);
    }

    public Workout removeSet(UUID workoutId, int setNumber) {
        Workout workout = getWorkout(workoutId);
        workout.removeSet(setNumber);
        return workoutRepository.save(workout);
    }

    @Transactional(readOnly = true)
    public Slice<WorkoutSummary> listWorkouts(int page, int size) {
        return workoutRepository.findSummaries(PageRequest.of(page, size));
    }

    private double findBestOneRepMax(UUID exerciseId) {
        double bestOneRepMax = 0;

        for (SetEntry set : workoutRepository.findSetsByExerciseId(exerciseId)) {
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