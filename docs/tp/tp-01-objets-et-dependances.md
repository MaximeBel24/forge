# TP, module 1 : objets et dépendances

> **Objectif** : modéliser le cœur de Forge (exercices, séries, séances), faire travailler ces objets ensemble, puis découvrir par la pratique **pourquoi** on injecte les dépendances.
> **Cours associé** : [module-01-objets-et-dependances.md](../cours/module-01-objets-et-dependances.md)
> **État** : 🔄 étapes 1 à 3 terminées, étape 4 à venir

## Objectifs pédagogiques

À la fin de ce TP, tu sais :
- concevoir des objets qui protègent leurs propres règles (encapsulation),
- choisir entre une classe (une entité) et un `record` (une valeur),
- tester des règles métier : les refus, les bornes, les états,
- organiser le code en repositories, services et notifiers,
- expliquer, code à l'appui, le problème du couplage et sa solution : l'injection de dépendances.

## Les étapes

| Étape | Contenu | État |
|---|---|---|
| 1 | Le modèle | ✅ |
| 2 | Les services, version naïve | ✅ |
| 3 | L'injection de dépendances | ✅ |
| 4 | Casse-le exprès | ⏳ ajoutée à ton feu vert |

Tout le code va dans le package `com.maxime.forge`.

---

## Étape 1 : le modèle ✅

> Cours : partie A, sections 1 à 6

### Travail à faire

**Les enums**
- `MuscleGroup` : `CHEST`, `BACK`, `SHOULDERS`, `LEGS`, `ARMS`
- `SessionType` : `PUSH`, `PULL`, `LEGS`
- `SessionStatus` : `IN_PROGRESS`, `FINISHED`

**`Exercise`** (une entité, donc une classe)
- Attributs `final` : `id` (un `UUID` généré dans le constructeur), `name`, `muscleGroup`
- Constructeur `(String name, MuscleGroup muscleGroup)`, et les getters

**`SetEntry`** (une valeur, donc un `record`) : `exercise`, `reps` (`int`), `weightKg` (`double`), `rpe` (`double`)
- Dans le constructeur compact, lever une `IllegalArgumentException` si :
  - l'exercice est `null`,
  - `reps < 1`,
  - `weightKg < 0` (une charge de 0 correspond au poids du corps),
  - le RPE est en dehors de **[1 ; 10], bornes comprises**.
- Méthode `estimatedOneRepMax()` : réutilise `OneRepMax.estimate`.

**`WorkoutSession`** (une entité)
- Attributs : `id` (`UUID`), `date` (`LocalDate`), `type`, `status`, `sets` (la liste des séries). Tout est `final`, sauf `status`.
- Constructeur `(LocalDate date, SessionType type)` : la séance démarre en `IN_PROGRESS`, sans série.
- `addSet(SetEntry set)` :
  - `Objects.requireNonNull` si la série est `null`,
  - `IllegalStateException` si la séance est terminée.
- `finish()` : `IllegalStateException` si la séance est déjà terminée.
- `totalVolume()` : la somme de `reps × weightKg`.
- Les getters. `getSets()` renvoie `List.copyOf(sets)`.

### Les tests

**`SetEntryTest`**

| Test | Ce qu'on vérifie | Outil |
|---|---|---|
| `refusesZeroReps` | 0 répétition est refusé (toutes les autres valeurs sont valides) | `assertThrows` + message |
| `refusesRpeAboveTen` | un RPE de **10,5** est refusé | `assertThrows` + message |
| `acceptsRpeOfTen` | un RPE de 10 est accepté | `assertDoesNotThrow` |
| `computesEstimatedOneRepMax` | 80 kg × 8 donne 101,33 | `assertEquals` avec une marge |

