package com.maxime.forge.workout;

import com.maxime.forge.security.CurrentAccountId;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/api/workouts")
@RequiredArgsConstructor
public class WorkoutController {

    private final WorkoutService workoutService;

    @GetMapping("/{workoutId}")
    public WorkoutResponse getWorkout(@CurrentAccountId UUID accountId, @PathVariable UUID workoutId) {
        return WorkoutResponse.from(workoutService.getWorkout(accountId, workoutId));
    }

    @PostMapping
    public ResponseEntity<WorkoutResponse> startWorkout(@CurrentAccountId UUID accountId,
                                                        @Valid @RequestBody StartWorkoutRequest request) {
        Workout workout = workoutService.startWorkout(accountId, request.date(), request.type());
        URI location = URI.create("/api/workouts/" + workout.getId());
        return ResponseEntity.created(location)
                .body(WorkoutResponse.from(workout));
    }

    @PutMapping("/{workoutId}/sets/{setNumber}")
    public WorkoutResponse replaceSet(@CurrentAccountId UUID accountId,
                                      @PathVariable UUID workoutId,
                                      @PathVariable int setNumber,
                                      @Valid @RequestBody LogSetRequest request) {
        Workout workout = workoutService.replaceSet(
                accountId, workoutId, setNumber, request.exerciseId(), request.reps(), request.weightKg(), request.rpe()
        );
        return WorkoutResponse.from(workout);
    }

    @DeleteMapping("/{workoutId}/sets/{setNumber}")
    public WorkoutResponse removeSet(@CurrentAccountId UUID accountId,
                                     @PathVariable UUID workoutId,
                                     @PathVariable int setNumber) {
        return WorkoutResponse.from(workoutService.removeSet(accountId, workoutId, setNumber));
    }

    @PostMapping("/{workoutId}/sets")
    public WorkoutResponse logSet(@CurrentAccountId UUID accountId,
                                  @PathVariable UUID workoutId, @Valid @RequestBody LogSetRequest request) {
        Workout workout = workoutService.logSet(
                accountId, workoutId, request.exerciseId(), request.reps(), request.weightKg(), request.rpe()
        );
        return WorkoutResponse.from(workout);
    }

    @PostMapping("/{workoutId}/finish")
    public WorkoutResponse finishWorkout(@CurrentAccountId UUID accountId,
                                         @PathVariable UUID workoutId) {
        Workout workout = workoutService.finishWorkout(accountId, workoutId);
        return WorkoutResponse.from(workout);
    }

    @GetMapping
    public WorkoutListResponse listWorkouts(@CurrentAccountId UUID accountId,
                                            @RequestParam(defaultValue = "0") @Min(0) int page,
                                            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return WorkoutListResponse.from(workoutService.listWorkouts(accountId, page, size));
    }
}