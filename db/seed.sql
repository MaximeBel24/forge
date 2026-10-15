INSERT INTO exercises (id, name, muscle_group)
VALUES ('11111111-1111-1111-1111-111111111111', 'Développé couché', 'CHEST');

INSERT INTO exercises (id, name, muscle_group)
VALUES ('22222222-2222-2222-2222-222222222222', 'Squat', 'LEGS');

INSERT INTO workout_sessions (id, session_date, session_type, status)
VALUES ('aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', CURRENT_DATE, 'PUSH', 'IN_PROGRESS');

INSERT INTO set_entries (session_id, set_number, exercise_id, reps, weight_kg, rpe)
VALUES ('aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 1, '11111111-1111-1111-1111-111111111111', 8, 80, 7);

INSERT INTO set_entries (session_id, set_number, exercise_id, reps, weight_kg, rpe)
VALUES ('aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 2, '11111111-1111-1111-1111-111111111111', 6, 85, 8);

INSERT INTO set_entries (session_id, set_number, exercise_id, reps, weight_kg, rpe)
VALUES ('aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 3, '11111111-1111-1111-1111-111111111111', 3, 90, 9);

