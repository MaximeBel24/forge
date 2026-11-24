package com.maxime.forge.workout;

import org.springframework.data.repository.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;


public interface SessionRepository extends Repository<WorkoutSession, UUID> {

    WorkoutSession save(WorkoutSession session);

    Optional<WorkoutSession> findById(UUID sessionId);

    List<WorkoutSession> findAll();
}
