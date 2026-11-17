# TP, module 2, étape 6 : `JdbcSessionRepository`, séances, séries et transactions

> Cours associé : [cours.md](cours.md) · Sommaire du module : [README.md](../README.md)
> État : 🔄 en cours

**Objectif** : ranger et relire une séance **avec toutes ses séries**, dans une transaction : l'enregistrement réussit entièrement, ou pas du tout. À la fin de cette étape, les deux repositories de Forge auront leur version PostgreSQL.

Tout se passe sur la branche `module-02-postgresql-jdbc`. La base doit tourner (`docker compose up -d`). La base `forge_test` a déjà ses trois tables depuis l'étape 5.

## Travail à faire

### 1. `WorkoutSession` sait se reconstituer

Sur le modèle de la commande du cours (section 2) :

- Ajoute un constructeur **`WorkoutSession(UUID id, LocalDate date, SessionType type, SessionStatus status, List<SetEntry> sets)`** :
  - il refuse un `null` pour chacun des cinq paramètres,
  - il range **sa propre copie** de la liste des séries : `new ArrayList<>(…)`.
- L'attribut `sets` reste `final`, mais il n'est plus initialisé à sa déclaration : il reçoit sa valeur dans le constructeur.
- Le constructeur existant **délègue** au nouveau avec `this(…)` : un id aléatoire, le statut `IN_PROGRESS` et une liste vide (`List.of()`).

Lance `mvn test` : les **26 tests** doivent toujours passer.

### 2. `JdbcSessionRepository`

Une classe qui implémente **`SessionRepository`**, et qui reçoit une `ConnectionFactory` par son constructeur.

| Méthode | Ce qu'elle fait |
|---|---|
| `save(WorkoutSession)` | **dans une transaction** : *upsert* de la séance, puis remplacement de toutes ses séries |
| `findById(UUID)` | la séance **avec ses séries**, dans un `Optional` |
| `findAll()` | toutes les séances avec leurs séries, **la plus récente en premier** : `ORDER BY session_date DESC, id` |

**Les méthodes privées conseillées :**

| Méthode privée | Rôle |
|---|---|
| `upsertSession(Connection, WorkoutSession)` | l'*upsert* sur `workout_sessions` : la date, le type et le statut |
| `replaceSets(Connection, WorkoutSession)` | `DELETE` des séries de la séance, puis `INSERT` de chaque série, en *batch*. `set_number` vaut la position dans la liste **+ 1** |
| `toSession(Connection, ResultSet)` | une ligne de `workout_sessions` → une `WorkoutSession`, avec ses séries |
| `findSets(Connection, UUID sessionId)` | les séries de la séance, **dans l'ordre** (`ORDER BY set_number`), avec un `JOIN` sur `exercises` pour reconstituer chaque `Exercise` |

**Les règles :**
- **`save` utilise une seule connexion** pour toute la transaction : `setAutoCommit(false)`, puis `commit()`, et `rollback()` en cas de `SQLException` (cours, section 3). Les méthodes privées **reçoivent** cette connexion, elles n'en ouvrent jamais.
- **Une série ne range que l'`id` de son exercice.** Pour la relire, la jointure ramène aussi son nom et son groupe musculaire, avec des alias (`AS exercise_id`, `AS exercise_name`…), pour reconstituer l'`Exercise` avec son constructeur à trois paramètres.
- **La charge et le RPE** s'écrivent avec `setDouble` et se lisent avec `getDouble`.
- **Chaque `SQLException`** est traduite en `DataAccessException`, avec un message de contexte et la cause.

### 3. Les tests d'intégration : `JdbcSessionRepositoryTest`

**La mise en place :**
- une `ConnectionFactory` sur **`forge_test`**,
- **deux repositories** : un `JdbcExerciseRepository` et ton `JdbcSessionRepository`,
- **deux exercices en attributs** : le développé couché et le squat,
- un **`@BeforeEach`** qui vide les trois tables, **puis range les deux exercices** avec le `JdbcExerciseRepository`. Une série cite son exercice par une clé étrangère : il doit exister en base avant elle.

