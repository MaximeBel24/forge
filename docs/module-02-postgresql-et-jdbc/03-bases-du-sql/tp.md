# TP, module 2, étape 3 : les bases du SQL

> Cours associé : [cours.md](cours.md) · Sommaire du module : [README.md](../README.md)
> État : 🔄 en cours

**Objectif** : créer les trois tables de Forge, y ranger la séance du module 1, puis retrouver par des requêtes ce que ton code Java calculait : le volume et le meilleur 1RM.

Tout se passe sur la branche `module-02-postgresql-jdbc`. La base doit tourner (`docker compose up -d`).

Les fichiers SQL vont dans un nouveau dossier **`db/`**, à la racine du projet. Pour exécuter un fichier :

```bash
docker compose exec -T db psql -U forge -d forge < db/schema.sql
```

## Travail à faire

### 1. Le schéma : `db/schema.sql`

Écris les trois `CREATE TABLE`, à partir de ces spécifications.

**Table `exercises`**

| Colonne | Type | Règles |
|---|---|---|
| `id` | `uuid` | clé primaire |
| `name` | `text` | obligatoire, unique |
| `muscle_group` | `text` | obligatoire, parmi `CHEST`, `BACK`, `SHOULDERS`, `LEGS`, `ARMS` |

**Table `workout_sessions`**

| Colonne | Type | Règles |
|---|---|---|
| `id` | `uuid` | clé primaire |
| `session_date` | `date` | obligatoire |
| `session_type` | `text` | obligatoire, parmi `PUSH`, `PULL`, `LEGS` |
| `status` | `text` | obligatoire, parmi `IN_PROGRESS`, `FINISHED` |

**Table `set_entries`**

| Colonne | Type | Règles |
|---|---|---|
| `session_id` | `uuid` | obligatoire, référence une séance. Les séries **disparaissent avec leur séance**. |
| `set_number` | `integer` | obligatoire, ≥ 1 : le rang de la série dans la séance (1, 2, 3…) |
| `exercise_id` | `uuid` | obligatoire, référence un exercice. On **ne peut pas supprimer** un exercice utilisé par une série. |
| `reps` | `integer` | obligatoire, ≥ 1 |
| `weight_kg` | `numeric(6,2)` | obligatoire, ≥ 0 |
| `rpe` | `numeric(3,1)` | obligatoire, entre 1 et 10 |
| | | **clé primaire composée** : (`session_id`, `set_number`) |

Une série n'a pas d'`id` : comme en Java, où `SetEntry` est un `record`, elle n'a pas d'identité propre. Elle se reconnaît à **sa séance et à son rang**.

**Le script doit pouvoir être relancé** : commence-le par trois `DROP TABLE IF EXISTS`, dans le bon ordre.

Exécute-le **deux fois de suite**, puis vérifie dans psql avec `\dt` et `\d set_entries`.

### 2. Les données : `db/seed.sql`

Insère la séance du module 1 :
- deux exercices : « Développé couché » (`CHEST`) et « Squat » (`LEGS`),
- une séance `PUSH`, à la date du jour (`CURRENT_DATE`), au statut `IN_PROGRESS`,
- trois séries de développé couché, numérotées 1, 2 et 3 : 80 kg × 8 @7, 85 kg × 6 @8 et 90 kg × 3 @9.

💡 Pour que les séries puissent faire référence aux exercices et à la séance, donne-leur des identifiants **fixes et faciles à reconnaître**, par exemple `'11111111-1111-1111-1111-111111111111'`.

### 3. Les requêtes : `db/queries.sql`

Écris une requête par question, précédée d'un commentaire `-- a.`, `-- b.`…

| | Question | Résultat attendu |
|---|---|---|
| a | Tous les exercices, triés par nom | 2 lignes |
| b | Les exercices du groupe `CHEST` | Développé couché |
| c | Les séries de la séance, dans l'ordre, avec le **nom** de l'exercice (pas son `id`) | 3 lignes |
| d | Le volume total de la séance : la somme de `reps × weight_kg` | **1420.00** |
| e | Le meilleur 1RM estimé **par exercice**, arrondi à 2 décimales. Formule d'Epley, et pour 1 répétition, la charge telle quelle. | Développé couché : **102.00** |
| f | Les exercices qui n'ont encore **aucune** série | Squat |

La requête **e** est ton `findBestOneRepMax`, écrit en SQL. Les requêtes **d** et **e** remplacent des boucles Java par une seule instruction.

Ensuite, directement dans psql :
- **g.** passe la séance au statut `FINISHED` avec un `UPDATE`, puis vérifie avec un `SELECT`.

## 🔨 Casse-le exprès

Dans psql, tente chacune de ces opérations et **lis le message** de PostgreSQL : il nomme la contrainte qui a refusé.

1. Insère une 4e série avec **0 répétition**.
2. Insère une 4e série avec un `exercise_id` **qui n'existe pas**.
3. Insère un deuxième exercice nommé **« Squat »**.
4. Supprime l'exercice **« Développé couché »**.
5. Lance `SELECT * FROM exercises WHERE name = "Squat";`, avec des guillemets doubles.
6. Dans ta requête **e**, remplace `30.0` par `30`. Quel résultat obtiens-tu, et pourquoi ?
7. Supprime **la séance**, puis compte les lignes de `set_entries`. Où sont passées les séries ?

Pour finir, relance `schema.sql` puis `seed.sql` pour retrouver une base propre.

## Critères de validation
- [x] `db/schema.sql` s'exécute deux fois de suite sans erreur, et `\dt` affiche les 3 tables
- [x] `db/seed.sql` insère 2 exercices, 1 séance et 3 séries
- [x] Les requêtes a à f donnent les résultats attendus : 1420.00 pour d, 102.00 pour e, Squat pour f
- [x] Les opérations 1 à 4 du « casse-le exprès » sont **refusées par la base**
- [x] La base est remise au propre : `schema.sql`, puis `seed.sql`
- [ ] Le commit est au format conventionnel, et poussé

## Commits proposés
- `feat(db): ajoute le schéma, le jeu de données et les requêtes de Forge` : le dossier `db/`
- `docs(module-02): ajoute le cours et le TP de l'étape 3` : les supports de cette étape
