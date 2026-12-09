package com.maxime.forge.stats;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class StatsRepository {

    private final JdbcClient jdbcClient;

    public List<WeeklyVolume> weeklyVolume(UUID accountId, LocalDate from, LocalDate to) {
        return jdbcClient.sql("""
                            WITH weeks AS (
                                SELECT week_start::date AS week_start
                                FROM generate_series(date_trunc('week', :from), date_trunc('week', :to), interval '1 week') AS week_start
                            ),
                            weekly AS (
                                SELECT weeks.week_start,
                                       count(DISTINCT w.id) AS workouts,
                                       coalesce(sum(s.reps * s.weight_kg), 0) as volume_kg
                                FROM weeks
                                LEFT JOIN workouts w ON w.account_id = :accountId
                                                    AND w.status = 'FINISHED'
                                                    AND w.workout_date >= weeks.week_start
                                                    AND w.workout_date < weeks.week_start + 7
                                LEFT JOIN set_entries s ON s.workout_id = w.id
                                GROUP BY weeks.week_start
                            )
                            SELECT week_start, workouts, volume_kg,
                                   round(avg(volume_kg) OVER (ORDER BY week_start ROWS BETWEEN 3 PRECEDING AND CURRENT ROW), 1) AS moving_average_kg
                            FROM weekly
                            ORDER BY week_start
                        """)
                .param("from", from)
                .param("to", to)
                .param("accountId", accountId)
                .query(WeeklyVolume.class)
                .list();
    }

    public List<ExerciseProgress> progression(UUID accountId, UUID exerciseId) {
        return jdbcClient.sql("""
                            WITH per_workout AS (
                                SELECT w.id, w.workout_date, max(s.weight_kg) AS top_weight_kg
                                FROM set_entries s
                                JOIN workouts w ON w.id = s.workout_id
                                WHERE s.exercise_id = :exerciseId
                                  AND w.account_id = :accountId
                                  AND w.status = 'FINISHED'
                                GROUP BY w.id, w.workout_date
                            )
                            SELECT workout_date AS date,
                                   top_weight_kg,
                                   lag(top_weight_kg) OVER chrono AS previous_top_weight_kg,
                                   max(top_weight_kg) OVER chrono AS best_so_far_kg,
                                   top_weight_kg > coalesce(max(top_weight_kg) OVER (chrono ROWS BETWEEN UNBOUNDED PRECEDING AND 1 PRECEDING), 0) AS personal_record
                            FROM per_workout
                            WINDOW chrono AS (ORDER BY workout_date, id)
                            ORDER BY workout_date, id;
                        """)
                .param("exerciseId", exerciseId)
                .param("accountId", accountId)
                .query(ExerciseProgress.class)
                .list();
    }
}
