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
    public Optional<WorkoutSession> findWithSetsById(UUID sessionId) {
        return findById(sessionId);      // en mémoire, les séries sont toujours là
    }

    // Ce que fait la requête JPQL, mais en Java : les séries de toutes les séances, filtrées par exercice.
    @Override
    public List<SetEntry> findSetsByExerciseId(UUID exerciseId) {
        List<SetEntry> sets = new ArrayList<>();
        for (WorkoutSession session : sessions.values()) {
            for (SetEntry set : session.getSets()) {
                if (set.exercise().getId().equals(exerciseId)) {
                    sets.add(set);
                }
            }
        }
        return sets;
    }
}
