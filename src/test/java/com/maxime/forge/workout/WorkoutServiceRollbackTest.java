package com.maxime.forge.workout;

import com.maxime.forge.exercise.ExerciseService;
import com.maxime.forge.exercise.MuscleGroup;
import com.maxime.forge.notification.RecordNotifier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.convention.TestBean;

import java.time.LocalDate;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

// Prouve que @Transactional annule TOUT le travail de logSet quand une erreur survient à la fin.
@SpringBootTest
@ActiveProfiles("test")
class WorkoutServiceRollbackTest {

    @Autowired
    private JdbcClient jdbcClient;

    @Autowired
    private WorkoutService workoutService;

    @Autowired
    private ExerciseService exerciseService;

    // @TestBean remplace le bean RecordNotifier de l'application par celui que renvoie
    // la méthode statique du même nom, juste en dessous : un notificateur toujours en panne.
    @TestBean
    private RecordNotifier recordNotifier;

    static RecordNotifier recordNotifier() {
        return (exercise, estimatedOneRepMax) -> {
            throw new IllegalStateException("panne de notification");
        };
    }

    private UUID benchPressId;

    @BeforeEach
    void cleanDatabase() {
        String database = jdbcClient.sql("SELECT current_database()").query(String.class).single();
        assertEquals("forge_test", database);

        jdbcClient.sql("TRUNCATE set_entries, workout_sessions, exercises").update();

        benchPressId = exerciseService.createExercise("Développé couché", MuscleGroup.CHEST).getId();
    }

    @Test
    void rollsBackWhenNotificationFails() {
        UUID sessionId = workoutService.startSession(LocalDate.of(2026, 11, 23), SessionType.PUSH).getId();

        // Dans logSet, la série est ajoutée et enregistrée, PUIS la notification du record échoue.
        IllegalStateException e = assertThrows(IllegalStateException.class,
                () -> workoutService.logSet(sessionId, benchPressId, 8, 80, 7));
        assertEquals("panne de notification", e.getMessage());

        // La transaction est annulée : la série n'est pas en base.
        Integer sets = jdbcClient.sql("SELECT count(*) FROM set_entries WHERE session_id = :id")
                .param("id", sessionId)
                .query(Integer.class)
                .single();
        assertEquals(0, sets);
    }
}
