package com.maxime.forge.workout;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

// Le faux repository des tests unitaires : une map en mémoire, sans base ni Spring.
public class InMemorySessionRepository implements SessionRepository {

    private final Map<UUID, WorkoutSession> sessions = new HashMap<>();

    @Override
    public WorkoutSession save(WorkoutSession session) {
        sessions.put(session.getId(), session);
        return session;          // comme Spring Data : on renvoie la séance enregistrée
    }

    @Override
    public Optional<WorkoutSession> findById(UUID sessionId) {
        return Optional.ofNullable(sessions.get(sessionId));
    }

    @Override
    public List<WorkoutSession> findAll() {
        return new ArrayList<>(sessions.values());
    }
}
