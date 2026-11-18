# TP, module 3, étape 2 : le conteneur IoC

> Cours associé : [cours.md](cours.md) · Sommaire du module : [README.md](../README.md)
> État : 🔄 en cours

**Objectif** : confier les services, les repositories et les notifiers de Forge au conteneur Spring, puis rejouer le scénario de ton ancien `Main` au démarrage. Le conteneur devient ton point d'assemblage : plus aucun `new` de service ou de repository dans le code de l'application.

L'étape avance **par erreurs successives** : tu ajoutes une pièce, tu lances l'application, et Spring te dit ce qui manque. Lis chaque rapport `APPLICATION FAILED TO START` en entier : c'est lui qui te guide.

**Pour lancer l'application**, la base doit tourner (`docker compose up -d`). Une fois le point 2 terminé, Spring lit lui-même le fichier `.env` : plus aucune variable à définir, ni dans le terminal, ni dans IntelliJ.

```bash
./mvnw spring-boot:run
```

## Travail à faire

### 0. Le reste de l'étape 1

`WorkoutService` est resté dans le package de base. Déplace-le dans `workout` (`F6`). Profites-en pour supprimer la ligne qui ne contient qu'un `;`, dans son constructeur. Puis :

```bash
./mvnw clean test
```

Le package de base ne doit plus contenir que `ForgeApplication`.

### 1. Les services

Annote `ExerciseService` et `WorkoutService` avec `@Service`, puis lance l'application.

**Attendu** : l'application refuse de démarrer. Lis le rapport : quel bean manque, et qui le demande ?

### 2. Les repositories

- **`JdbcExerciseRepository`** : annote-le avec `@Repository`.
- **`ConnectionFactory`** : son constructeur demande trois `String`, que Spring ne peut pas deviner. Déclare-le avec une méthode **`@Bean`**, dans une classe **`JdbcConfig`** (package `jdbc`), annotée `@Configuration`. Les identifiants viennent du fichier `.env`, lu par Spring (cours, section 9) :

  1. Dans `application.properties`, ajoute :

     ```properties
     spring.config.import=optional:file:.env[.properties]
     ```

  2. Écris `JdbcConfig` :

     ```java
     @Configuration
     public class JdbcConfig {

         @Bean
         public ConnectionFactory connectionFactory(
                 @Value("${POSTGRES_DB}") String database,
                 @Value("${POSTGRES_USER}") String user,
                 @Value("${POSTGRES_PASSWORD}") String password) {
             return new ConnectionFactory("jdbc:postgresql://localhost:5432/" + database, user, password);
         }
     }
     ```

  3. Dans `ConnectionFactory`, supprime les deux méthodes `fromEnvironment` et `requiredEnv` : plus rien ne lit `System.getenv`.
  4. **`JdbcExerciseRepositoryTest`** utilisait `fromEnvironment("forge_test")`. Il lit maintenant ses identifiants par Spring, et vise toujours **`forge_test`** :

     ```java
     @SpringBootTest
     public class JdbcExerciseRepositoryTest {

         @Value("${POSTGRES_USER}")
         private String user;

         @Value("${POSTGRES_PASSWORD}")
         private String password;

         private ConnectionFactory connections;
         private JdbcExerciseRepository repository;

         @BeforeEach
         void setUp() throws SQLException {
             connections = new ConnectionFactory("jdbc:postgresql://localhost:5432/forge_test", user, password);
             repository = new JdbcExerciseRepository(connections);

             try (Connection connection = connections.open();
                  PreparedStatement statement = connection.prepareStatement("TRUNCATE set_entries, workout_sessions, exercises")) {
                 statement.executeUpdate();
             }
         }
         // … les 5 tests ne changent pas
     }
     ```

  Les attributs `@Value` ne sont remplis **qu'après** la construction de l'objet : c'est pour ça que `connections` et `repository` sont créés dans le `@BeforeEach`, et non à leur déclaration.
- **`InMemorySessionRepository`** : il n'existe pas encore de repository des séances branché sur la base. En attendant JPA au module 4, la version en mémoire redevient **le repository de l'application** : ramène-la dans `src/main/java`, dans le package `workout`, et annote-la avec `@Repository`. Tes tests continueront de l'utiliser.

Lance l'application. **Attendu** : un nouveau refus. Quel bean manque, cette fois ?

### 3. Les notifiers

- **`ConsoleRecordNotifier`** et **`CelebrationRecordNotifier`** : annote-les avec `@Component`.
- **`FileRecordNotifier`** : son constructeur demande un `Path`. Déclare-le avec une méthode `@Bean`, dans une classe **`NotificationConfig`** (package `notification`), qui renvoie un `FileRecordNotifier` sur `Path.of("records.log")`.

Lance l'application. **Attendu** : un refus d'un autre genre. Lis la liste des candidats, puis rends **`ConsoleRecordNotifier`** prioritaire avec `@Primary`.

Lance encore : tu dois voir `Started ForgeApplication`.

### 4. Le scénario au démarrage

