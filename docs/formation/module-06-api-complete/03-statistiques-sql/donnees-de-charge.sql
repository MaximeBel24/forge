-- Forge · module 6, étape 3 : des données de charge pour mesurer les requêtes.
-- 30 exercices, 50 000 séances terminées, 1 000 000 de séries. Compte de quelques secondes à une minute.
--
-- À lancer UNIQUEMENT sur la base forge_perf, déjà passée en V4 :
--   docker compose exec -T db psql -U forge -d forge_perf < docs/formation/module-06-api-complete/03-statistiques-sql/donnees-de-charge.sql

\set ON_ERROR_STOP on

-- Garde-fou : le script s'arrête net sur toute autre base que forge_perf.
DO $$
BEGIN
    IF current_database() <> 'forge_perf' THEN
        RAISE EXCEPTION 'Ce script ne tourne que sur forge_perf. Base actuelle : %', current_database();
    END IF;
END
$$;

-- Les mêmes tirages au hasard à chaque lancement.
SELECT setseed(0.42);

-- 30 exercices aux identifiants prévisibles : 00000000-0000-0000-0000-000000000001 à …030.
INSERT INTO exercises (id, name, muscle_group)
SELECT ('00000000-0000-0000-0000-' || lpad(n::text, 12, '0'))::uuid,
       'Exercice de charge ' || lpad(n::text, 2, '0'),
       (ARRAY['CHEST', 'BACK', 'SHOULDERS', 'LEGS', 'ARMS'])[1 + n % 5]
FROM generate_series(1, 30) AS n;

-- 50 000 séances terminées, de 2000 à 2014 : comme une salle entière qui utiliserait Forge.
-- Toutes avant 2015, pour ne jamais se mélanger avec tes vraies séances.
INSERT INTO workouts (id, workout_date, workout_type, status)
SELECT gen_random_uuid(),
       DATE '2000-01-03' + (n % 5475),
       (ARRAY['PUSH', 'PULL', 'LEGS'])[1 + n % 3],
       'FINISHED'
FROM generate_series(1, 50000) AS n;

-- 20 séries par séance. Un tirage au hasard r par série choisit l'exercice :
--   l'exercice 01 est dans 50 % des séries (le développé couché que tout le monde fait),
--   les exercices 02 à 05 dans 12 % chacun,
--   les exercices 06 à 30 sont rares : 0,08 % chacun, environ 800 séries.
INSERT INTO set_entries (workout_id, set_number, exercise_id, reps, weight_kg, rpe)
SELECT workout_id,
       set_number,
       ('00000000-0000-0000-0000-' || lpad((CASE WHEN r < 0.50 THEN 1
                                                 WHEN r < 0.98 THEN 2 + floor((r - 0.50) / 0.12)
                                                 ELSE 6 + floor((r - 0.98) / 0.0008)
                                            END)::int::text, 12, '0'))::uuid,
       3 + floor(random() * 10)::int,
       round((20 + random() * 120)::numeric / 2.5) * 2.5,
       round((6 + random() * 4)::numeric, 1)
FROM (SELECT w.id AS workout_id, k AS set_number, random() AS r
      FROM workouts w
      CROSS JOIN generate_series(1, 20) AS k
      WHERE w.workout_date < DATE '2015-01-01') AS draws;

-- Met à jour les statistiques dont le planificateur se sert pour choisir un plan.
ANALYZE;

SELECT (SELECT count(*) FROM exercises) AS exercices,
       (SELECT count(*) FROM workouts) AS seances,
       (SELECT count(*) FROM set_entries) AS series;
