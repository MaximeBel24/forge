# TP, module 1, étape 3 : l'injection de dépendances

> Cours associé : [cours.md](cours.md) · Sommaire du module : [README.md](../README.md)
> Valeurs de référence (1RM, volumes) : [annexe du module](../README.md#annexe--les-valeurs-de-référence)
> État : ✅ terminé

## Travail à faire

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

## Critères de validation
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

## Pour finir

Compare avec la version naïve, pour voir ce que l'injection de dépendances a changé :

```bash
git diff HEAD --stat
```

```bash
git diff HEAD -- src/main/java/com/maxime/forge/WorkoutService.java
```

Commit proposé : `Injecte les dépendances par constructeur (interfaces et point d'assemblage)`
