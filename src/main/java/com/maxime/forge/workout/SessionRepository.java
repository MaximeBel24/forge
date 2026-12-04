package com.maxime.forge.workout;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SessionRepository extends Repository<WorkoutSession, UUID> {

    WorkoutSession save(WorkoutSession session);

    Optional<WorkoutSession> findById(UUID sessionId);

    @Query("SELECT s FROM WorkoutSession ws JOIN ws.sets s WHERE s.exercise.id = :exerciseId")
    List<SetEntry> findSetsByExerciseId(UUID exerciseId);

    @Query("SELECT ws From WorkoutSession ws LEFT JOIN FETCH ws.sets WHERE ws.id = :sessionId")
    Optional<WorkoutSession> findWithSetsById(UUID sessionId);

    boolean existsByStatus(SessionStatus status);

    @Query("""
            SELECT new com.maxime.forge.workout.SessionSummary(ws.id, ws.date, ws.type, ws.status, COUNT(s.reps))
            FROM WorkoutSession ws LEFT JOIN ws.sets s
            GROUP BY ws.id, ws.date, ws.type, ws.status
            ORDER BY ws.date DESC, ws.id
            """)
    Slice<SessionSummary> findSummaries(Pageable pageable);
}
