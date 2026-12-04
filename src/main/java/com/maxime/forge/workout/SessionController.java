package com.maxime.forge.workout;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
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
import java.util.Objects;
import java.util.UUID;

@RestController
@RequestMapping("/api/sessions")
public class SessionController {

    private final WorkoutService workoutService;

    public SessionController(WorkoutService workoutService) {
        this.workoutService = Objects.requireNonNull(workoutService, "workoutService est obligatoire");
    }

    @GetMapping("/{sessionId}")
    public SessionResponse getSession(@PathVariable UUID sessionId) {
        return SessionResponse.from(workoutService.getSession(sessionId));
    }

    @PostMapping
    public ResponseEntity<SessionResponse> startSession(@Valid @RequestBody StartSessionRequest request) {
        WorkoutSession session = workoutService.startSession(request.date(), request.type());
        URI location = URI.create("/api/sessions/" + session.getId());
        return ResponseEntity.created(location)
                .body(SessionResponse.from(session));
    }

    @PutMapping("/{sessionId}/sets/{setNumber}")
    public SessionResponse replaceSet(@PathVariable UUID sessionId,
                                      @PathVariable int setNumber,
                                      @Valid @RequestBody LogSetRequest request) {
        WorkoutSession session = workoutService.replaceSet(sessionId, setNumber, request.exerciseId(), request.reps(), request.weightKg(), request.rpe());
        return SessionResponse.from(session);
    }

    @DeleteMapping("/{sessionId}/sets/{setNumber}")
    public SessionResponse removeSet(@PathVariable UUID sessionId,
                                     @PathVariable int setNumber) {
        return SessionResponse.from(workoutService.removeSet(sessionId, setNumber));
    }

    @PostMapping("/{sessionId}/sets")
    public SessionResponse logSet(@PathVariable UUID sessionId, @Valid @RequestBody LogSetRequest request) {
        WorkoutSession session = workoutService.logSet(sessionId, request.exerciseId(), request.reps(), request.weightKg(), request.rpe());
        return SessionResponse.from(session);
    }

    @PostMapping("/{sessionId}/finish")
    public SessionResponse finishSession(@PathVariable UUID sessionId) {
        WorkoutSession session = workoutService.finishSession(sessionId);
        return SessionResponse.from(session);
    }

    @GetMapping
    public SessionListResponse listSessions(@RequestParam(defaultValue = "0") @Min(0) int page,
                                            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return SessionListResponse.from(workoutService.listSessions(page, size));
    }
}