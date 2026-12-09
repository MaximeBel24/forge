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

    // Les séances de ce compte seulement : la condition que la requête JPQL met dans son WHERE.
    private List<Workout> workoutsOf(UUID accountId) {
        List<Workout> found = new ArrayList<>();
        for (Workout workout : workouts.values()) {
            if (workout.getAccountId().equals(accountId)) {
                found.add(workout);
            }
        }
        return found;
    }

    @Override
    public Optional<Workout> findWithSetsByIdAndAccountId(UUID workoutId, UUID accountId) {
        Workout workout = workouts.get(workoutId);
        if (workout == null || !workout.getAccountId().equals(accountId)) {
            return Optional.empty();
        }
        return Optional.of(workout);     // en mémoire, les séries sont toujours là
    }

    @Override
    public boolean existsByAccountIdAndStatus(UUID accountId, WorkoutStatus status) {
        for (Workout workout : workoutsOf(accountId)) {
            if (workout.getStatus() == status) {
                return true;
            }
        }
        return false;
    }

    // Ce que fait la requête JPQL, mais en Java, et sans découper en pages.
    @Override
    public Slice<WorkoutSummary> findSummaries(UUID accountId, Pageable pageable) {
        List<WorkoutSummary> summaries = new ArrayList<>();
        for (Workout workout : workoutsOf(accountId)) {
            summaries.add(new WorkoutSummary(workout.getId(), workout.getDate(), workout.getType(),
                    workout.getStatus(), workout.getSets().size()));
        }
        summaries.sort(Comparator.comparing(WorkoutSummary::date).reversed());
        return new SliceImpl<>(summaries);
    }

    // Ce que fait la requête JPQL, mais en Java : les séries des séances du compte, filtrées par exercice.
    @Override
    public List<SetEntry> findSetsByExerciseIdAndAccountId(UUID exerciseId, UUID accountId) {
        List<SetEntry> sets = new ArrayList<>();
        for (Workout workout : workoutsOf(accountId)) {
            for (SetEntry set : workout.getSets()) {
                if (set.exercise().getId().equals(exerciseId)) {
                    sets.add(set);
                }
            }
        }
        return sets;
    }
}
