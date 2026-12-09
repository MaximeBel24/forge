package com.maxime.forge.exercise;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/admin/exercises")
public class AdminExerciseController {

    private final ExerciseService exerciseService;

    @PostMapping
    public ResponseEntity<ExerciseResponse> createCatalogExercise(@Valid @RequestBody CreateExerciseRequest request) {
        Exercise exercise = exerciseService.createCatalogExercise(request.name(), request.muscleGroup());
        return ResponseEntity.created(URI.create("/api/exercises/" + exercise.getId()))
                .body(ExerciseResponse.from(exercise));
    }
}
