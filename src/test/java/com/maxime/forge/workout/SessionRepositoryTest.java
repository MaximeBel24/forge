package com.maxime.forge.workout;

import com.maxime.forge.IntegrationTest;
import com.maxime.forge.exercise.Exercise;
import com.maxime.forge.exercise.ExerciseRepository;
import com.maxime.forge.exercise.MuscleGroup;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Slice;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

// @Transactional sur une classe de test : chaque test tourne dans une transaction, annulée (ROLLBACK) à la fin.
@IntegrationTest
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
        session.addSet(new SetEntry(squat, 5, 100, 7));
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
        monday.finish();                                         // une seule séance en cours à la fois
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

    @Test
    void refusesTwoSessionsInProgress() {
        sessionRepository.save(new WorkoutSession(LocalDate.of(2026, 11, 23), SessionType.LEGS));
        sessionRepository.save(new WorkoutSession(LocalDate.of(2026, 11, 26), SessionType.PUSH));

        // L'index unique partiel de la V3 : le dernier rempart, sous le service.
        ConstraintViolationException e = assertThrows(ConstraintViolationException.class, entityManager::flush);
        assertEquals("one_session_in_progress", e.getConstraintName());
    }

    @Test
    void listsSummariesMostRecentFirst() {
        saveFinishedSession(LocalDate.of(2026, 11, 23), 2);
        saveFinishedSession(LocalDate.of(2026, 11, 26), 3);
        sessionRepository.save(new WorkoutSession(LocalDate.of(2026, 12, 3), SessionType.PUSH));
        flushAndClear();

        Slice<SessionSummary> firstPage = sessionRepository.findSummaries(PageRequest.of(0, 2));
        Slice<SessionSummary> secondPage = sessionRepository.findSummaries(PageRequest.of(1, 2));

        assertEquals(List.of(LocalDate.of(2026, 12, 3), LocalDate.of(2026, 11, 26)),
                firstPage.getContent().stream().map(SessionSummary::date).toList());
        assertEquals(List.of(0L, 3L), firstPage.getContent().stream().map(SessionSummary::setCount).toList());
        assertTrue(firstPage.hasNext());
        assertEquals(1, secondPage.getContent().size());
        assertFalse(secondPage.hasNext());
    }

    @Test
    void renumbersSetsInDatabaseAfterRemoval() {
        WorkoutSession session = new WorkoutSession(LocalDate.of(2026, 11, 23), SessionType.LEGS);
        session.addSet(new SetEntry(squat, 8, 90, 6));
        session.addSet(new SetEntry(squat, 6, 95, 7));
        session.addSet(new SetEntry(squat, 4, 100, 8));
        WorkoutSession saved = sessionRepository.save(session);
        entityManager.flush();

        saved.removeSet(2);
        flushAndClear();

        List<String> rows = jdbcClient.sql("SELECT set_number || ':' || reps FROM set_entries WHERE session_id = :id ORDER BY set_number")
                .param("id", session.getId())
                .query(String.class)
                .list();
        assertEquals(List.of("1:8", "2:4"), rows);      // pas de trou dans la numérotation
    }

    private void saveFinishedSession(LocalDate date, int setCount) {
        WorkoutSession session = new WorkoutSession(date, SessionType.LEGS);
        for (int i = 0; i < setCount; i++) {
            session.addSet(new SetEntry(squat, 5, 100, 7));
        }
        session.finish();
        sessionRepository.save(session);
    }
}
