ALTER TABLE workout_sessions RENAME TO workouts;
ALTER TABLE workouts RENAME COLUMN session_date TO workout_date;
ALTER TABLE workouts RENAME COLUMN session_type TO workout_type;

ALTER TABLE set_entries RENAME COLUMN session_id TO workout_id;

ALTER INDEX one_session_in_progress RENAME TO one_workout_in_progress;

ALTER TABLE set_entries RENAME CONSTRAINT set_entries_session_id_fkey TO set_entries_workout_id_fkey;
ALTER TABLE set_entries RENAME CONSTRAINT set_entries_session_id_not_null TO set_entries_workout_id_not_null;
ALTER TABLE workouts RENAME CONSTRAINT workout_sessions_id_not_null TO workouts_id_not_null;
ALTER TABLE workouts RENAME CONSTRAINT workout_sessions_pkey TO workouts_pkey;
ALTER TABLE workouts RENAME CONSTRAINT workout_sessions_session_date_not_null TO workouts_workout_date_not_null;
ALTER TABLE workouts RENAME CONSTRAINT workout_sessions_session_type_check TO workouts_workout_type_check;
ALTER TABLE workouts RENAME CONSTRAINT workout_sessions_session_type_not_null TO workouts_workout_type_not_null;
ALTER TABLE workouts RENAME CONSTRAINT workout_sessions_status_check TO workouts_status_check;
ALTER TABLE workouts RENAME CONSTRAINT workout_sessions_status_not_null TO workouts_status_not_null;