1. Ajoute à `ExerciseService` une méthode **`listExercises()`**, qui renvoie tous les exercices du repository.
2. Crée **`DemoScenario`**, dans un nouveau package **`demo`** :
   - un `@Component`, actif seulement avec le profil **`demo`** (`@Profile("demo")`),
   - qui implémente `CommandLineRunner`,
   - qui reçoit `ExerciseService` et `WorkoutService` par son constructeur.
3. Dans `run`, rejoue le scénario de ton ancien `Main`, avec une différence : les exercices **existent déjà en base** (ton `seed.sql`), donc tu ne les crées pas. La méthode ne contient **que des appels aux deux services**, dans cet ordre (exemple complet sur la bibliothèque : cours, section 7, « Écrire la méthode `run` ») :

   | # | Ce que fait le scénario | L'appel à utiliser |
   |---|---|---|
   | 1 | Récupérer les exercices, et afficher leurs noms | `exerciseService.listExercises()` |
   | 2 | Retrouver « Développé couché » dans cette liste, et garder son id. S'il n'y est pas, lever une `IllegalStateException` explicite | `stream()`, `filter`, `findFirst`, `orElseThrow`, `getId()` |
   | 3 | Démarrer une séance `PUSH` à la date du jour, et garder son id | `workoutService.startSession(LocalDate.now(), SessionType.PUSH)` |
   | 4 | Enregistrer 80 kg × 8 @7, 85 kg × 6 @8 et 90 kg × 3 @9 | `workoutService.logSet(sessionId, exerciseId, reps, weightKg, rpe)`, trois fois |
   | 5 | Terminer la séance | `workoutService.finishSession(sessionId)` |
   | 6 | Tenter une 4e série, dans un `try / catch (IllegalStateException e)` qui affiche `e.getMessage()` | `workoutService.logSet(…)` |

Lance avec le profil :

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=demo
```

**Attendu** :

```
The following 1 profile is active: "demo"
Started ForgeApplication in … seconds
Exercices en base : [Développé couché, Squat]
Nouveau record sur Développé couché : 1RM estimé 101,3 kg
Nouveau record sur Développé couché : 1RM estimé 102,0 kg
La séance est terminée, impossible d'ajouter une série
```

Lance aussi **sans** le profil : le scénario ne doit pas s'exécuter.

Si les accents s'affichent mal dans Git Bash, c'est l'encodage de la console, pas ton code. Dans IntelliJ, ils s'affichent correctement.

### 5. Le test de l'assemblage

Dans `ForgeApplicationTests`, ajoute un test **`usesConsoleNotifierByDefault`** :
- un attribut `RecordNotifier`, injecté avec `@Autowired`,
- qui vérifie, avec `assertInstanceOf`, que c'est bien un `ConsoleRecordNotifier`.

✅ `./mvnw clean test` doit afficher **`Tests run: 28`**.

## 🔨 Casse-le exprès

1. **Choisir autrement** : retire `@Primary`, et lance l'application. Puis, sur le paramètre `RecordNotifier` du constructeur de `WorkoutService`, ajoute `@Qualifier("celebrationRecordNotifier")`, et relance le scénario. Quel notifier annonce les records ? Ton `WorkoutServiceTest` a-t-il été affecté, et pourquoi ? Remets `@Primary`, et retire le `@Qualifier`.
2. **La classe principale mal rangée** : déplace `ForgeApplication` dans un sous-package `com.maxime.forge.app`, puis lance le scénario avec le profil `demo`. L'application démarre-t-elle ? Le scénario s'exécute-t-il ? Lance ensuite `./mvnw clean test`, et lis l'erreur de `ForgeApplicationTests`. Remets `ForgeApplication` à sa place.

## Critères de validation
- [x] Le package de base ne contient plus que `ForgeApplication`
- [x] L'application et les tests démarrent **sans aucune variable d'environnement** : les identifiants viennent du `.env`, lu par Spring
- [x] Les services, les repositories et les notifiers sont des beans : par annotation, ou par une méthode `@Bean` quand leur constructeur demande des valeurs
- [x] `ConsoleRecordNotifier` est le notifier par défaut, avec `@Primary`
- [x] Le scénario s'exécute avec le profil `demo`, et seulement avec lui
- [x] Plus aucun `new` de service, de repository ou de notifier dans `src/main`, en dehors des méthodes `@Bean`
- [x] `./mvnw clean test` affiche **`Tests run: 28`**, `BUILD SUCCESS`
- [x] Les 2 expériences du « casse-le exprès » sont faites, et le code est remis en ordre
- [ ] Les commits sont au format conventionnel, et poussés

## Commits proposés
- `refactor(workout): déplace WorkoutService dans le package workout`
- `feat: confie les services, les repositories et les notifiers au conteneur Spring`
- `feat(demo): rejoue le scénario de démonstration au démarrage, avec le profil demo`
- `test: vérifie le notifier injecté par défaut`
- `docs(module-03): valide l'étape 1 et ajoute le cours et le TP de l'étape 2`
