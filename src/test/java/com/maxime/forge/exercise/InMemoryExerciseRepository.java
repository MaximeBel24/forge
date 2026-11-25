package com.maxime.forge.exercise;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public class InMemoryExerciseRepository implements ExerciseRepository {

    private final Map<UUID, Exercise> exercises = new HashMap<>();

    @Override
    public Exercise save(Exercise exercise) {
        exercises.put(exercise.getId(), exercise);
        return exercise;
    }

    @Override
    public Optional<Exercise> findById(UUID id) {
        return Optional.ofNullable(exercises.get(id));
    }

    @Override
    public Optional<Exercise> findByName(String name) {
        for (Exercise exercise : exercises.values()) {
            if (exercise.getName().equals(name)) {
                return Optional.of(exercise);
            }
        }
        return Optional.empty();
    }

    @Override
    public List<Exercise> findAllByOrderByNameAsc() {
        List<Exercise> exercisesSortedByName = new ArrayList<>(exercises.values());
        exercisesSortedByName.sort(Comparator.comparing(Exercise::getName));
        return exercisesSortedByName;
    }

    @Override
    public List<Exercise> findByNameContainingIgnoreCaseOrderByNameAsc(String text) {
        String searched = text.toLowerCase(Locale.ROOT);
        List<Exercise> found = new ArrayList<>();
        for (Exercise exercise : exercises.values()) {
            if (exercise.getName().toLowerCase(Locale.ROOT).contains(searched)) {
                found.add(exercise);
            }
        }
        found.sort(Comparator.comparing(Exercise::getName));
        return found;
    }

}
