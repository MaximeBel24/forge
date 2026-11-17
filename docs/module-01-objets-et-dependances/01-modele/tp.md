# TP, module 1, étape 1 : le modèle

> Cours associé : [cours.md](cours.md) · Sommaire du module : [README.md](../README.md)
> État : ✅ terminé

Tout le code va dans le package `com.maxime.forge`.

## Travail à faire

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

## Les tests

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

## Critères de validation
- [x] `mvn test` affiche `Tests run: 14`, `BUILD SUCCESS`
- [x] Aucun setter, et tous les attributs qui ne changent jamais sont `final`

## 🔨 Casse-le exprès
1. Dans `getSets()`, renvoie la liste interne. Quel test échoue ?
2. Ajoute un `setStatus(...)`, puis rouvre une séance terminée dans un test. Supprime-le ensuite.
3. Écris `set.reps = 10;` et lis l'erreur du compilateur.
4. Compare avec `equals` deux `SetEntry` identiques (avec le même `Exercise`), puis deux `Exercise` de même nom. Bonus : deux `SetEntry` identiques, mais avec deux `Exercise` différents de même nom.

## Commits
- `Corrige le motif *.iml du .gitignore`
- `Ajoute le modèle : exercices, séries et séances`
