package com.maxime.forge.exercise;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public class InMemoryExerciseRepository implements ExerciseRepository {

    private final Map<UUID, Exercise> exercises = new HashMap<>();

    @Override
    public Exercise save(Exercise exercise) {
        exercises.put(exercise.getId(), exercise);
        return exercise;
    }

    // Le catalogue (ownerId vide), ou un exercice de ce compte.
    private boolean isVisible(Exercise exercise, UUID accountId) {
        return exercise.getOwnerId() == null || exercise.getOwnerId().equals(accountId);
    }

    @Override
    public Optional<Exercise> findVisibleById(UUID exerciseId, UUID accountId) {
        Exercise exercise = exercises.get(exerciseId);
        if (exercise == null || !isVisible(exercise, accountId)) {
            return Optional.empty();
        }
        return Optional.of(exercise);
    }

    @Override
    public List<Exercise> findAllVisible(UUID accountId) {
        List<Exercise> visible = new ArrayList<>();
        for (Exercise exercise : exercises.values()) {
            if (isVisible(exercise, accountId)) {
                visible.add(exercise);
            }
        }
        visible.sort(Comparator.comparing(Exercise::getName));
        return visible;
    }

    @Override
    public List<Exercise> searchVisible(UUID accountId, String text) {
        String searched = text.toLowerCase(Locale.ROOT);
        List<Exercise> found = new ArrayList<>();
        for (Exercise exercise : findAllVisible(accountId)) {
            if (exercise.getName().toLowerCase(Locale.ROOT).contains(searched)) {
                found.add(exercise);
            }
        }
        return found;
    }

    @Override
    public boolean existsByOwnerIdIsNullAndName(String name) {
        return existsByOwnerIdAndName(null, name);
    }

    @Override
    public boolean existsByOwnerIdAndName(UUID ownerId, String name) {
        for (Exercise exercise : exercises.values()) {
            if (Objects.equals(exercise.getOwnerId(), ownerId) && exercise.getName().equals(name)) {
                return true;
            }
        }
        return false;
    }
}
