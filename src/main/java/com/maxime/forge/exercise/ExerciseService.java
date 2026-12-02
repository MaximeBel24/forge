package com.maxime.forge.exercise;

import com.maxime.forge.common.NotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

@Service
public class ExerciseService {

    private final ExerciseRepository exerciseRepository;

    public ExerciseService(ExerciseRepository exerciseRepository) {
        this.exerciseRepository = Objects.requireNonNull(exerciseRepository, "exerciseRepository est obligatoire");

    }

    public Exercise createExercise(String name, MuscleGroup muscleGroup) {
        Exercise exercise = new Exercise(name, muscleGroup);
        if (exerciseRepository.findByName(name).isPresent()) {
            throw new IllegalStateException("Un exercice nommé « " + name + " » existe déjà");
        }
        return exerciseRepository.save(exercise);
    }

    public List<Exercise> listExercises() {
        return exerciseRepository.findAllByOrderByNameAsc();
    }

    public Exercise getExercise(UUID exerciseId) {
        return exerciseRepository.findById(exerciseId)
                .orElseThrow(() -> new NotFoundException("Exercice introuvable : " + exerciseId));
    }

    public Optional<Exercise> findByName(String name) {
        return exerciseRepository.findByName(name);
    }

    public List<Exercise> searchExercises(String text) {
        return exerciseRepository.findByNameContainingIgnoreCaseOrderByNameAsc(text);
    }

}
