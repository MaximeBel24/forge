package com.maxime.forge.workout;

import com.maxime.forge.IntegrationTest;
import com.maxime.forge.TestAccounts;
import com.maxime.forge.account.Role;
import com.maxime.forge.exercise.Exercise;
import com.maxime.forge.exercise.ExerciseRepository;
import com.maxime.forge.exercise.MuscleGroup;
import jakarta.persistence.EntityManager;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Slice;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Transactional;

import java.sql.SQLException;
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

    @Autowired
    private TestAccounts accounts;

    private UUID julienId;
    private UUID claraId;
    private Exercise squat;

    @BeforeEach
    void cleanDatabase() {
        String database = jdbcClient.sql("SELECT current_database()").query(String.class).single();
        assertEquals("forge_test", database);

        jdbcClient.sql("TRUNCATE set_entries, workouts, exercises, accounts").update();
        julienId = accounts.create("julien", Role.USER).getId();
        claraId = accounts.create("clara", Role.USER).getId();

        squat = exerciseRepository.save(Exercise.inCatalog("Squat", MuscleGroup.LEGS));
    }

    // Écrit en base ce qui est en attente (flush), puis vide le contexte de persistance (clear) :
    // la lecture suivante passera forcément par un SELECT, et pas par la mémoire d'Hibernate.
    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }

    @Test
    void savesAndFindsWorkoutWithItsSets() {
        Workout workout = new Workout(julienId, LocalDate.of(2026, 11, 23), WorkoutType.LEGS);
        workout.addSet(new SetEntry(squat, 5, 100, 7));
        workout.addSet(new SetEntry(squat, 5, 102.5, 8.5));
        workoutRepository.save(workout);
        flushAndClear();

        Workout found = workoutRepository.findWithSetsByIdAndAccountId(workout.getId(), julienId).orElseThrow();

        assertEquals(julienId, found.getAccountId());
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
    void hidesTheWorkoutFromAnotherAccount() {
        Workout workout = workoutRepository.save(new Workout(julienId, LocalDate.of(2026, 11, 23), WorkoutType.LEGS));
        flushAndClear();

        assertTrue(workoutRepository.findWithSetsByIdAndAccountId(workout.getId(), claraId).isEmpty());
    }

    @Test
    void numbersSetsFromOne() {
        Workout workout = new Workout(julienId, LocalDate.of(2026, 11, 23), WorkoutType.LEGS);
        workout.addSet(new SetEntry(squat, 8, 90, 6));
        workout.addSet(new SetEntry(squat, 6, 95, 7));
        workout.addSet(new SetEntry(squat, 4, 100, 8));
        workoutRepository.save(workout);
        flushAndClear();

        List<Integer> setNumbers = jdbcClient
                .sql("SELECT set_number FROM set_entries WHERE workout_id = :id ORDER BY set_number")
                .param("id", workout.getId())
                .query(Integer.class)
                .list();

        assertEquals(List.of(1, 2, 3), setNumbers);
    }

    @Test
    void keepsFinishedStatus() {
        Workout workout = new Workout(julienId, LocalDate.of(2026, 11, 23), WorkoutType.PUSH);
        workout.addSet(new SetEntry(squat, 5, 100, 7));
        workout.finish();
        workoutRepository.save(workout);
        flushAndClear();

        Workout found = workoutRepository.findWithSetsByIdAndAccountId(workout.getId(), julienId).orElseThrow();

        assertEquals(WorkoutStatus.FINISHED, found.getStatus());
    }

    @Test
    void returnsEmptyForUnknownId() {
        assertTrue(workoutRepository.findWithSetsByIdAndAccountId(UUID.randomUUID(), julienId).isEmpty());
    }

    @Test
    void refusesAWorkoutWithoutAccount() {
        // Le constructeur Java refuse déjà un compte vide ; ici on passe par SQL pour tester la base seule.
        DataIntegrityViolationException e = assertThrows(DataIntegrityViolationException.class,
                () -> jdbcClient.sql("""
                        INSERT INTO workouts (id, workout_date, workout_type, status)
                        VALUES (gen_random_uuid(), DATE '2026-11-23', 'LEGS', 'IN_PROGRESS')
                        """).update());

        SQLException cause = assertInstanceOf(SQLException.class, e.getMostSpecificCause());
        assertEquals("23502", cause.getSQLState());              // not_null_violation
    }

    @Test
    void findsSetsOfOneExerciseAcrossTheAccountsWorkouts() {
        Exercise benchPress = exerciseRepository.save(Exercise.inCatalog("Développé couché", MuscleGroup.CHEST));

        Workout monday = new Workout(julienId, LocalDate.of(2026, 11, 23), WorkoutType.LEGS);
        monday.addSet(new SetEntry(squat, 5, 100, 7));
        monday.addSet(new SetEntry(benchPress, 8, 80, 7));
        monday.finish();                                         // une seule séance en cours par compte
        workoutRepository.save(monday);

        Workout thursday = new Workout(julienId, LocalDate.of(2026, 11, 26), WorkoutType.LEGS);
        thursday.addSet(new SetEntry(squat, 3, 110, 9));
        workoutRepository.save(thursday);

        Workout clarasWorkout = new Workout(claraId, LocalDate.of(2026, 11, 26), WorkoutType.LEGS);
        clarasWorkout.addSet(new SetEntry(squat, 3, 140, 9));
        workoutRepository.save(clarasWorkout);
        flushAndClear();

        List<Double> squatWeights = workoutRepository.findSetsByExerciseIdAndAccountId(squat.getId(), julienId).stream()
                .map(SetEntry::weightKg)
                .sorted()
                .toList();

        assertEquals(List.of(100.0, 110.0), squatWeights);      // ses deux séances, ni le développé couché, ni Clara
        assertTrue(workoutRepository.findSetsByExerciseIdAndAccountId(UUID.randomUUID(), julienId).isEmpty());
    }

    @Test
    void refusesTwoWorkoutsInProgressForOneAccount() {
        workoutRepository.save(new Workout(julienId, LocalDate.of(2026, 11, 23), WorkoutType.LEGS));
        workoutRepository.save(new Workout(julienId, LocalDate.of(2026, 11, 26), WorkoutType.PUSH));

        // L'index unique partiel, refait par la V7 : le dernier rempart, sous le service.
        ConstraintViolationException e = assertThrows(ConstraintViolationException.class, entityManager::flush);
        assertEquals("one_workout_in_progress", e.getConstraintName());
    }

    @Test
    void acceptsOneWorkoutInProgressPerAccount() {
        workoutRepository.save(new Workout(julienId, LocalDate.of(2026, 11, 26), WorkoutType.LEGS));
        workoutRepository.save(new Workout(claraId, LocalDate.of(2026, 11, 26), WorkoutType.PUSH));
        flushAndClear();

        assertTrue(workoutRepository.existsByAccountIdAndStatus(julienId, WorkoutStatus.IN_PROGRESS));
        assertTrue(workoutRepository.existsByAccountIdAndStatus(claraId, WorkoutStatus.IN_PROGRESS));
    }

    @Test
    void listsSummariesMostRecentFirst() {
        saveFinishedWorkout(julienId, LocalDate.of(2026, 11, 23), 2);
        saveFinishedWorkout(julienId, LocalDate.of(2026, 11, 26), 3);
        workoutRepository.save(new Workout(julienId, LocalDate.of(2026, 12, 3), WorkoutType.PUSH));
        flushAndClear();

        Slice<WorkoutSummary> firstPage = workoutRepository.findSummaries(julienId, PageRequest.of(0, 2));
        Slice<WorkoutSummary> secondPage = workoutRepository.findSummaries(julienId, PageRequest.of(1, 2));

        assertEquals(List.of(LocalDate.of(2026, 12, 3), LocalDate.of(2026, 11, 26)),
                firstPage.getContent().stream().map(WorkoutSummary::date).toList());
        assertEquals(List.of(0L, 3L), firstPage.getContent().stream().map(WorkoutSummary::setCount).toList());
        assertTrue(firstPage.hasNext());
        assertEquals(1, secondPage.getContent().size());
        assertFalse(secondPage.hasNext());
    }

    @Test
    void listsOnlyTheAccountsSummaries() {
        saveFinishedWorkout(julienId, LocalDate.of(2026, 11, 23), 2);
        saveFinishedWorkout(claraId, LocalDate.of(2026, 11, 24), 4);
        flushAndClear();

        List<WorkoutSummary> summaries = workoutRepository.findSummaries(claraId, PageRequest.of(0, 20)).getContent();

        assertEquals(1, summaries.size());
        assertEquals(LocalDate.of(2026, 11, 24), summaries.getFirst().date());
    }

    @Test
    void renumbersSetsInDatabaseAfterRemoval() {
        Workout workout = new Workout(julienId, LocalDate.of(2026, 11, 23), WorkoutType.LEGS);
        workout.addSet(new SetEntry(squat, 8, 90, 6));
        workout.addSet(new SetEntry(squat, 6, 95, 7));
        workout.addSet(new SetEntry(squat, 4, 100, 8));
        Workout saved = workoutRepository.save(workout);
        entityManager.flush();

        saved.removeSet(2);
        flushAndClear();

        List<String> rows = jdbcClient.sql("SELECT set_number || ':' || reps FROM set_entries WHERE workout_id = :id ORDER BY set_number")
                .param("id", workout.getId())
                .query(String.class)
                .list();
        assertEquals(List.of("1:8", "2:4"), rows);      // pas de trou dans la numérotation
    }

    private void saveFinishedWorkout(UUID accountId, LocalDate date, int setCount) {
        Workout workout = new Workout(accountId, date, WorkoutType.LEGS);
        for (int i = 0; i < setCount; i++) {
            workout.addSet(new SetEntry(squat, 5, 100, 7));
        }
        workout.finish();
        workoutRepository.save(workout);
    }
}
