# TP, module 3, étape 1 : le projet Spring Boot

> Cours associé : [cours.md](cours.md) · Sommaire du module : [README.md](../README.md)
> État : 🔄 en cours

**Objectif** : transformer Forge en application Spring Boot qui démarre, avec un code rangé par fonctionnalité. Le modèle, ses règles et ses tests sont conservés tels quels. Seul le code d'apprentissage disparaît.

## Travail à faire

### 0. La branche du module

À faire **en premier** : les supports de cette étape et l'ADR 0002 sont déjà dans ton dossier, et ils suivront la nouvelle branche.

```bash
git switch -c module-03-spring-boot
```

```bash
git push -u origin module-03-spring-boot
```

### 1. Générer le projet de référence

Sur **start.spring.io**, avec les options suivantes, puis **Generate** :

| Option | Valeur |
|---|---|
| Project | Maven |
| Language | Java |
| Spring Boot | 4.1.2 |
| Group | `com.maxime` |
| Artifact | `forge` |
| Package name | `com.maxime.forge` |
| Packaging | Jar |
| Java | 25 |
| Configuration | Properties |
| Dependencies | aucune |

Décompresse l'archive **à côté** de ton projet, pas dedans : on ne va y prendre que certains fichiers.

### 2. Reprendre les fichiers utiles

Copie dans ton projet, au même emplacement :
- `mvnw`, `mvnw.cmd` et le dossier `.mvn/`,
- `.gitattributes`,
- `src/main/resources/application.properties`.

Ne copie **ni** `HELP.md`, **ni** le `.gitignore` (garde le tien), **ni** les deux classes Java : tu vas les écrire.

### 3. Le nouveau `pom.xml`

Remplace ton `pom.xml` à partir de celui qui a été généré, puis adapte-le :
- la version du projet reste **`0.1.0-SNAPSHOT`**,
- supprime les balises vides (`<url/>`, `<licenses>`, `<developers>`, `<scm>`),
- ajoute le driver PostgreSQL, en scope `runtime`, **sans version**,
- ne déclare plus JUnit : `spring-boot-starter-test` le fournit.

Pour comparer, voici le résultat attendu :

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <parent>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-parent</artifactId>
        <version>4.1.2</version>
        <relativePath/>
    </parent>

    <groupId>com.maxime</groupId>
    <artifactId>forge</artifactId>
    <version>0.1.0-SNAPSHOT</version>
    <name>forge</name>
    <description>Suivi d'entraînement en musculation</description>

    <properties>
        <java.version>25</java.version>
    </properties>

    <dependencies>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter</artifactId>
        </dependency>
        <dependency>
            <groupId>org.postgresql</groupId>
            <artifactId>postgresql</artifactId>
            <scope>runtime</scope>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-test</artifactId>
            <scope>test</scope>
        </dependency>
    </dependencies>

    <build>
        <plugins>
            <plugin>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-maven-plugin</artifactId>
            </plugin>
        </plugins>
    </build>
