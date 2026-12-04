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

    @Override
    public boolean existsByStatus(SessionStatus status) {
        for (WorkoutSession session : sessions.values()) {
            if (session.getStatus() == status) {
                return true;
            }
        }
        return false;
    }

    // Ce que fait la requête JPQL, mais en Java, et sans découper en pages.
    @Override
    public Slice<SessionSummary> findSummaries(Pageable pageable) {
        List<SessionSummary> summaries = new ArrayList<>();
        for (WorkoutSession session : sessions.values()) {
            summaries.add(new SessionSummary(session.getId(), session.getDate(), session.getType(),
                    session.getStatus(), session.getSets().size()));
        }
        summaries.sort(Comparator.comparing(SessionSummary::date).reversed());
        return new SliceImpl<>(summaries);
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
