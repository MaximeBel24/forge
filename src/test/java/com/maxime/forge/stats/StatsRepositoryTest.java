package com.maxime.forge.stats;

import com.maxime.forge.IntegrationTest;
import com.maxime.forge.TestAccounts;
import com.maxime.forge.account.Role;
import com.maxime.forge.exercise.ExerciseService;
import com.maxime.forge.exercise.MuscleGroup;
import com.maxime.forge.workout.WorkoutService;
import com.maxime.forge.workout.WorkoutType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

@IntegrationTest
class StatsRepositoryTest {

    @Autowired
    private StatsRepository statsRepository;

    @Autowired
    private WorkoutService workoutService;

    @Autowired
    private ExerciseService exerciseService;

    @Autowired
    private JdbcClient jdbcClient;

    @Autowired
    private TestAccounts accounts;

    private UUID julienId;
    private UUID claraId;
    private UUID benchPressId;
    private UUID squatId;

    @BeforeEach
    void cleanDatabase() {
        jdbcClient.sql("TRUNCATE set_entries, workouts, exercises, accounts").update();
        julienId = accounts.create("julien", Role.USER).getId();
        claraId = accounts.create("clara", Role.USER).getId();
        benchPressId = exerciseService.createCatalogExercise("Développé couché", MuscleGroup.CHEST).getId();
        squatId = exerciseService.createCatalogExercise("Squat", MuscleGroup.LEGS).getId();
    }

    // Une séance terminée, avec une série par charge donnée, toutes au même nombre de répétitions.
    private void finishedWorkout(UUID accountId, LocalDate date, UUID exerciseId, int reps, double... weightsKg) {
        UUID workoutId = workoutService.startWorkout(accountId, date, WorkoutType.PUSH).getId();
        for (double weightKg : weightsKg) {
            workoutService.logSet(accountId, workoutId, exerciseId, reps, weightKg, 8);
        }
        workoutService.finishWorkout(accountId, workoutId);
    }

    private void workoutInProgress(UUID accountId, LocalDate date, UUID exerciseId, int reps, double weightKg) {
        UUID workoutId = workoutService.startWorkout(accountId, date, WorkoutType.PUSH).getId();
        workoutService.logSet(accountId, workoutId, exerciseId, reps, weightKg, 8);
    }

    // ---------- Le volume par semaine ----------

    // Cinq semaines de Julien, du lundi 2 novembre au dimanche 6 décembre 2026 :
    //   semaine du 2/11  : 10 × 100 + 5 × 100 = 1 500 kg, en deux séances
    //   semaine du 9/11  : rien
    //   semaine du 16/11 : 5 × 100 + 4 × 100 = 900 kg, en une séance
    //   semaine du 23/11 : 6 × 100 = 600 kg
    //   semaine du 30/11 : une séance en cours, qui ne compte pas encore
    private void fiveWeeksOfTraining() {
        finishedWorkout(julienId, LocalDate.of(2026, 11, 3), benchPressId, 10, 100);
        finishedWorkout(julienId, LocalDate.of(2026, 11, 5), squatId, 5, 100);
        UUID workoutId = workoutService.startWorkout(julienId, LocalDate.of(2026, 11, 18), WorkoutType.PUSH).getId();
        workoutService.logSet(julienId, workoutId, benchPressId, 5, 100, 8);
        workoutService.logSet(julienId, workoutId, benchPressId, 4, 100, 9);
        workoutService.finishWorkout(julienId, workoutId);
        finishedWorkout(julienId, LocalDate.of(2026, 11, 25), squatId, 6, 100);
        workoutInProgress(julienId, LocalDate.of(2026, 12, 1), benchPressId, 10, 100);
    }

    @Test
    void sumsVolumePerWeekIncludingEmptyWeeks() {
        fiveWeeksOfTraining();

        List<WeeklyVolume> weeks = statsRepository.weeklyVolume(julienId, LocalDate.of(2026, 11, 2), LocalDate.of(2026, 12, 6));

        assertEquals(List.of(
                LocalDate.of(2026, 11, 2), LocalDate.of(2026, 11, 9), LocalDate.of(2026, 11, 16),
                LocalDate.of(2026, 11, 23), LocalDate.of(2026, 11, 30)), weeks.stream().map(WeeklyVolume::weekStart).toList());
        assertEquals(List.of(1500.0, 0.0, 900.0, 600.0, 0.0), weeks.stream().map(WeeklyVolume::volumeKg).toList());
        assertEquals(List.of(2L, 0L, 1L, 1L, 0L), weeks.stream().map(WeeklyVolume::workouts).toList());
    }

    @Test
    void averagesTheLastFourWeeks() {
        fiveWeeksOfTraining();

        List<WeeklyVolume> weeks = statsRepository.weeklyVolume(julienId, LocalDate.of(2026, 11, 2), LocalDate.of(2026, 12, 6));

        // 1 500 / 1, (1 500 + 0) / 2, (1 500 + 0 + 900) / 3, (1 500 + 0 + 900 + 600) / 4, puis (0 + 900 + 600 + 0) / 4
        assertEquals(List.of(1500.0, 750.0, 800.0, 750.0, 375.0), weeks.stream().map(WeeklyVolume::movingAverageKg).toList());
    }