**`WorkoutSessionTest`** (la séance, l'exercice et une série en attributs `final`)

| Test | Ce qu'on vérifie | Outil |
|---|---|---|
| `startsInProgressAndEmpty` | le statut initial est `IN_PROGRESS`, et la liste est vide | `assertAll` |
| `addsSet` | la série est ajoutée | `assertEquals(List.of(set), …)` |
| `refusesSetOnceFinished` | une série est refusée après `finish()`, et la liste reste vide | `assertThrows` + `assertTrue` |
| `refusesToFinishTwice` | `finish()` est refusé une 2e fois | `assertThrows` |
| `computesTotalVolume` | 80 × 8 + 85 × 6 + 90 × 3 = **1420** | `assertEquals` avec une marge |
| `returnedSetsCannotBeModified` | `getSets().add(...)` est refusé | `assertThrows(UnsupportedOperationException…)` |
| `refusesNullSet` | `addSet(null)` est refusé, et la liste reste vide | `assertThrows(NullPointerException…)` |

### Critères de validation
- [x] `mvn test` affiche `Tests run: 14`, `BUILD SUCCESS`
- [x] Aucun setter, et tous les attributs qui ne changent jamais sont `final`

### 🔨 Casse-le exprès
1. Dans `getSets()`, renvoie la liste interne. Quel test échoue ?
2. Ajoute un `setStatus(...)`, puis rouvre une séance terminée dans un test. Supprime-le ensuite.
3. Écris `set.reps = 10;` et lis l'erreur du compilateur.
4. Compare avec `equals` deux `SetEntry` identiques (avec le même `Exercise`), puis deux `Exercise` de même nom. Bonus : deux `SetEntry` identiques, mais avec deux `Exercise` différents de même nom.

### Commits
- `Corrige le motif *.iml du .gitignore`
- `Ajoute le modèle : exercices, séries et séances`

---

## Étape 2 : les services, version naïve ✅

> Cours : partie B, sections 7 à 10

### Travail à faire

**Le stockage** : `ExerciseRepository` et `SessionRepository` (de simples classes) stockent dans une `HashMap<UUID, …>`, avec :
- `save(...)`,
- `findById(UUID)`, qui renvoie un `Optional`,
- `findAll()`, qui renvoie une copie.

**L'annonce** : `RecordNotifier.notifyRecord(Exercise exercise, double estimatedOneRepMax)` affiche :

```
Nouveau record sur Développé couché : 1RM estimé 101,3 kg
```

**`ExerciseService`**
- `createExercise(String name, MuscleGroup muscleGroup)` : créer, ranger, renvoyer.

**`WorkoutService`**
- `startSession(LocalDate date, SessionType type)` : créer, ranger, renvoyer.
- `logSet(UUID sessionId, UUID exerciseId, int reps, double weightKg, double rpe)` :
  1. récupérer la séance, sinon lever « Séance introuvable » (méthode privée `findSessionOrThrow`),
  2. récupérer l'exercice, sinon lever « Exercice introuvable »,
  3. créer la `SetEntry`,
  4. calculer le meilleur 1RM estimé existant pour cet exercice, toutes séances confondues, **avant** l'ajout (méthode privée `findBestOneRepMax`, qui compare les exercices **par `id`, avec `equals`**),
  5. ajouter la série, puis ranger la séance,
  6. si le 1RM estimé de la série dépasse ce meilleur, notifier. La première série d'un exercice est un record.
- `finishSession(UUID sessionId)` : récupérer, terminer, ranger.

⚠️ **La règle de l'étape** : chaque service fabrique **lui-même** ses dépendances, avec `new` dans ses attributs.

**`Main`** : le scénario
1. Créer « Développé couché » (`CHEST`) et « Squat » (`LEGS`) avec `ExerciseService`.
2. Démarrer une séance `PUSH` aujourd'hui avec `WorkoutService`.
3. Enregistrer 80 kg × 8 @7, 85 kg × 6 @8 et 90 kg × 3 @9 au développé couché.
4. Terminer la séance, puis tenter une 4e série **via le service**, dans un `try / catch (IllegalStateException e)` qui affiche `e.getMessage()`.

### Constats (sans réparer)
- [x] **Le scénario plante avec « Exercice introuvable ».** Il y a deux `ExerciseRepository`, donc deux maps séparées.
- [x] **Le test « pas de notification » est impossible.** Le notifier ne peut pas être remplacé, et l'exercice ne peut pas être rangé dans le repository du service.
- [x] **Passer à une base de données obligerait à modifier** les repositories **et** chaque service qui les fabrique.

Le test impossible est marqué `@Disabled("Impossible tant que le notifier n'est pas remplaçable : étape 3")`.

### Commit
- `Ajoute les services (version naïve : chaque service crée ses dépendances)`

---

## Étape 3 : l'injection de dépendances ✅

> Cours : partie C, sections 11 à 15

### Travail à faire

**1. Les interfaces**

| Interface (le contrat) | Implémentation |
|---|---|
| `ExerciseRepository` | `InMemoryExerciseRepository` |
| `SessionRepository` | `InMemorySessionRepository` |
| `RecordNotifier` | `ConsoleRecordNotifier` |

La méthode : renommer la classe existante (`Shift+F6`), écrire l'interface avec le nom libéré, puis ajouter `implements` et `@Override`.

**2. Les services reçoivent leurs dépendances**
- `ExerciseService(ExerciseRepository exerciseRepository)`
- `WorkoutService(SessionRepository sessionRepository, ExerciseRepository exerciseRepository, RecordNotifier recordNotifier)`
- Les attributs sont `final`, et typés avec les **interfaces**. Il n'y a plus aucun `new` de repository ou de notifier dans les services.

**3. `Main` devient le point d'assemblage**

Une seule instance de chaque dépendance, partagée par les services. Le scénario est inchangé.

**4. Les tests de `WorkoutService`**

- Dans `src/test/java`, crée **`FakeRecordNotifier`**. Il note chaque 1RM annoncé dans une liste, au lieu de l'afficher.
- Dans **`WorkoutServiceTest`** :
  - les attributs : les repositories en mémoire, le fake (déclaré avec le type **`FakeRecordNotifier`**) et le service assemblé avec eux,
  - un `@BeforeEach` qui range l'exercice (ou les exercices) dans le repository et démarre une séance,
  - retire le `@Disabled`.

| Test | Scénario | Attendu |
|---|---|---|
| `firstSetOfAnExerciseIsARecord` | une première série | 1 notification |
| `worseThanRecordDoesNotTriggerNotification` | 85 × 6 (102 kg), puis 80 × 5 (93,3 kg) | 1 seule notification au total |
| `betterSetTriggersNewRecord` | 80 × 8 (101,3 kg), puis 85 × 6 (102 kg) | 2 notifications |
| `recordsAreTrackedPerExercise` | développé couché 100 × 5 (116,7 kg), puis squat 60 × 5 (70 kg) | 2 notifications : la 1re série de squat est un record |
| `refusesUnknownExercise` | un `exerciseId` jamais rangé | `IllegalArgumentException` |

⚠️ Pour compter les notifications, utilise `.size()`. Pour vérifier une valeur : `assertEquals(attendu, liste.get(i), 0.01)`. Ne compare jamais une `List<Double>` à `List.of(...)`.

### Critères de validation
- [x] Les interfaces et leurs implémentations sont en place, avec `@Override`
- [x] Les services reçoivent leurs dépendances par le constructeur
- [x] `Main` affiche exactement :
  ```
  Nouveau record sur Développé couché : 1RM estimé 101,3 kg
  Nouveau record sur Développé couché : 1RM estimé 102,0 kg
  La séance est terminée, impossible d'ajouter une série
  ```
- [x] `FakeRecordNotifier` note chaque annonce
- [x] Les 5 tests de `WorkoutServiceTest` sont écrits et passent
- [x] `mvn test` affiche **`Tests run: 19`**, `BUILD SUCCESS`, et **aucun `Skipped`**
- [x] Aucun `new` de repository ou de notifier en dehors de `Main` et des tests

### Pour finir

Compare avec la version naïve, pour voir ce que l'injection de dépendances a changé :

```bash
git diff HEAD --stat
```

```bash
git diff HEAD -- src/main/java/com/maxime/forge/WorkoutService.java
```

Commit proposé : `Injecte les dépendances par constructeur (interfaces et point d'assemblage)`

---

## Annexe : les valeurs de référence

| Série | 1RM estimé (Epley) | Volume (reps × charge) |
|---|---|---|
| 80 kg × 8 | 101,33 kg | 640 kg |
| 85 kg × 6 | 102,00 kg | 510 kg |
| 90 kg × 3 | 99,00 kg | 270 kg |
| 80 kg × 5 | 93,33 kg | 400 kg |
| 100 kg × 5 | 116,67 kg | 500 kg |
| 60 kg × 5 | 70,00 kg | 300 kg |

La formule d'Epley : `charge × (1 + reps / 30)`. Pour 1 seule répétition, on renvoie la charge telle quelle.
