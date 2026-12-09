package com.maxime.forge.workout;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface WorkoutRepository extends Repository<Workout, UUID> {

    Workout save(Workout workout);

    @Query("SELECT w FROM Workout w LEFT JOIN FETCH w.sets WHERE w.id = :workoutId AND w.accountId = :accountId")
    Optional<Workout> findWithSetsByIdAndAccountId(UUID workoutId, UUID accountId);

    boolean existsByAccountIdAndStatus(UUID accountId, WorkoutStatus status);

    @Query("SELECT s FROM Workout w JOIN w.sets s WHERE s.exercise.id = :exerciseId AND w.accountId = :accountId")
    List<SetEntry> findSetsByExerciseIdAndAccountId(UUID exerciseId, UUID accountId);

    @Query("""
            SELECT new com.maxime.forge.workout.WorkoutSummary(w.id, w.date, w.type, w.status, COUNT(s.reps))
            FROM Workout w LEFT JOIN w.sets s
            WHERE w.accountId = :accountId
            GROUP BY w.id, w.date, w.type, w.status
            ORDER BY w.date DESC, w.id
            """)
    Slice<WorkoutSummary> findSummaries(UUID accountId, Pageable pageable);
}
