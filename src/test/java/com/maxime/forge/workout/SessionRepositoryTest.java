package com.maxime.forge.workout;

import com.maxime.forge.exercise.Exercise;
import com.maxime.forge.exercise.ExerciseRepository;
import com.maxime.forge.exercise.MuscleGroup;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

// @Transactional sur une classe de test : chaque test tourne dans une transaction, annulée (ROLLBACK) à la fin.
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class SessionRepositoryTest {

    @Autowired
    private JdbcClient jdbcClient;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private SessionRepository sessionRepository;

    @Autowired
    private ExerciseRepository exerciseRepository;

    private Exercise squat;

    @BeforeEach
    void cleanDatabase() {
        String database = jdbcClient.sql("SELECT current_database()").query(String.class).single();
        assertEquals("forge_test", database);

        jdbcClient.sql("TRUNCATE set_entries, workout_sessions, exercises").update();

        squat = exerciseRepository.save(new Exercise("Squat", MuscleGroup.LEGS));
    }

    // Écrit en base ce qui est en attente (flush), puis vide le contexte de persistance (clear) :
    // la lecture suivante passera forcément par un SELECT, et pas par la mémoire d'Hibernate.
    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }

    @Test
    void savesAndFindsSessionWithItsSets() {
        WorkoutSession session = new WorkoutSession(LocalDate.of(2026, 11, 23), SessionType.LEGS);
        session.addSet(new SetEntry(squat, 5, 100, 7));
        session.addSet(new SetEntry(squat, 5, 102.5, 8.5));
        sessionRepository.save(session);
        flushAndClear();

        WorkoutSession found = sessionRepository.findById(session.getId()).orElseThrow();

        assertEquals(LocalDate.of(2026, 11, 23), found.getDate());
        assertEquals(SessionType.LEGS, found.getType());
        assertEquals(SessionStatus.IN_PROGRESS, found.getStatus());
        assertEquals(2, found.getSets().size());

        SetEntry second = found.getSets().get(1);
        assertEquals("Squat", second.exercise().getName());
        assertEquals(5, second.reps());
        assertEquals(102.5, second.weightKg());
        assertEquals(8.5, second.rpe());
    }

    @Test
    void numbersSetsFromOne() {
        WorkoutSession session = new WorkoutSession(LocalDate.of(2026, 11, 23), SessionType.LEGS);
        session.addSet(new SetEntry(squat, 8, 90, 6));
        session.addSet(new SetEntry(squat, 6, 95, 7));
        session.addSet(new SetEntry(squat, 4, 100, 8));
        sessionRepository.save(session);
        flushAndClear();

        List<Integer> setNumbers = jdbcClient
                .sql("SELECT set_number FROM set_entries WHERE session_id = :id ORDER BY set_number")
                .param("id", session.getId())
                .query(Integer.class)
                .list();

        assertEquals(List.of(1, 2, 3), setNumbers);
    }

    @Test
    void keepsFinishedStatus() {
        WorkoutSession session = new WorkoutSession(LocalDate.of(2026, 11, 23), SessionType.PUSH);
        session.finish();
        sessionRepository.save(session);
        flushAndClear();

        WorkoutSession found = sessionRepository.findById(session.getId()).orElseThrow();

        assertEquals(SessionStatus.FINISHED, found.getStatus());
    }

    @Test
    void returnsEmptyForUnknownId() {
        assertTrue(sessionRepository.findById(UUID.randomUUID()).isEmpty());
    }

    @Test
    void findsSetsOfOneExerciseAcrossSessions() {
        Exercise benchPress = exerciseRepository.save(new Exercise("Développé couché", MuscleGroup.CHEST));

        WorkoutSession monday = new WorkoutSession(LocalDate.of(2026, 11, 23), SessionType.LEGS);
        monday.addSet(new SetEntry(squat, 5, 100, 7));
        monday.addSet(new SetEntry(benchPress, 8, 80, 7));
        sessionRepository.save(monday);

        WorkoutSession thursday = new WorkoutSession(LocalDate.of(2026, 11, 26), SessionType.LEGS);
        thursday.addSet(new SetEntry(squat, 3, 110, 9));
        sessionRepository.save(thursday);
        flushAndClear();

        List<Double> squatWeights = sessionRepository.findSetsByExerciseId(squat.getId()).stream()
                .map(SetEntry::weightKg)
                .sorted()
                .toList();

        assertEquals(List.of(100.0, 110.0), squatWeights);      // les deux séances, mais pas le développé couché
        assertTrue(sessionRepository.findSetsByExerciseId(UUID.randomUUID()).isEmpty());
    }
}
