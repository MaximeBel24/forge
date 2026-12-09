package com.maxime.forge.exercise;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ExerciseRepository extends Repository<Exercise, UUID> {

    Exercise save(Exercise exercise);

    @Query("SELECT e FROM Exercise e WHERE e.id = :exerciseId AND (e.ownerId IS NULL OR e.ownerId = :accountId)")
    Optional<Exercise> findVisibleById(UUID exerciseId, UUID accountId);

    @Query("SELECT e FROM Exercise e WHERE e.ownerId IS NULL OR e.ownerId = :accountId ORDER BY e.name")
    List<Exercise> findAllVisible(UUID accountId);

    // LOCATE cherche du texte brut : contrairement à LIKE, il ne connaît pas les jokers % et _.
    @Query("""
            SELECT e FROM Exercise e
            WHERE (e.ownerId IS NULL OR e.ownerId = :accountId)
              AND LOCATE(LOWER(:text), LOWER(e.name)) > 0
            ORDER BY e.name
            """)
    List<Exercise> searchVisible(UUID accountId, String text);

    boolean existsByOwnerIdIsNullAndName(String name);

    boolean existsByOwnerIdAndName(UUID ownerId, String name);
}
