# TP, module 4, étape 2 : l'agrégat séance et les transactions

> Cours associé : [cours.md](cours.md) · Sommaire du module : [README.md](../README.md)
> État : ✅ terminé

**Objectif** : ranger les séances et leurs séries dans PostgreSQL. À la fin, `InMemorySessionRepository` ne sert plus qu'aux tests unitaires, et chaque opération de `WorkoutService` est une transaction : tout ou rien.

La base doit tourner (`docker compose up -d`). **Ni dépendance ni migration** cette fois : ton schéma du module 2 avait déjà prévu les séries. C'est le mapping Java qui s'adapte au schéma.

> ✅ **Les tests de l'étape sont déjà dans ton dossier** (section 7). Ils ne compilent qu'une fois la section 2 terminée : c'est normal.

## Travail à faire

### 1. Le faux repository retourne dans les tests

`InMemorySessionRepository` a été réécrit pour toi dans **`src/test/java/com/maxime/forge/workout/`** : sans `@Repository`, et son `save` renvoie la séance.

**Supprime celui de `src/main`.** Ses deux versions ne peuvent pas coexister.

### 2. `SessionRepository` devient une interface Spring Data

Comme `ExerciseRepository` à l'étape 1, elle hérite de `Repository<WorkoutSession, UUID>` :

| Méthode | Rôle |
|---|---|
| `WorkoutSession save(WorkoutSession session)` | enregistre la séance **et ses séries**, et renvoie la séance gérée |
| `Optional<WorkoutSession> findById(UUID sessionId)` | cherche par identifiant |
| `List<WorkoutSession> findAll()` | toutes les séances |

### 3. `SetEntry` devient une valeur `@Embeddable`

Sur le modèle d'`OrderLine` (cours, section 4) :
- `@Embeddable` sur le `record`,
- l'exercice : `@ManyToOne`, et `@JoinColumn` vers la colonne `exercise_id`,
- `weightKg` et `rpe` : `@Column(columnDefinition = …)`, avec le **vrai type** de leurs colonnes. Va le lire dans `V1__create_schema.sql`.

Le constructeur compact et `estimatedOneRepMax()` ne changent pas.

### 4. `WorkoutSession` devient une entité

Sur le modèle d'`Order` (cours, sections 3 et 4) :
- `@Entity`, `@Table(name = "workout_sessions")`, et `@Id` sur l'identifiant,
- `date` et `type` : leurs colonnes s'appellent `session_date` et `session_type`, donc `@Column`,
- les deux enums en `EnumType.STRING`,
- `sets` : `@ElementCollection`, `@CollectionTable` (table `set_entries`, colonne de jointure `session_id`), `@OrderColumn` (`set_number`), et `@ListIndexBase(1)`,
- les attributs ne sont plus `final`, et `sets` garde son `= new ArrayList<>()`,
- un constructeur `protected` sans paramètre.

Le constructeur public, `addSet`, `finish`, `totalVolume` et les getters ne changent pas.

### 5. `WorkoutService` devient transactionnel

- `@Transactional` sur la classe. ⚠️ **L'import est `org.springframework.transaction.annotation.Transactional`** (cours, section 7).
- `startSession` renvoie **ce que renvoie `save`**, comme `createExercise` à l'étape 1.

Le reste ne change pas. **Garde le `sessionRepository.save(session)` de `logSet` et de `finishSession`** : le cours (section 6) explique pourquoi il ne sert à rien ici, et pourquoi on le garde quand même.

### 6. Le scénario de démo

Dans `DemoScenario`, la **troisième série** passe à **95 kg** (toujours 3 répétitions, RPE 9). La quatrième, celle qui est refusée, ne change pas. Tu verras pourquoi à la section 8.

### 7. Les tests

> ✅ **Écrits pour toi.** Ton rôle : les lancer, et les garder au vert.

| Classe | Test | Ce qu'il prouve |
|---|---|---|
| `SessionRepositoryTest` | `savesAndFindsSessionWithItsSets` | une séance relue depuis la base retrouve sa date, son type, son statut et ses séries, y compris 102,5 kg et RPE 8,5 |
| | `numbersSetsFromOne` | les séries sont numérotées 1, 2, 3 dans `set_number` |
| | `keepsFinishedStatus` | le statut `FINISHED` est bien rangé |
| | `returnsEmptyForUnknownId` | un identifiant inconnu donne une boîte vide |
| `WorkoutServiceIntegrationTest` | `persistsLoggedSets` | deux séries notées par le service sont en base, dans l'ordre |
| | `persistsFinishedSession` | une séance terminée vaut `FINISHED` en base, et la série refusée n'y est pas |
| `WorkoutServiceRollbackTest` | `rollsBackWhenNotificationFails` | si la notification échoue après l'ajout, la série n'est pas en base |

