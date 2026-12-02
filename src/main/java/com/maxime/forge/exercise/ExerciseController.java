package com.maxime.forge.exercise;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@RestController
@RequestMapping("/api/exercises")
public class ExerciseController {

    private final ExerciseService exerciseService;

    public ExerciseController(ExerciseService exerciseService) {
        this.exerciseService = Objects.requireNonNull(exerciseService, "exerciseService est obligatoire");
    }

    @GetMapping
    public List<ExerciseResponse> listExercises(@RequestParam(required = false) String search) {
        List<Exercise> exercises = (search == null)
                ? exerciseService.listExercises()
                : exerciseService.searchExercises(search);
        return exercises.stream().map(ExerciseResponse::from).toList();
    }

    @GetMapping("/{exerciseId}")
    public ResponseEntity<ExerciseResponse> getExercise(@PathVariable UUID exerciseId) {
        return exerciseService.findExercise(exerciseId)
                .map(ExerciseResponse::from)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<ExerciseResponse> createExercise(@Valid @RequestBody CreateExerciseRequest request) {
        Exercise exercise = exerciseService.createExercise(request.name(), request.muscleGroup());
        URI location = URI.create("/api/exercises/" + exercise.getId());
        return ResponseEntity.created(location)
                .body(ExerciseResponse.from(exercise));
    }

}
