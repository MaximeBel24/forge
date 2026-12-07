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

    Optional<Workout> findById(UUID workoutId);

    @Query("SELECT s FROM Workout ws JOIN ws.sets s WHERE s.exercise.id = :exerciseId")
    List<SetEntry> findSetsByExerciseId(UUID exerciseId);

    @Query("SELECT ws From Workout ws LEFT JOIN FETCH ws.sets WHERE ws.id = :workoutId")
    Optional<Workout> findWithSetsById(UUID workoutId);

    boolean existsByStatus(WorkoutStatus status);

    @Query("""
            SELECT new com.maxime.forge.workout.WorkoutSummary(ws.id, ws.date, ws.type, ws.status, COUNT(s.reps))
            FROM Workout ws LEFT JOIN ws.sets s
            GROUP BY ws.id, ws.date, ws.type, ws.status
            ORDER BY ws.date DESC, ws.id
            """)
    Slice<WorkoutSummary> findSummaries(Pageable pageable);
}
