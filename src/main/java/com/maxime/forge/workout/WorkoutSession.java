package com.maxime.forge.workout;

import com.maxime.forge.common.NotFoundException;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import org.hibernate.annotations.ListIndexBase;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "workout_sessions")
public class WorkoutSession {

    @Id
    private UUID id;

    @Column(name = "session_date")
    private LocalDate date;

    @Enumerated(EnumType.STRING)
    @Column(name = "session_type")
    private SessionType type;

    @Enumerated(EnumType.STRING)
    private SessionStatus status;

    @ElementCollection
    @CollectionTable(name = "set_entries",
            joinColumns = @JoinColumn(name = "session_id"))
    @OrderColumn(name = "set_number")
    @ListIndexBase(1)
    private List<SetEntry> sets = new ArrayList<>();

    protected WorkoutSession() {
    }

    public WorkoutSession(LocalDate date, SessionType type) {
        this.id = UUID.randomUUID();
        this.date = date;
        this.type = type;
        this.status = SessionStatus.IN_PROGRESS;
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
        if (sets.isEmpty()) {
            throw new IllegalStateException("Impossible de terminer une séance sans série.");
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

    public void replaceSet(int setNumber, SetEntry set) {
        sets.set(modifiableIndex(setNumber), set);
    }

    public void removeSet(int setNumber) {
        sets.remove(modifiableIndex(setNumber));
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

    private int modifiableIndex(int setNumber) {
        if (status == SessionStatus.FINISHED) {
            throw new IllegalStateException("La séance est terminée, impossible de modifier une série");
        }
        if (setNumber < 1 || setNumber > sets.size()) {
            throw new NotFoundException("Série introuvable : " + setNumber);
        }
        return setNumber - 1;
    }
}
