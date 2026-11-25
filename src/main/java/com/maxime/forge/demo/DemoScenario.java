package com.maxime.forge.demo;

import com.maxime.forge.exercise.Exercise;
import com.maxime.forge.exercise.ExerciseService;
import com.maxime.forge.workout.SessionType;
import com.maxime.forge.workout.WorkoutService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Component
@Profile("demo")
public class DemoScenario implements CommandLineRunner {

    private final ExerciseService exerciseService;
    private final WorkoutService workoutService;

    public DemoScenario(ExerciseService exerciseService, WorkoutService workoutService) {
        this.exerciseService = Objects.requireNonNull(exerciseService, "exerciseService est obligatoire");
        this.workoutService = Objects.requireNonNull(workoutService, "workoutService est obligatoire");
    }

    @Override
    public void run(String... args) {
        List<Exercise> exercises = exerciseService.listExercises();
        System.out.println("Exercices en base : " + exercises.stream().map(Exercise::getName).toList());

        List<Exercise> exercisesToSearch = exerciseService.searchExercises("Développé");

        for (Exercise exercise : exercisesToSearch) {
            System.out.println("Recherche « développé » : [" + exercise.getName() + "]");
        }

        Exercise bench = exerciseService.findByName("Développé couché").orElseThrow(() -> new IllegalStateException("Exercice introuvable en base : Développé couché"));

        UUID benchId = bench.getId();

        UUID sessionId = workoutService.startSession(LocalDate.now(), SessionType.PUSH).getId();

        workoutService.logSet(sessionId, benchId, 8, 80, 7);
        workoutService.logSet(sessionId, benchId, 6, 85, 8);
        workoutService.logSet(sessionId, benchId, 3, 95, 9);

        workoutService.finishSession(sessionId);

        try {
            workoutService.logSet(sessionId, benchId, 3, 90, 9);
        } catch (IllegalStateException e) {
            System.out.println(e.getMessage());
        }
    }
}
