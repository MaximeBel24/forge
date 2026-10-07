# TP, module 1, étape 2 : les services, version naïve

> Cours associé : [cours.md](cours.md) · Sommaire du module : [README.md](../README.md)
> État : ✅ terminé

## Travail à faire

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

## Constats (sans réparer)
- [x] **Le scénario plante avec « Exercice introuvable ».** Il y a deux `ExerciseRepository`, donc deux maps séparées.
- [x] **Le test « pas de notification » est impossible.** Le notifier ne peut pas être remplacé, et l'exercice ne peut pas être rangé dans le repository du service.
- [x] **Passer à une base de données obligerait à modifier** les repositories **et** chaque service qui les fabrique.

Le test impossible est marqué `@Disabled("Impossible tant que le notifier n'est pas remplaçable : étape 3")`.

## Commit
- `Ajoute les services (version naïve : chaque service crée ses dépendances)`
