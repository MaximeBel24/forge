DROP TABLE IF EXISTS set_entries;
DROP TABLE IF EXISTS workout_sessions;
DROP TABLE IF EXISTS exercises;

CREATE TABLE exercises (
    id uuid PRIMARY KEY,
    name text NOT NULL UNIQUE,
    muscle_group text NOT NULL CHECK ( muscle_group IN ('CHEST', 'BACK', 'SHOULDERS', 'LEGS', 'ARMS'))
);

CREATE TABLE workout_sessions (
    id uuid PRIMARY KEY,
    session_date  date NOT NULL,
    session_type text NOT NULL CHECK ( session_type IN ('PUSH', 'PULL', 'LEGS')),
    status text NOT NULL CHECK ( status IN ('IN_PROGRESS', 'FINISHED'))
);

CREATE TABLE set_entries (
    session_id uuid NOT NULL REFERENCES workout_sessions (id) ON DELETE CASCADE,
    set_number integer NOT NULL CHECK ( set_number >= 1 ),
    exercise_id uuid NOT NULL REFERENCES exercises (id),
    reps integer NOT NULL CHECK ( reps >= 1 ),
    weight_kg numeric(6,2) NOT NULL CHECK ( weight_kg >= 0 ),
    rpe numeric(3,1) NOT NULL CHECK ( rpe >= 1 AND rpe <= 10),
    PRIMARY KEY (session_id, set_number)
);