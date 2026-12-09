ALTER TABLE workouts ADD COLUMN account_id uuid REFERENCES accounts (id);

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM workouts) AND NOT EXISTS (SELECT 1 FROM accounts WHERE role = 'ADMIN') THEN
        RAISE EXCEPTION 'V7 : la base contient des séances, mais aucun compte ADMIN pour les recevoir.';
    END IF;
END $$;

UPDATE workouts
SET account_id = (SELECT id FROM accounts WHERE role = 'ADMIN' ORDER BY username LIMIT 1);

ALTER TABLE workouts ALTER COLUMN account_id SET NOT NULL;

DROP INDEX one_workout_in_progress;
CREATE UNIQUE INDEX one_workout_in_progress
    ON workouts (account_id)
    WHERE status = 'IN_PROGRESS';

CREATE INDEX workouts_account_id_idx ON workouts (account_id);

ALTER TABLE exercises ADD COLUMN owner_id uuid REFERENCES accounts (id);
ALTER TABLE exercises DROP CONSTRAINT exercises_name_key;
ALTER TABLE exercises ADD CONSTRAINT exercises_owner_id_name_key UNIQUE NULLS NOT DISTINCT (owner_id, name);