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
class WorkoutRepositoryTest {

    @Autowired
    private JdbcClient jdbcClient;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private WorkoutRepository workoutRepository;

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
    void savesAndFindsWorkoutWithItsSets() {
        Workout workout = new Workout(LocalDate.of(2026, 11, 23), WorkoutType.LEGS);
        workout.addSet(new SetEntry(squat, 5, 100, 7));
        workout.addSet(new SetEntry(squat, 5, 102.5, 8.5));
        workoutRepository.save(workout);
        flushAndClear();

        Workout found = workoutRepository.findById(workout.getId()).orElseThrow();

        assertEquals(LocalDate.of(2026, 11, 23), found.getDate());
        assertEquals(WorkoutType.LEGS, found.getType());
        assertEquals(WorkoutStatus.IN_PROGRESS, found.getStatus());
        assertEquals(2, found.getSets().size());

        SetEntry second = found.getSets().get(1);
        assertEquals("Squat", second.exercise().getName());
        assertEquals(5, second.reps());
        assertEquals(102.5, second.weightKg());
        assertEquals(8.5, second.rpe());
    }

    @Test
    void numbersSetsFromOne() {
        Workout workout = new Workout(LocalDate.of(2026, 11, 23), WorkoutType.LEGS);
        workout.addSet(new SetEntry(squat, 8, 90, 6));
        workout.addSet(new SetEntry(squat, 6, 95, 7));
        workout.addSet(new SetEntry(squat, 4, 100, 8));
        workoutRepository.save(workout);
        flushAndClear();

        List<Integer> setNumbers = jdbcClient
                .sql("SELECT set_number FROM set_entries WHERE session_id = :id ORDER BY set_number")
                .param("id", workout.getId())
                .query(Integer.class)
                .list();

        assertEquals(List.of(1, 2, 3), setNumbers);
    }

    @Test
    void keepsFinishedStatus() {
        Workout workout = new Workout(LocalDate.of(2026, 11, 23), WorkoutType.PUSH);
        workout.addSet(new SetEntry(squat, 5, 100, 7));
        workout.finish();
        workoutRepository.save(workout);
        flushAndClear();

        Workout found = workoutRepository.findById(workout.getId()).orElseThrow();

        assertEquals(WorkoutStatus.FINISHED, found.getStatus());
    }

    @Test
    void returnsEmptyForUnknownId() {
        assertTrue(workoutRepository.findById(UUID.randomUUID()).isEmpty());
    }

    @Test
    void findsSetsOfOneExerciseAcrossWorkouts() {
        Exercise benchPress = exerciseRepository.save(new Exercise("Développé couché", MuscleGroup.CHEST));

        Workout monday = new Workout(LocalDate.of(2026, 11, 23), WorkoutType.LEGS);
        monday.addSet(new SetEntry(squat, 5, 100, 7));
        monday.addSet(new SetEntry(benchPress, 8, 80, 7));
        monday.finish();                                         // une seule séance en cours à la fois
        workoutRepository.save(monday);

        Workout thursday = new Workout(LocalDate.of(2026, 11, 26), WorkoutType.LEGS);
        thursday.addSet(new SetEntry(squat, 3, 110, 9));
        workoutRepository.save(thursday);
        flushAndClear();

        List<Double> squatWeights = workoutRepository.findSetsByExerciseId(squat.getId()).stream()
                .map(SetEntry::weightKg)
                .sorted()
                .toList();

        assertEquals(List.of(100.0, 110.0), squatWeights);      // les deux séances, mais pas le développé couché
        assertTrue(workoutRepository.findSetsByExerciseId(UUID.randomUUID()).isEmpty());
    }

    @Test
    void refusesTwoWorkoutsInProgress() {
        workoutRepository.save(new Workout(LocalDate.of(2026, 11, 23), WorkoutType.LEGS));
        workoutRepository.save(new Workout(LocalDate.of(2026, 11, 26), WorkoutType.PUSH));

        // L'index unique partiel de la V3 : le dernier rempart, sous le service.
        ConstraintViolationException e = assertThrows(ConstraintViolationException.class, entityManager::flush);
        assertEquals("one_session_in_progress", e.getConstraintName());
    }

    @Test
    void listsSummariesMostRecentFirst() {
        saveFinishedWorkout(LocalDate.of(2026, 11, 23), 2);
        saveFinishedWorkout(LocalDate.of(2026, 11, 26), 3);
        workoutRepository.save(new Workout(LocalDate.of(2026, 12, 3), WorkoutType.PUSH));
        flushAndClear();

        Slice<WorkoutSummary> firstPage = workoutRepository.findSummaries(PageRequest.of(0, 2));
        Slice<WorkoutSummary> secondPage = workoutRepository.findSummaries(PageRequest.of(1, 2));

        assertEquals(List.of(LocalDate.of(2026, 12, 3), LocalDate.of(2026, 11, 26)),
                firstPage.getContent().stream().map(WorkoutSummary::date).toList());
        assertEquals(List.of(0L, 3L), firstPage.getContent().stream().map(WorkoutSummary::setCount).toList());
        assertTrue(firstPage.hasNext());
        assertEquals(1, secondPage.getContent().size());
        assertFalse(secondPage.hasNext());
    }

    @Test
    void renumbersSetsInDatabaseAfterRemoval() {
        Workout workout = new Workout(LocalDate.of(2026, 11, 23), WorkoutType.LEGS);
        workout.addSet(new SetEntry(squat, 8, 90, 6));
        workout.addSet(new SetEntry(squat, 6, 95, 7));
        workout.addSet(new SetEntry(squat, 4, 100, 8));
        Workout saved = workoutRepository.save(workout);
        entityManager.flush();

        saved.removeSet(2);
        flushAndClear();

        List<String> rows = jdbcClient.sql("SELECT set_number || ':' || reps FROM set_entries WHERE session_id = :id ORDER BY set_number")
                .param("id", workout.getId())
                .query(String.class)
                .list();
        assertEquals(List.of("1:8", "2:4"), rows);      // pas de trou dans la numérotation
    }

    private void saveFinishedWorkout(LocalDate date, int setCount) {
        Workout workout = new Workout(date, WorkoutType.LEGS);
        for (int i = 0; i < setCount; i++) {
            workout.addSet(new SetEntry(squat, 5, 100, 7));
        }
        workout.finish();
        workoutRepository.save(workout);
    }
}
