# TP, module 3, étape 3 : la configuration et la base

> Cours associé : [cours.md](cours.md) · Sommaire du module : [README.md](../README.md)
> État : ✅ terminé

**Objectif** : confier à Spring Boot la connexion à PostgreSQL, remplacer le JDBC brut par `JdbcClient`, et choisir le notifier par la configuration. Le paquet `jdbc` que tu as écrit à la main disparaît : Spring Boot fait ce travail à sa place.

La base doit tourner (`docker compose up -d`).

## Travail à faire

### 0. Les retouches de l'étape 2

- `useConsoleNotifierByDefault` → **`usesConsoleNotifierByDefault`**
- dans `DemoScenario` : retire le `throws Exception`, et corrige « introuvable **an** base »

### 1. Le starter JDBC

Dans le `pom.xml`, ajoute, **sans version** :

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-jdbc</artifactId>
</dependency>
```

Recharge Maven dans IntelliJ (`Ctrl+Shift+O`).

### 2. La configuration

**Supprime `src/main/resources/application.properties`**, puis crée ces trois fichiers.

`src/main/resources/application.yml` :

```yaml
spring:
  application:
    name: forge
  config:
    import: "optional:file:.env[.properties]"
  datasource:
    url: jdbc:postgresql://${POSTGRES_HOST:localhost}:${POSTGRES_PORT:5432}/${POSTGRES_DB}
    username: ${POSTGRES_USER}
    password: ${POSTGRES_PASSWORD}

forge:
  notification:
    type: console
    records-file: records.log
```

`src/main/resources/application-demo.yml` :

```yaml
forge:
  notification:
    type: celebration
```

`src/test/resources/application-test.yml` :

```yaml
spring:
  datasource:
    url: jdbc:postgresql://${POSTGRES_HOST:localhost}:${POSTGRES_PORT:5432}/forge_test
```

### 3. `JdbcExerciseRepository` avec `JdbcClient`

Réécris `JdbcExerciseRepository` sur le modèle de `JdbcBookRepository` (cours, section 5) :

| Élément | Ce qu'il devient |
|---|---|
| Le constructeur | reçoit un **`JdbcClient`**, à la place de `ConnectionFactory` |
| `save` | le même *upsert*, avec des paramètres nommés, puis `.update()` |
| `findById` | `.query(this::toExercise).optional()` |
| `findAll` | `.query(this::toExercise).list()`, toujours trié par nom |
| `toExercise` | reçoit aussi un `int rowNumber` |

Il ne doit plus rester aucun `try / catch`, ni aucun `Connection`, `PreparedStatement` ou `SQLException` en dehors de la signature de `toExercise`.

Puis **supprime tout le package `jdbc`** : `JdbcConfig`, `ConnectionFactory` et `DataAccessException`.

### 4. Choisir le notifier par la configuration

1. Crée le record **`NotificationProperties`** (package `notification`), lié au préfixe `forge.notification`, avec un seul composant : `Path recordsFile` (cours, section 7).
2. Retire `@Component` et `@Primary` de `ConsoleRecordNotifier` et de `CelebrationRecordNotifier`.
3. Réécris **`NotificationConfig`** (cours, section 8). La classe active `NotificationProperties`, et déclare **trois** méthodes `@Bean`, chacune conditionnée par la propriété `forge.notification.type` :

   | Valeur | Bean | Remarque |
   |---|---|---|
   | `console` | `ConsoleRecordNotifier` | aussi le choix par défaut, si la propriété est absente |
   | `celebration` | `CelebrationRecordNotifier` | |
   | `file` | `FileRecordNotifier` | reçoit `NotificationProperties`, et utilise son `recordsFile()` |

### 5. Les tests

**`JdbcExerciseRepositoryTest`** : remplace le début de la classe par ce qui suit. ⚠️ Garde bien `@ActiveProfiles` et le garde-fou : ce test vide les tables.

```java
@SpringBootTest
@ActiveProfiles("test")
public class JdbcExerciseRepositoryTest {

    @Autowired
    private JdbcClient jdbcClient;

    @Autowired
    private ExerciseRepository repository;

    @BeforeEach
    void cleanDatabase() {
        String database = jdbcClient.sql("SELECT current_database()").query(String.class).single();
        assertEquals("forge_test", database);

        jdbcClient.sql("TRUNCATE set_entries, workout_sessions, exercises").update();
    }
    // … les 5 tests
}
```

Dans **`refusesDuplicateName`**, l'exception attendue devient **`DuplicateKeyException`**, de Spring. La vérification de la cause (`23505`) ne change pas.

**`ForgeApplicationTests`** : ajoute `@ActiveProfiles("test")`.

**`NotificationSelectionTests`** (nouveau, package `notification`) : un test **`selectsNotifierFromConfiguration`**, qui démarre le contexte avec la propriété `forge.notification.type=celebration` (cours, section 9), et vérifie que le `RecordNotifier` injecté est un `CelebrationRecordNotifier`. N'oublie pas `@ActiveProfiles("test")`.

✅ `./mvnw clean test` doit afficher **`Tests run: 29`**.

### 6. Vérifier le démarrage

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=demo
```

**Attendu** : le profil `demo` choisit le notifier festif, et le pool de connexions démarre à la première requête.

```
The following 1 profile is active: "demo"
Started ForgeApplication in … seconds
HikariPool-1 - Starting...
HikariPool-1 - Start completed.
Exercices en base : [Développé couché, Squat]
*** RECORD *** Développé couché : 101,3 kg
*** RECORD *** Développé couché : 102,0 kg
La séance est terminée, impossible d'ajouter une série
```

## 🔨 Casse-le exprès

1. **Le garde-fou** : retire `@ActiveProfiles("test")` de `JdbcExerciseRepositoryTest`, puis lance `./mvnw test`. Quel message obtiens-tu ? Vérifie ensuite que ta base `forge` contient toujours ses 2 exercices, puis remets l'annotation.

   ```bash
   docker compose exec db psql -U forge -d forge -c "SELECT name FROM exercises"
   ```

2. **Qui l'emporte ?** Lance le scénario avec un type de notifier passé en argument, alors que `application-demo.yml` en demande un autre. Où sont passés les records ? Ouvre `records.log`.

   ```bash
   ./mvnw spring-boot:run -Dspring-boot.run.profiles=demo -Dspring-boot.run.arguments=--forge.notification.type=file
   ```

   Essaie ensuite la valeur `sms`, et lis le rapport d'échec : pourquoi Spring ne trouve-t-il plus aucun `RecordNotifier` ?

## Critères de validation
- [x] La configuration est dans `application.yml`, et `application.properties` n'existe plus
- [x] Le package `jdbc` est supprimé
- [x] `JdbcExerciseRepository` utilise `JdbcClient`, sans `try / catch`
- [x] Le notifier se choisit par la propriété `forge.notification.type`, sans `@Primary`
- [x] Le profil `demo` affiche les records au format festif
- [x] Les tests utilisent la base `forge_test`, protégée par le garde-fou
- [x] `./mvnw clean test` affiche **`Tests run: 29`**, `BUILD SUCCESS`
- [x] Les 2 expériences du « casse-le exprès » sont faites, et le code est remis en ordre
- [x] Les commits sont au format conventionnel, et poussés

## Commits proposés
- `feat(jdbc): confie la connexion à Spring Boot et passe à JdbcClient`
- `feat(notification): choisit le notifier par la configuration`
- `docs(module-03): valide l'étape 2 et ajoute le cours et le TP de l'étape 3`
