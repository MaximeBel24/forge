package com.maxime.forge.workout;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.domain.SliceImpl;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

// Le faux repository des tests unitaires : une map en mémoire, sans base ni Spring.
public class InMemoryWorkoutRepository implements WorkoutRepository {

    private final Map<UUID, Workout> workouts = new HashMap<>();

    @Override
    public Workout save(Workout workout) {
        workouts.put(workout.getId(), workout);
        return workout;          // comme Spring Data : on renvoie la séance enregistrée
    }

    @Override
    public Optional<Workout> findById(UUID workoutId) {
        return Optional.ofNullable(workouts.get(workoutId));
    }

    @Override
    public Optional<Workout> findWithSetsById(UUID workoutId) {
        return findById(workoutId);      // en mémoire, les séries sont toujours là
    }

    @Override
    public boolean existsByStatus(WorkoutStatus status) {
        for (Workout workout : workouts.values()) {
            if (workout.getStatus() == status) {
                return true;
            }
        }
        return false;
    }

    // Ce que fait la requête JPQL, mais en Java, et sans découper en pages.
    @Override
    public Slice<WorkoutSummary> findSummaries(Pageable pageable) {
        List<WorkoutSummary> summaries = new ArrayList<>();
        for (Workout workout : workouts.values()) {
            summaries.add(new WorkoutSummary(workout.getId(), workout.getDate(), workout.getType(),
                    workout.getStatus(), workout.getSets().size()));
        }
        summaries.sort(Comparator.comparing(WorkoutSummary::date).reversed());
        return new SliceImpl<>(summaries);
    }

    // Ce que fait la requête JPQL, mais en Java : les séries de toutes les séances, filtrées par exercice.
    @Override
    public List<SetEntry> findSetsByExerciseId(UUID exerciseId) {
        List<SetEntry> sets = new ArrayList<>();
        for (Workout workout : workouts.values()) {
            for (SetEntry set : workout.getSets()) {
                if (set.exercise().getId().equals(exerciseId)) {
                    sets.add(set);
                }
            }
        }
        return sets;
    }
}
