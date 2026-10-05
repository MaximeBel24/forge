package com.maxime.forge;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public class SessionRepository {

    private final Map<UUID, WorkoutSession> sessions = new HashMap<>();

    public void save(WorkoutSession session) {
        sessions.put(session.getId(), session);
    }

    public Optional<WorkoutSession> findById(UUID id) {
        return Optional.ofNullable(sessions.get(id));
    }

    public List<WorkoutSession> findAll() {
        return new ArrayList<>(sessions.values());
    }
}
