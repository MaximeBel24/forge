-- a. Tous les exercices, triés par nom
SELECT *
FROM exercises
ORDER BY name;

-- b. Les exercices du groupe CHEST
SELECT *
FROM exercises
WHERE muscle_group = 'CHEST';

-- c. Les séries de la séance, dans l'ordre, avec le nom de l'exercice (pas son id)
SELECT s.set_number, e.name, s.reps, s.weight_kg, s.rpe
FROM set_entries s
         JOIN exercises e ON e.id = s.exercise_id
WHERE s.session_id = 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa'
ORDER BY s.set_number;

-- d. Le volume total de la séance : la somme de reps × weight_kg

SELECT SUM(reps * weight_kg) AS session_total_volume
FROM set_entries
WHERE session_id = 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa';

-- e. Le meilleur 1RM estimé par exercice, arrondi à 2 décimales. Formule d'Epley, et pour 1 répétition, la charge telle quelle

SELECT e.name,
       ROUND(MAX(CASE WHEN s.reps = 1 THEN s.weight_kg ELSE s.weight_kg * (1 + s.reps / 30.0) END), 2) AS one_rep_max
FROM set_entries s
         JOIN exercises e ON e.id = s.exercise_id
GROUP BY e.name;

-- f. Les exercices qui n'ont encore aucune série

SELECT e.name
FROM exercises e
         LEFT JOIN set_entries s ON s.exercise_id = e.id
WHERE s.exercise_id IS NULL;

-- g.
UPDATE workout_sessions
SET status = 'FINISHED'
WHERE id = 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa';

SELECT *
FROM workout_sessions;