| Test | Scénario | Attendu |
|---|---|---|
| `savesAndFindsSessionWithItsSets` | une séance `PUSH` avec 80 × 8 @7, 85 × 6 @8 et 90 × 3 @9 | la même séance : id, date, type, statut `IN_PROGRESS`, et ses 3 séries **dans l'ordre**, avec le bon exercice, les bonnes reps et les bonnes charges |
| `restoresFinishedSession` | une série, puis `finish()`, puis `save` | le statut `FINISHED`, **et** sa série |
| `replacesSetsOnSave` | une séance avec 1 série, rangée ; une 2e série ajoutée ; rangée à nouveau | 2 séries, et **exactement 2 lignes** dans `set_entries` (aucun doublon) |
| `rollsBackWholeSaveWhenASetFails` | une séance avec 1 série, rangée ; puis une série sur un exercice **jamais rangé en base** ; rangée à nouveau | une `DataAccessException`, puis `findById` renvoie **toujours 1 série** |
| `findsAllMostRecentFirst` | deux séances à des dates différentes, la plus ancienne avec une série | la plus récente en premier, et chacune avec son nombre de séries |
| `returnsEmptyForUnknownId` | un id jamais rangé | `Optional.empty()` |

Pour `replacesSetsOnSave`, le nombre de lignes se compte directement en SQL, dans le test : `SELECT count(*) FROM set_entries`, puis `rows.getInt(1)`. `getInt(1)` lit la **1re colonne** du résultat, par sa position.

Le test `rollsBackWholeSaveWhenASetFails` est le plus important : c'est lui qui **prouve** que ta transaction fonctionne (cours, section 8).

✅ `mvn test` doit afficher **`Tests run: 32`**.

## 🔨 Casse-le exprès

Remets tout en ordre après chaque expérience.

1. **Sans transaction** : retire le `setAutoCommit(false)`, le `commit()` et le `rollback()` de ton `save`. Quel test échoue, avec quel message ? Qu'est devenue la série d'origine ?
2. **Le `commit` oublié** : remets la transaction, mais sans le `commit()`. Que deviennent tes enregistrements ?
3. **La liste non copiée** : dans le constructeur de reconstitution, écris `this.sets = sets` au lieu de la copie. Combien de tests échouent, et avec quelle exception ? Pourquoi ?
4. **Rejouer l'histoire** : dans le constructeur de reconstitution, ajoute les séries une par une avec `addSet`, **après** avoir fixé le statut. Quel test échoue, et pourquoi ?
5. **Compter les requêtes** : ajoute temporairement un `System.out.println("requête des séries")` dans `findSets`, puis lance `findsAllMostRecentFirst`. Combien de fois la ligne s'affiche-t-elle pour 2 séances ? Combien de requêtes ferait `findAll` pour 100 séances ?

## Critères de validation
- [ ] `WorkoutSession` a deux constructeurs, le premier délègue au second, et le second range sa propre copie des séries
- [ ] `JdbcSessionRepository` implémente `SessionRepository`, sans que l'interface ait changé
- [ ] `save` enregistre la séance et ses séries dans **une seule transaction**, sur **une seule connexion**
- [ ] Les séries sont relues **dans l'ordre**, avec leur exercice reconstitué par une jointure
- [ ] Le test d'annulation prouve qu'un enregistrement raté ne laisse aucune trace
- [ ] `mvn test` affiche **`Tests run: 32`**, `BUILD SUCCESS`
- [ ] Les 5 expériences du « casse-le exprès » sont faites, et le code est remis en ordre
- [ ] Les commits sont au format conventionnel, et poussés

## Commits proposés
- `feat(model): permet de reconstituer une séance avec son état et ses séries`
- `feat(jdbc): ajoute JdbcSessionRepository, avec une transaction par enregistrement`
- `test(jdbc): teste JdbcSessionRepository, y compris l'annulation d'une transaction`
- `docs(module-02): valide l'étape 5 et ajoute le cours et le TP de l'étape 6`