</project>
```

Recharge Maven dans IntelliJ (`Ctrl+Shift+O`).

### 4. La classe principale et son test

- **`ForgeApplication`**, dans le package de base `com.maxime.forge`, sur le modèle de `LibraryApplication` (cours, section 5).
- **`ForgeApplicationTests`**, dans le même package côté tests, avec le test `contextLoads` (cours, section 6).

### 5. Supprimer le code d'apprentissage

Supprime `Main` et `JdbcDemo`. Ils restent consultables dans le tag `module-02`.

### 6. Ranger le code par fonctionnalité

Crée les packages, puis déplace chaque classe avec **Refactor → Move** (`F6`) :

```
com.maxime.forge
├── ForgeApplication
├── exercise        Exercise, MuscleGroup, ExerciseRepository, ExerciseService, JdbcExerciseRepository
├── workout         WorkoutSession, SetEntry, SessionType, SessionStatus, SessionRepository, WorkoutService, OneRepMax
├── notification    RecordNotifier, ConsoleRecordNotifier, CelebrationRecordNotifier, FileRecordNotifier
└── jdbc            ConnectionFactory, DataAccessException
```

**Côté tests**, mêmes packages :

| Package | Classes de test |
|---|---|
| `com.maxime.forge` | `ForgeApplicationTests` |
| `exercise` | `JdbcExerciseRepositoryTest`, **`InMemoryExerciseRepository`** |
| `workout` | `WorkoutSessionTest`, `SetEntryTest`, `OneRepMaxTest`, `WorkoutServiceTest`, **`InMemorySessionRepository`** |
| `notification` | `FakeRecordNotifier`, `FileRecordNotifierTest` |

**Les deux repositories en mémoire passent dans `src/test`.** Depuis la suppression de `Main`, seuls les tests les utilisent : ce sont devenus des fakes. Pour changer de dossier racine, glisse-les dans l'arborescence d'IntelliJ jusqu'au bon package de `src/test/java`, ou choisis le dossier de destination dans la fenêtre de `F6`.

**⚠️ Une erreur de compilation est attendue.** `WorkoutServiceTest` (package `workout`) lit l'attribut `reportedOneRepMaxes` de `FakeRecordNotifier` (package `notification`), qui est package-private. Lis le message du compilateur, puis corrige-le comme le recommande le cours (section 7) : l'attribut devient `private`, et une méthode `public` renvoie une copie non modifiable de la liste.

**Vérifie le sens des dépendances** : `workout` utilise `exercise` et `notification`, `notification` utilise `exercise`, et `exercise` utilise `jdbc`. Aucune dépendance ne doit aller dans l'autre sens.

### 7. L'ADR 0002

Le brouillon est dans [docs/decisions/0002-passer-a-spring-boot.md](../../../decisions/0002-passer-a-spring-boot.md). Relis-le, et ajuste ce qui ne correspond pas à ton raisonnement : c'est ta décision qui est documentée.

### 8. Démarrer, puis tester

Lance la base (`docker compose up -d`), puis :

```bash
./mvnw spring-boot:run
```

Tu dois voir la bannière de Spring Boot, puis `Started ForgeApplication in … seconds`, et l'application s'arrête aussitôt (cours, section 5).

Pour les tests, les variables du `.env` sont nécessaires, à cause de `JdbcExerciseRepositoryTest` :

```bash
set -a; source .env; set +a
```

```bash
./mvnw test
```

## 🔨 Casse-le exprès

1. **Sans la franchise** : supprime le bloc `<parent>` du `pom.xml`, puis lance `./mvnw compile`. Lis les erreurs : que manque-t-il, et pour quelles dépendances ? Remets le bloc.
2. **Le jar complet** : construis le jar, sans lancer les tests, puis lance-le sans Maven :

   ```bash
   ./mvnw package -DskipTests
   ```

   ```bash
   java -jar target/forge-0.1.0-SNAPSHOT.jar
   ```

   Un jar est une archive zip : ouvre-le avec ton outil de décompression, puis regarde le dossier `BOOT-INF/lib`. Combien de bibliothèques contient-il ? Laquelle vient de ton `pom.xml`, et lesquelles sont arrivées avec les starters ?

## Critères de validation
- [ ] Le travail est sur la branche `module-03-spring-boot`, poussée sur GitHub
- [ ] Le `pom.xml` hérite de `spring-boot-starter-parent` 4.1.2, sans aucune autre `<version>` de dépendance
- [ ] Le Maven Wrapper et `.gitattributes` sont dans le projet
- [ ] `./mvnw spring-boot:run` affiche la bannière et `Started ForgeApplication`
- [ ] `Main` et `JdbcDemo` sont supprimés, et les repositories en mémoire sont dans `src/test`
- [ ] Le code est rangé dans `exercise`, `workout`, `notification` et `jdbc`, et les tests suivent les mêmes packages
- [ ] `./mvnw test` affiche **`Tests run: 27`**, `BUILD SUCCESS`
- [ ] L'ADR 0002 est relu
- [ ] Les commits sont au format conventionnel, et poussés

## Commits proposés
- `build: passe à Spring Boot 4.1.2 avec le Maven Wrapper`
- `refactor: range le code par fonctionnalité et retire le code d'apprentissage`
- `docs(adr): ajoute l'ADR 0002 sur le passage à Spring Boot`
- `docs(module-03): ajoute le cours et le TP de l'étape 1`
