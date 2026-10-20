# TP, module 2, étape 5 : `JdbcExerciseRepository`

> Cours associé : [cours.md](cours.md) · Sommaire du module : [README.md](../README.md)
> État : 🔄 en cours

**Objectif** : écrire une deuxième implémentation de `ExerciseRepository`, qui range et retrouve les exercices dans PostgreSQL au lieu d'une `HashMap`, et la prouver par des tests d'intégration. L'interface, elle, ne change pas.

Tout se passe sur la branche `module-02-postgresql-jdbc`. La base doit tourner (`docker compose up -d`). Toutes les nouvelles classes vont dans `com.maxime.forge`.

## Travail à faire

### 0. La base de test

Crée une seconde base, `forge_test`, sur le même serveur, puis applique-lui ton schéma :

```bash
docker compose exec db psql -U forge -d forge -c "CREATE DATABASE forge_test"
```

```bash
docker compose exec -T db psql -U forge -d forge_test < db/schema.sql
```

Vérifie avec `\l` dans psql : tu dois voir `forge` et `forge_test`.

### 1. `Exercise` sait se reconstituer

- Ajoute un constructeur **`Exercise(UUID id, String name, MuscleGroup muscleGroup)`**, qui refuse un `null` pour chacun des trois paramètres (`Objects.requireNonNull`).
- Le constructeur existant **délègue** au nouveau avec `this(…)`, en lui passant un `UUID.randomUUID()`.

Lance `mvn test` : les **21 tests** doivent toujours passer. Ton modèle accepte maintenant les deux façons de créer un exercice, sans rien casser.

### 2. `DataAccessException`

Une exception **non vérifiée** (elle hérite de `RuntimeException`), avec un constructeur `(String message, Throwable cause)`.

### 3. `ConnectionFactory`

| Élément | Rôle |
|---|---|
| constructeur `(String url, String user, String password)` | refuse les `null` |
| `static ConnectionFactory fromEnvironment(String database)` | construit l'URL avec ce nom de base, et lit `POSTGRES_USER` et `POSTGRES_PASSWORD` |
| `static ConnectionFactory fromEnvironment()` | idem, avec le nom de base lu dans `POSTGRES_DB` : il appelle simplement le précédent |
| `Connection open() throws SQLException` | ouvre une nouvelle connexion |

Déplace-y ta méthode `requiredEnv` de `JdbcDemo`.

### 4. `JdbcExerciseRepository`

Une classe qui implémente **`ExerciseRepository`**, et qui reçoit une `ConnectionFactory` par son constructeur (avec un `requireNonNull`).

| Méthode | Ce qu'elle fait |
|---|---|
| `save(Exercise)` | un *upsert* : insère l'exercice, ou le met à jour si son `id` existe déjà |
| `findById(UUID)` | renvoie l'exercice dans un `Optional`, ou `Optional.empty()` |
| `findAll()` | renvoie tous les exercices, **triés par nom** |
| `toExercise(ResultSet)` *(privée)* | transforme **une** ligne en **un** `Exercise`, avec le constructeur qui garde l'identifiant |

**Les règles :**
- chaque méthode ouvre **sa** connexion dans un `try-with-resources`,
- chaque `SQLException` est attrapée et ré-emballée dans une **`DataAccessException`**, avec un message qui dit ce que tu essayais de faire (et l'identifiant concerné, quand il y en a un), **et la cause**,
- l'enum s'écrit avec `.name()` et se lit avec `valueOf` (cours, section 5),
- les requêtes nomment leurs colonnes, et utilisent `?` pour chaque valeur.

### 5. Les tests d'intégration : `JdbcExerciseRepositoryTest`

**La mise en place :**
- un attribut `ConnectionFactory`, créé avec **`fromEnvironment("forge_test")`**. ⚠️ Jamais la base `forge` : les tests l'effaceraient,
- un attribut `JdbcExerciseRepository`, qui utilise cette fabrique,
- un **`@BeforeEach`** qui vide les tables avec `TRUNCATE set_entries, workout_sessions, exercises`.

**Les variables d'environnement** : configure le modèle JUnit d'IntelliJ (cours, section 7). Ou, dans Git Bash : `set -a; source .env; set +a`, puis `mvn test`.

| Test | Scénario | Attendu |
|---|---|---|
| `savesAndFindsById` | ranger un exercice, puis le chercher par son id | le même id, le même nom, le même groupe musculaire |
| `returnsEmptyForUnknownId` | chercher un id jamais rangé | `Optional.empty()` |
| `findsAllSortedByName` | ranger « Squat », **puis** « Développé couché » | les 2 exercices, dans l'ordre : Développé couché, puis Squat |
| `updatesExistingExercise` | ranger un exercice, puis un **autre objet** avec **le même id** et un nouveau nom | `findById` renvoie le nouveau nom, et `findAll` ne contient qu'**un** exercice |
| `refusesDuplicateName` | ranger deux exercices **différents** portant le même nom | une `DataAccessException` |

Chacun de ces tests est expliqué en détail, avec un exemple complet, dans le cours : section 7, « Quoi tester sur un repository, et pourquoi ».

**Bonus** pour `refusesDuplicateName` : vérifie que la cause est bien une `SQLException`, avec le code d'erreur **`23505`** (violation d'unicité). On l'obtient avec `getSQLState()`.

✅ `mvn test` doit afficher **`Tests run: 26`**.

## 🔨 Casse-le exprès

Remets tout en ordre après chaque expérience.

1. **Le mauvais constructeur** : dans `toExercise`, utilise l'ancien constructeur, sans id. Quels tests échouent, et que disent les messages ?
2. **Un simple `INSERT`** : retire le `ON CONFLICT … DO UPDATE` de ton `save`. Quel test échoue ? Dans la stack trace, trouve **ton** message, puis la ligne `Caused by:`. Quelle contrainte a refusé ?
3. **Sans nettoyage** : mets ton `TRUNCATE` en commentaire, puis lance les tests **deux fois** de suite. Que se passe-t-il au second lancement, et pourquoi ?
4. **La base arrêtée** : `docker compose stop`, puis lance les tests. Lis la stack trace complète d'un test en échec : ton message, puis la cause. Relance la base avec `docker compose start`.
5. **La cause oubliée** : dans un de tes `catch`, crée la `DataAccessException` **sans** passer `e`. Refais l'expérience 4. Qu'as-tu perdu ?

## Critères de validation
- [x] La base `forge_test` existe, avec les 3 tables
- [x] `Exercise` a deux constructeurs, et le premier délègue au second avec `this(…)`
- [x] `JdbcExerciseRepository` implémente `ExerciseRepository`, sans que l'interface ait changé
- [x] Chaque `SQLException` est ré-emballée dans une `DataAccessException`, avec un message explicite et la cause
- [x] Les tests n'utilisent **que** la base `forge_test`, et la vident avant chaque test
- [x] `mvn test` affiche **`Tests run: 26`**, `BUILD SUCCESS`
- [ ] Les 5 expériences du « casse-le exprès » sont faites, et le code est remis en ordre
- [ ] Les commits sont au format conventionnel, et poussés

## Commits proposés
- `feat(model): permet de reconstituer un exercice avec son identifiant`
- `feat(jdbc): ajoute JdbcExerciseRepository et la fabrique de connexions`
- `test(jdbc): teste JdbcExerciseRepository sur une base dédiée`
- `docs(module-02): valide l'étape 4 et ajoute le cours et le TP de l'étape 5`
