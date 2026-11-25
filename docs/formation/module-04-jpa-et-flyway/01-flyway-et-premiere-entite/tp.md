# TP, module 4, étape 1 : Flyway et la première entité JPA

> Cours associé : [cours.md](cours.md) · Sommaire du module : [README.md](../README.md)
> État : ✅ terminé

**Objectif** : confier l'évolution du schéma à Flyway, puis passer les exercices à JPA. À la fin, `JdbcExerciseRepository` n'existe plus : tu déclares une interface, et Spring Data écrit le reste.

La base doit tourner (`docker compose up -d`).

## Travail à faire

### 0. La branche du module

À faire **en premier** : les supports de cette étape sont déjà dans ton dossier, et ils suivront la nouvelle branche.

```bash
git switch -c module-04-jpa-et-flyway
```

```bash
git push -u origin module-04-jpa-et-flyway
```

Profites-en pour supprimer la ligne qui ne contient qu'un `;` dans le constructeur de `WorkoutService`.

### 1. Les dépendances

Dans le `pom.xml`, **remplace** `spring-boot-starter-jdbc` par ces trois dépendances, sans version :

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-data-jpa</artifactId>
</dependency>
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-flyway</artifactId>
</dependency>
<dependency>
    <groupId>org.flywaydb</groupId>
    <artifactId>flyway-database-postgresql</artifactId>
</dependency>
```

Recharge Maven (`Ctrl+Shift+O`).

### 2. La configuration

Dans `application.yml`, ajoute sous `spring:`, au même niveau que `datasource:` :

```yaml
  jpa:
    hibernate:
      ddl-auto: validate
  flyway:
    baseline-on-migrate: true
```

Dans `application-demo.yml`, ajoute à la fin, pour voir le SQL généré :

```yaml
logging:
  level:
    org.hibernate.SQL: debug
```

### 3. Les migrations

Dans **`src/main/resources/db/migration/`** :

1. **`V1__create_schema.sql`** : le contenu de `db/schema.sql`, **sans les trois `DROP TABLE`**.
2. **`V2__refuse_blank_exercise_names.sql`** : une contrainte `CHECK` nommée `exercises_name_not_blank` sur la table `exercises`, qui refuse un nom vide ou composé d'espaces. Utilise `ALTER TABLE … ADD CONSTRAINT`, et la fonction `btrim(name)`, qui retire les espaces au début et à la fin.

Puis **supprime `db/schema.sql`** : Flyway le remplace. Garde `db/seed.sql` et `db/queries.sql`.

### 4. `Exercise` devient une entité

Sur le modèle de `Book` (cours, section 3) :
- `@Entity`, et `@Table(name = "exercises")`,
- `@Id` sur l'identifiant,
- `@Enumerated(EnumType.STRING)` sur le groupe musculaire,
- les attributs ne sont plus `final`,
- un constructeur **`protected`** sans paramètre.

Les deux constructeurs publics et leurs `requireNonNull` ne changent pas.

### 5. `ExerciseRepository` devient une interface Spring Data

1. **`ExerciseRepository`** hérite de `Repository<Exercise, UUID>` (cours, section 4), et déclare :

   | Méthode | Rôle |
   |---|---|
   | `Exercise save(Exercise exercise)` | enregistre ou remplace |
   | `Optional<Exercise> findById(UUID exerciseId)` | cherche par identifiant |
   | `Optional<Exercise> findByName(String name)` | cherche par nom |
   | `List<Exercise> findAllByOrderByNameAsc()` | tous les exercices, triés par nom |

2. **Supprime `JdbcExerciseRepository`.**
3. **`ExerciseService`** :
   - `createExercise` renvoie **ce que renvoie `save`** (cours, section 5),
   - `listExercises` utilise `findAllByOrderByNameAsc()`,
   - ajoute `Optional<Exercise> findByName(String name)`.
4. **`InMemoryExerciseRepository`** (dans les tests) implémente le nouveau contrat : `save` renvoie l'exercice, `findByName` cherche dans la map, et `findAllByOrderByNameAsc` trie par nom.
5. **`DemoScenario`** : remplace ta recherche avec `stream().filter(…).findFirst()` par `exerciseService.findByName("Développé couché")`.

### 6. Les tests

> ✅ **Les trois nouveaux tests ont été écrits pour toi.** À partir de maintenant, les tests sont fournis : ton travail consiste à les **lancer** avec `./mvnw clean test`, et à les garder au vert. Ce qui suit décrit ce qu'ils vérifient.

Renomme **`JdbcExerciseRepositoryTest`** en **`ExerciseRepositoryTest`** (`Shift+F6`). ⚠️ **Garde `@ActiveProfiles("test")` et le garde-fou `forge_test`.**

**À adapter :**
- `findsAllSortedByName` et `updatesExistingExercise` utilisent `findAllByOrderByNameAsc()`,
- `refusesDuplicateName` attend une **`DataIntegrityViolationException`**, et lit la cause avec **`getMostSpecificCause()`** (cours, section 7).

**À ajouter :**

| Test | Scénario | Attendu |
|---|---|---|
| `findsByName` | ranger « Squat » | `findByName("Squat")` le trouve, et `findByName("Inconnu")` renvoie une boîte vide |
| `refusesBlankName` | ranger un exercice nommé `"   "` | une `DataIntegrityViolationException`, avec le code **`23514`** (violation d'un `CHECK`) |
| `appliesAllMigrations` | compter dans `flyway_schema_history` les lignes où `version = '2' AND success` | `1` |

Ces trois tests sont expliqués pas à pas, sur la bibliothèque, dans le cours (section 8).

✅ `./mvnw clean test` doit afficher **`Tests run: 32`**.

### 7. Vérifier

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=demo
```

