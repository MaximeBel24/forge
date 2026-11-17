package com.maxime.forge;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public class WorkoutSession {

    private final UUID id;
    private final LocalDate date;
    private final SessionType type;
    private SessionStatus status;
    private final List<SetEntry> sets;

    public WorkoutSession(LocalDate date, SessionType type) {
        this(UUID.randomUUID(), date, type, SessionStatus.IN_PROGRESS, List.of());
    }

    public WorkoutSession(UUID id, LocalDate date, SessionType type, SessionStatus status, List<SetEntry> sets) {
        this.id = Objects.requireNonNull(id, "id est obligatoire");
        this.date = Objects.requireNonNull(date, "date est obligatoire");
        this.type = Objects.requireNonNull(type, "type est obligatoire");
        this.status = Objects.requireNonNull(status, "status est obligatoire");
        this.sets = new ArrayList<>(Objects.requireNonNull(sets, "sets est obligatoire"));
    }

    public void addSet(SetEntry set) {
        Objects.requireNonNull(set, "la série est obligatoire");
        if (status == SessionStatus.FINISHED) {
            throw new IllegalStateException("La séance est terminée, impossible d'ajouter une série");
        }
        sets.add(set);
    }

    public void finish() {
        if (status == SessionStatus.FINISHED) {
            throw new IllegalStateException("La séance est déjà terminée.");
        }
        status = SessionStatus.FINISHED;
    }

    public double totalVolume() {
        double sum = 0;
        for (SetEntry set : sets) {
            double setVolume = set.weightKg() * set.reps();
            sum += setVolume;
        }

        return sum;
    }

    public UUID getId() {
        return id;
    }

    public LocalDate getDate() {
        return date;
    }

    public SessionType getType() {
        return type;
    }

    public SessionStatus getStatus() {
        return status;
    }

    public List<SetEntry> getSets() {
        return List.copyOf(sets);
    }
}