`WorkoutServiceTest` ne change pas : il tourne toujours avec les faux repositories, sans base ni Spring. Les techniques de ces tests (`flushAndClear`, `@TestBean`…) sont expliquées dans le cours, section 9.

✅ `./mvnw clean test` doit afficher **`Tests run: 39`**.

### 8. Vérifier

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=demo
```

**Attendu** (SQL abrégé) :

```
Exercices en base : [Développé couché, Squat]
select … from workout_sessions ws1_0 where ws1_0.id=?
insert into workout_sessions (session_date,status,session_type,id) values (?,?,?,?)
…
insert into set_entries (session_id,set_number,exercise_id,reps,weight_kg,rpe) values (?,?,?,?,?,?)
…
*** RECORD *** Développé couché : 104,5 kg
insert into set_entries (session_id,set_number,exercise_id,reps,weight_kg,rpe) values (?,?,?,?,?,?)
select … from workout_sessions ws1_0 where ws1_0.id=?
update workout_sessions set session_date=?,status=?,session_type=? where id=?
…
La séance est terminée, impossible d'ajouter une série
```

**Un seul record, cette fois.** Le meilleur 1RM se calcule maintenant sur **toutes les séances en base**, y compris celle du seed (85 kg × 6 = 102,0 kg). 80 × 8 (101,3 kg) et 85 × 6 (102,0 kg) ne la battent pas. 95 × 3 (104,5 kg), si.

**Relance la même commande** : plus aucun record. Les 104,5 kg sont en base. Jusqu'à l'étape 1, la séance disparaissait à l'arrêt du programme. Maintenant, elle reste.

Regarde ce que contient ta base :

```bash
docker compose exec db psql -U forge -d forge -c "SELECT ws.session_type, ws.status, count(se.set_number) AS series, max(se.weight_kg) AS max_kg FROM workout_sessions ws LEFT JOIN set_entries se ON se.session_id = ws.id GROUP BY ws.id ORDER BY ws.status DESC"
```

```
 session_type |   status    | series | max_kg
--------------+-------------+--------+--------
 PUSH         | IN_PROGRESS |      3 |  90.00
 PUSH         | FINISHED    |      3 |  95.00
 PUSH         | FINISHED    |      3 |  95.00
(3 rows)
```

**Observe le SQL du second lancement** : à chaque série notée, Hibernate relit les séries de **toutes** les séances, avec une requête par séance. C'est le problème N+1 (cours, section 8), et le sujet de l'étape 3.

## 🔨 Casse-le exprès

1. **Le livreur est parti** : retire `@Transactional` de `WorkoutService`, puis lance `./mvnw clean test`. Quels tests échouent, et avec quelle exception ? Dans la pile d'appels, quelle ligne de ton code ouvre le carton ? Pourquoi n'y a-t-il plus de session à ce moment-là ? (cours, sections 5 et 7). Remets l'annotation.
2. **L'enregistrement invisible** : retire la ligne `sessionRepository.save(session);` de `logSet`, puis relance les tests. Ils restent verts : qui a écrit la série en base ? (cours, section 6). Remets la ligne.

## Critères de validation
- [x] `InMemorySessionRepository` n'existe plus dans `src/main`
- [x] `SessionRepository` est une interface Spring Data
- [x] `WorkoutSession` est une entité, `SetEntry` une valeur `@Embeddable`, toujours sans setter
- [x] `WorkoutService` est `@Transactional` (l'import de Spring), et `startSession` renvoie ce que renvoie `save`
- [x] `./mvnw clean test` affiche **`Tests run: 39`**, `BUILD SUCCESS`
- [x] La démo, lancée deux fois, affiche un record au premier lancement et aucun au second. La base contient 3 séances
- [x] Les 2 expériences du « casse-le exprès » sont faites, et le code est remis en ordre
- [x] Les commits sont au format conventionnel, et poussés

## Commits proposés
- `feat(workout): range les séances et leurs séries en base avec JPA`
- `docs(module-04): ajoute le cours et le TP de l'étape 2`