**Attendu** : au premier lancement sur ta base `forge`, Flyway pose la version 1, applique la V2, puis le scénario s'exécute avec le SQL généré par Hibernate.

```
Successfully baselined schema with version: 1
Migrating schema "public" to version "2 - refuse blank exercise names"
Successfully applied 1 migration to schema "public", now at version v2
Started ForgeApplication in … seconds
select e1_0.id,e1_0.muscle_group,e1_0.name from exercises e1_0 order by e1_0.name
Exercices en base : [Développé couché, Squat]
select e1_0.id,e1_0.muscle_group,e1_0.name from exercises e1_0 where e1_0.name=?
…
*** RECORD *** Développé couché : 101,3 kg
*** RECORD *** Développé couché : 102,0 kg
La séance est terminée, impossible d'ajouter une série
```

Regarde ensuite le carnet d'entretien de ta base :

```bash
docker compose exec db psql -U forge -d forge -c "SELECT installed_rank, version, description, type, success FROM flyway_schema_history ORDER BY installed_rank"
```

## 🔨 Casse-le exprès

1. **Réécrire l'histoire** : modifie une lettre du SQL de `V2__refuse_blank_exercise_names.sql`, puis lance l'application. Que dit Flyway ? Annule ta modification avec `git restore`, ou à la main si le fichier n'est pas encore commité.
2. **L'enum sans `STRING`** : retire `@Enumerated(EnumType.STRING)` de `Exercise`, puis lance l'application. Quel type de colonne Hibernate attendait-il, et pourquoi ? Remets l'annotation.

## Critères de validation
- [x] Le travail est sur la branche `module-04-jpa-et-flyway`, poussée sur GitHub
- [x] Le schéma est dans `db/migration` (V1 et V2), et `db/schema.sql` est supprimé
- [x] `ddl-auto` vaut `validate`
- [x] `Exercise` est une entité, sans setter, avec un constructeur `protected` sans paramètre
- [x] `ExerciseRepository` est une interface Spring Data, et `JdbcExerciseRepository` est supprimé
- [x] `flyway_schema_history` contient la version 1 (*baseline*) et la version 2 dans `forge`
- [x] `./mvnw clean test` affiche **`Tests run: 32`**, `BUILD SUCCESS`
- [x] Les 2 expériences du « casse-le exprès » sont faites, et le code est remis en ordre
- [x] Les commits sont au format conventionnel, et poussés

## Commits proposés
- `feat(db): versionne le schéma avec Flyway`
- `feat(exercise): passe les exercices à JPA et Spring Data`
- `docs(module-04): ajoute le cours et le TP de l'étape 1`
