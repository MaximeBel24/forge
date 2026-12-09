UPDATE workout_sessions
SET status = 'FINISHED'
WHERE status = 'IN_PROGRESS'
    AND id <> (SELECT latest.id
               FROM workout_sessions latest
               WHERE latest.status = 'IN_PROGRESS'
               ORDER BY latest.session_date DESC, latest.id
               LIMIT 1);

CREATE UNIQUE INDEX one_session_in_progress
    ON workout_sessions (status)
    WHERE status = 'IN_PROGRESS';
