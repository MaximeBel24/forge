package com.maxime.forge.exercise;

import com.maxime.forge.common.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ExerciseService {

    private final ExerciseRepository exerciseRepository;

    public Exercise createCatalogExercise(String name, MuscleGroup muscleGroup) {
        if (exerciseRepository.existsByOwnerIdIsNullAndName(name)) {
            throw new IllegalStateException("Un exercice nommé « " + name + " » existe déjà");
        }
        return exerciseRepository.save(Exercise.inCatalog(name, muscleGroup));
    }

    public Exercise createPersonalExercise(UUID accountId, String name, MuscleGroup muscleGroup) {
        if (exerciseRepository.existsByOwnerIdIsNullAndName(name)
                || exerciseRepository.existsByOwnerIdAndName(accountId, name)) {
            throw new IllegalStateException("Un exercice nommé « " + name + " » existe déjà");
        }
        return exerciseRepository.save(Exercise.personal(accountId, name, muscleGroup));
    }

    public List<Exercise> listExercises(UUID accountId) {
        return exerciseRepository.findAllVisible(accountId);
    }

    public List<Exercise> searchExercises(UUID accountId, String text) {
        return exerciseRepository.searchVisible(accountId, text);
    }

    public Exercise getExercise(UUID accountId, UUID exerciseId) {
        return exerciseRepository.findVisibleById(exerciseId, accountId)
                .orElseThrow(() -> new NotFoundException("Exercice introuvable : " + exerciseId));
    }
}
