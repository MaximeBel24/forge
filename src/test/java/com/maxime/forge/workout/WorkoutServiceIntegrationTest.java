package com.maxime.forge.workout;

import com.maxime.forge.IntegrationTest;
import com.maxime.forge.exercise.ExerciseService;
import com.maxime.forge.exercise.MuscleGroup;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

// Pas de @Transactional sur ce test : chaque appel au service ouvre et valide SA transaction, comme dans l'application.
// On vérifie ensuite ce qui est vraiment arrivé dans la base, avec JdbcClient.
@IntegrationTest
class WorkoutServiceIntegrationTest {

    @Autowired
    private JdbcClient jdbcClient;

    @Autowired
    private WorkoutService workoutService;

    @Autowired
    private ExerciseService exerciseService;

    private UUID benchPressId;

    @BeforeEach
    void cleanDatabase() {
        String database = jdbcClient.sql("SELECT current_database()").query(String.class).single();
        assertEquals("forge_test", database);

        jdbcClient.sql("TRUNCATE set_entries, workout_sessions, exercises").update();

        benchPressId = exerciseService.createExercise("Développé couché", MuscleGroup.CHEST).getId();
    }

    private List<Integer> repsInDatabase(UUID sessionId) {
        return jdbcClient.sql("SELECT reps FROM set_entries WHERE session_id = :id ORDER BY set_number")
                .param("id", sessionId)
                .query(Integer.class)
                .list();
    }

    @Test
    void persistsLoggedSets() {
        UUID sessionId = workoutService.startSession(LocalDate.of(2026, 11, 23), SessionType.PUSH).getId();

        workoutService.logSet(sessionId, benchPressId, 8, 80, 7);
        workoutService.logSet(sessionId, benchPressId, 6, 85, 8);

        assertEquals(List.of(8, 6), repsInDatabase(sessionId));
    }

    @Test
    void persistsFinishedSession() {
        UUID sessionId = workoutService.startSession(LocalDate.of(2026, 11, 23), SessionType.PUSH).getId();
        workoutService.logSet(sessionId, benchPressId, 8, 80, 7);

        workoutService.finishSession(sessionId);

        String status = jdbcClient.sql("SELECT status FROM workout_sessions WHERE id = :id")
                .param("id", sessionId)
                .query(String.class)
                .single();
        assertEquals("FINISHED", status);
        assertThrows(IllegalStateException.class, () -> workoutService.logSet(sessionId, benchPressId, 3, 90, 9));
        assertEquals(List.of(8), repsInDatabase(sessionId));
    }

    @Test
    void onlyOneOfManyConcurrentStartsSucceeds() throws Exception {
        int attempts = 8;
        CountDownLatch startSignal = new CountDownLatch(1);
        AtomicInteger successes = new AtomicInteger();

        try (ExecutorService executor = Executors.newFixedThreadPool(attempts)) {
            for (int i = 0; i < attempts; i++) {
                executor.submit(() -> {
                    startSignal.await();                                      // tous partent au même signal
                    workoutService.startSession(LocalDate.of(2026, 12, 3), SessionType.PUSH);
                    return successes.incrementAndGet();
                });
            }
            startSignal.countDown();
        }                                                                     // close() attend la fin de tous

        // Refusés par le service ou par l'index de la base : peu importe, une seule séance existe.
        assertEquals(1, successes.get());
        assertEquals(1, jdbcClient.sql("SELECT count(*) FROM workout_sessions").query(Integer.class).single());
    }
}
