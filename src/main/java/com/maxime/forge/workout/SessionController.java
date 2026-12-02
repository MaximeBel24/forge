package com.maxime.forge.workout;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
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
    public ResponseEntity<SessionResponse> getSession(@PathVariable UUID sessionId) {
        return workoutService.findSession(sessionId)
                .map(SessionResponse::from)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<SessionResponse> startSession(@Valid @RequestBody StartSessionRequest request) {
        WorkoutSession session = workoutService.startSession(request.date(), request.type());
        URI location = URI.create("/api/sessions/" + session.getId());
        return ResponseEntity.created(location)
                .body(SessionResponse.from(session));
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
}
