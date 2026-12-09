package com.maxime.forge.exercise;

import com.maxime.forge.security.CurrentAccountId;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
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
import java.util.UUID;

@RestController
@RequestMapping("/api/exercises")
@RequiredArgsConstructor
public class ExerciseController {

    private final ExerciseService exerciseService;

    @GetMapping
    public List<ExerciseResponse> listExercises(@CurrentAccountId UUID accountId,
                                                @RequestParam(required = false) String search) {
        List<Exercise> exercises = (search == null)
                ? exerciseService.listExercises(accountId)
                : exerciseService.searchExercises(accountId, search);
        return exercises.stream().map(ExerciseResponse::from).toList();
    }

    @GetMapping("/{exerciseId}")
    public ExerciseResponse getExercise(@CurrentAccountId UUID accountId, @PathVariable UUID exerciseId) {
        return ExerciseResponse.from(exerciseService.getExercise(accountId, exerciseId));
    }

    @PostMapping
    public ResponseEntity<ExerciseResponse> createExercise(@CurrentAccountId UUID accountId,
                                                           @Valid @RequestBody CreateExerciseRequest request) {
        Exercise exercise = exerciseService.createPersonalExercise(accountId, request.name(), request.muscleGroup());
        URI location = URI.create("/api/exercises/" + exercise.getId());
        return ResponseEntity.created(location)
                .body(ExerciseResponse.from(exercise));
    }

}
