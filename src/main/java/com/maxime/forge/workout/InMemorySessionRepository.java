package com.maxime.forge.workout;

import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Repository
public class InMemorySessionRepository implements SessionRepository {

    private final Map<UUID, WorkoutSession> sessions = new HashMap<>();

    @Override
    public void save(WorkoutSession session) {
        sessions.put(session.getId(), session);
    }

    @Override
    public Optional<WorkoutSession> findById(UUID id) {
        return Optional.ofNullable(sessions.get(id));
    }

    @Override
    public List<WorkoutSession> findAll() {
        return new ArrayList<>(sessions.values());
    }
}