    @Test
    void countsWholeWeeksFromMondayToSunday() {
        fiveWeeksOfTraining();

        // Du mercredi 4 au mardi 17 novembre : les semaines entières du 2, du 9 et du 16 novembre.
        List<WeeklyVolume> weeks = statsRepository.weeklyVolume(julienId, LocalDate.of(2026, 11, 4), LocalDate.of(2026, 11, 17));

        assertEquals(List.of(LocalDate.of(2026, 11, 2), LocalDate.of(2026, 11, 9), LocalDate.of(2026, 11, 16)),
                weeks.stream().map(WeeklyVolume::weekStart).toList());
        assertEquals(List.of(1500.0, 0.0, 900.0), weeks.stream().map(WeeklyVolume::volumeKg).toList());
    }

    @Test
    void returnsEmptyWeeksWhenNothingWasLifted() {
        List<WeeklyVolume> weeks = statsRepository.weeklyVolume(julienId, LocalDate.of(2026, 1, 5), LocalDate.of(2026, 1, 18));

        assertEquals(List.of(
                new WeeklyVolume(LocalDate.of(2026, 1, 5), 0, 0, 0),
                new WeeklyVolume(LocalDate.of(2026, 1, 12), 0, 0, 0)), weeks);
    }

    @Test
    void countsOnlyTheAccountsWorkoutsAndKeepsItsEmptyWeeks() {
        finishedWorkout(julienId, LocalDate.of(2026, 11, 3), benchPressId, 10, 100);    // semaine du 2/11 : Julien
        finishedWorkout(claraId, LocalDate.of(2026, 11, 10), squatId, 5, 140);          // semaine du 9/11 : Clara seulement
                                                                                        // semaine du 16/11 : personne
        List<WeeklyVolume> weeks = statsRepository.weeklyVolume(julienId, LocalDate.of(2026, 11, 2), LocalDate.of(2026, 11, 22));

        // Trois semaines pour Julien, même celles où il n'a rien fait : la séance de Clara n'apparaît nulle part.
        assertEquals(List.of(
                new WeeklyVolume(LocalDate.of(2026, 11, 2), 1, 1000, 1000),
                new WeeklyVolume(LocalDate.of(2026, 11, 9), 0, 0, 500),
                new WeeklyVolume(LocalDate.of(2026, 11, 16), 0, 0, 333.3)), weeks);
    }

    // ---------- La progression d'un exercice ----------

    @Test
    void followsTheTopWeightOfEachWorkout() {
        finishedWorkout(julienId, LocalDate.of(2026, 10, 6), benchPressId, 5, 80, 85);
        finishedWorkout(julienId, LocalDate.of(2026, 10, 13), benchPressId, 5, 82.5);
        finishedWorkout(julienId, LocalDate.of(2026, 10, 20), benchPressId, 5, 85, 87.5);
        finishedWorkout(julienId, LocalDate.of(2026, 10, 27), benchPressId, 5, 87.5);
        finishedWorkout(julienId, LocalDate.of(2026, 10, 29), squatId, 5, 140);                // un autre exercice
        workoutInProgress(julienId, LocalDate.of(2026, 11, 3), benchPressId, 1, 120);          // pas encore terminée

        List<ExerciseProgress> progress = statsRepository.progression(julienId, benchPressId);

        assertEquals(List.of(
                new ExerciseProgress(LocalDate.of(2026, 10, 6), 85, null, 85, true),
                new ExerciseProgress(LocalDate.of(2026, 10, 13), 82.5, 85.0, 85, false),
                new ExerciseProgress(LocalDate.of(2026, 10, 20), 87.5, 82.5, 87.5, true),
                new ExerciseProgress(LocalDate.of(2026, 10, 27), 87.5, 87.5, 87.5, false)), progress);
    }

    @Test
    void firstWorkoutHasNoPreviousWeight() {
        finishedWorkout(julienId, LocalDate.of(2026, 10, 6), benchPressId, 5, 80);

        ExerciseProgress first = statsRepository.progression(julienId, benchPressId).getFirst();

        assertNull(first.previousTopWeightKg());
    }

    @Test
    void returnsNothingForAnExerciseNeverDone() {
        finishedWorkout(julienId, LocalDate.of(2026, 10, 6), benchPressId, 5, 80);

        assertEquals(List.of(), statsRepository.progression(julienId, squatId));
    }

    @Test
    void followsOnlyTheAccountsWorkouts() {
        finishedWorkout(julienId, LocalDate.of(2026, 10, 6), benchPressId, 5, 80);
        finishedWorkout(claraId, LocalDate.of(2026, 10, 8), benchPressId, 5, 60);

        List<ExerciseProgress> progress = statsRepository.progression(julienId, benchPressId);

        assertEquals(List.of(new ExerciseProgress(LocalDate.of(2026, 10, 6), 80, null, 80, true)), progress);
    }
}
