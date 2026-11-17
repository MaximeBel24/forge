package com.maxime.forge.workout;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SessionRepository {

    void save(WorkoutSession session);

    Optional<WorkoutSession> findById(UUID sessionId);

    List<WorkoutSession> findAll();
}
