# Cours, module 3, étape 1 : le projet Spring Boot

> Transformer Forge en application Spring Boot : ce que sont Spring et Spring Boot, ce que génère Spring Initializr, ce que contient le `pom.xml` d'un projet Spring Boot, ce qui se passe au démarrage, et comment organiser le code par fonctionnalité.
> TP associé : [tp.md](tp.md) · Sommaire du module : [README.md](../README.md)

Les exemples portent sur une application de **bibliothèque** : des livres, des adhérents, des emprunts. Tout ce qui est montré ici a été généré et exécuté avec Spring Boot 4.1.2 et Java 25.

## 1. Spring et Spring Boot : deux choses différentes

🍳 **Spring**, c'est une **cuisine professionnelle très bien équipée** : des fours, des chambres froides, des robots, tous compatibles entre eux. Mais il faut encore choisir chaque appareil, le brancher et le régler.

**Spring Boot**, c'est **la même cuisine, livrée clé en main** : les appareils sont déjà choisis, compatibles, branchés et préréglés pour un usage courant. Tu peux ouvrir le restaurant le jour même, et ne changer que les réglages qui te concernent.

⚙️

| | Spring Framework | Spring Boot |
|---|---|---|
| Ce que c'est | un ensemble de modules : le conteneur IoC, l'accès aux données, le web, les transactions… | une surcouche qui **assemble et configure** Spring pour toi |
| Ce que tu dois faire | choisir les modules et leurs versions, les configurer un par un | ajouter un **starter**, et Spring Boot configure le reste |
| Ce qu'il apporte | le conteneur IoC : il crée les objets et les assemble | les **starters**, l'**autoconfiguration**, les versions déjà accordées, un serveur web intégré |

**Le cœur des deux, c'est le conteneur IoC.** Tu le connais déjà : c'est un **point d'assemblage automatique**, comme ton `Main` du module 1. Tu lui décris tes classes, il les crée dans le bon ordre et donne à chaque constructeur ce qu'il demande. On le verra en détail à l'étape 2.

## 2. Spring Initializr : le générateur de projets

**start.spring.io** génère le squelette d'un projet Spring Boot. Tu choisis quelques options, il te rend une archive `.zip` prête à ouvrir.

| Option | Ce qu'elle décide | Pour la bibliothèque |
|---|---|---|
| Project | l'outil de build | **Maven** |
| Language | le langage | **Java** |
| Spring Boot | la version de Spring Boot. On prend la dernière version **stable**, sans `SNAPSHOT`, `M` ou `RC` | **4.1.2** |
| Group / Artifact | le GAV du projet (module 0) | `com.exemple` / `library` |
| Package name | le package de base | `com.exemple.library` |
| Packaging | le format du livrable | **Jar** |
| Java | la version de Java ciblée | **25** |
| Configuration | le format du fichier de configuration | **Properties** (on passera au YAML à l'étape 3) |
| Dependencies | les starters à ajouter | aucun pour commencer |

**Ce qu'il génère :**

```
library/
├── .gitattributes                 ← les fins de ligne de mvnw (section 4)
├── .gitignore
├── .mvn/wrapper/maven-wrapper.properties
├── mvnw, mvnw.cmd                 ← le Maven Wrapper (section 4)
├── pom.xml                        ← section 3
├── HELP.md                        ← des liens vers la documentation, sans intérêt à garder
└── src/
    ├── main/java/com/exemple/library/LibraryApplication.java       ← section 5
    ├── main/resources/application.properties                        ← la configuration
    └── test/java/com/exemple/library/LibraryApplicationTests.java  ← section 6
```

Le bouton **Explore** affiche les fichiers avant de télécharger. C'est pratique pour copier un seul fichier, comme le `pom.xml`.

## 3. Le `pom.xml` d'un projet Spring Boot

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <parent>                                               <!-- 1. le pom parent de Spring Boot -->
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-parent</artifactId>
        <version>4.1.2</version>
        <relativePath/>                                    <!-- le chercher sur Maven Central, pas dans le dossier parent -->
    </parent>

    <groupId>com.exemple</groupId>
    <artifactId>library</artifactId>
    <version>0.1.0-SNAPSHOT</version>
    <name>library</name>

    <properties>
        <java.version>25</java.version>                    <!-- 2. la version de Java -->
    </properties>

    <dependencies>
        <dependency>                                       <!-- 3. un starter, SANS version -->
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter</artifactId>
        </dependency>
        <dependency>
            <groupId>org.postgresql</groupId>
            <artifactId>postgresql</artifactId>
            <scope>runtime</scope>                         <!-- pas de version non plus -->
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-test</artifactId>
            <scope>test</scope>
        </dependency>
    </dependencies>

    <build>
        <plugins>
            <plugin>                                       <!-- 4. le plugin Spring Boot -->
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-maven-plugin</artifactId>
            </plugin>
        </plugins>
    </build>
</project>
```

### 1. Le parent : la franchise

🍳 Au module 0, on a comparé le **super POM** au règlement de la chaîne de restaurants, dont chaque cuisine hérite. `spring-boot-starter-parent` est une **franchise** : elle ajoute son propre règlement par-dessus. Elle a déjà choisi, testé et accordé les versions de **centaines de bibliothèques**.

⚙️ Ce mécanisme s'appelle la **gestion des dépendances** (*dependency management*), et la liste des versions choisies s'appelle une **BOM** (*Bill of Materials*, la nomenclature). Conséquence directe : **on n'écrit plus de `<version>`** pour les bibliothèques que Spring Boot connaît. Le driver PostgreSQL, par exemple, est fourni en `42.7.14` sans que tu l'écrives.

| Question | Réponse |
|---|---|
| Quelle version ai-je reçue ? | `mvn dependency:tree` l'affiche, ligne par ligne |
| D'où vient-elle ? | `mvn help:effective-pom` montre le pom complet, avec toutes les versions héritées |
| Et si j'ai besoin d'une autre version ? | on redéfinit la propriété correspondante : `<postgresql.version>42.7.10</postgresql.version>` dans `<properties>`. À faire seulement pour une vraie raison, comme un correctif de sécurité |

⚠️ **Écrire une `<version>` sur une dépendance gérée** fonctionne, mais ça court-circuite la nomenclature : ta version n'a peut-être pas été testée avec le reste. IntelliJ le signale d'ailleurs, en grisant la version.

### 2. `java.version`

Spring Boot la traduit en `maven.compiler.release`, la propriété du module 0. Elle doit rester inférieure ou égale au JDK qui fait tourner Maven.

### 3. Les starters

🍳 Un starter, c'est un **kit complet** : au lieu d'acheter chaque ustensile séparément, tu prends « le kit pâtisserie », dont tous les éléments vont ensemble.

⚙️ Un starter est une dépendance **qui ne contient presque pas de code**. Elle sert à **tirer un ensemble cohérent** de dépendances transitives :

| Starter | Ce qu'il apporte |
|---|---|
| `spring-boot-starter` | le cœur : le conteneur IoC, l'autoconfiguration, les logs, la lecture de la configuration |
| `spring-boot-starter-test` | JUnit Jupiter, AssertJ, Mockito, et les outils de test de Spring |
| `spring-boot-starter-web` (module 5) | Spring MVC, un serveur Tomcat intégré, Jackson pour le JSON |
| `spring-boot-starter-data-jpa` (module 4) | JPA, Hibernate, Spring Data, le pool de connexions HikariCP |

Comme `spring-boot-starter-test` fournit déjà JUnit, on **ne déclare plus** `junit-jupiter` soi-même. La version de JUnit vient de la nomenclature.

### 4. Le plugin Spring Boot

| Commande | Effet |
|---|---|
| `mvn spring-boot:run` | compile et lance l'application |
| `mvn package` | produit un **jar exécutable** dans `target/`, qui contient ton code **et toutes ses dépendances** |
| `java -jar target/library-0.1.0-SNAPSHOT.jar` | lance ce jar, sans Maven, sur n'importe quelle machine qui a Java |

Ce jar complet s'appelle souvent un *fat jar*. Le jar produit par Maven au module 0 ne contenait que ton code. Celui-ci contient tout : c'est lui qu'on mettra dans une image Docker au module 7.

### Ce qu'on retire du `pom.xml` généré

Initializr ajoute des balises vides : `<url/>`, `<licenses>`, `<developers>`, `<scm>`. Elles servent à publier une bibliothèque sur Maven Central. Pour une application, on peut les supprimer.

## 4. Le Maven Wrapper : `mvnw`

🍳 Au lieu de demander à chaque cuisinier d'apporter son propre robot, la cuisine **fournit le robot**, toujours le même modèle.

⚙️ `mvnw` (et `mvnw.cmd` sous Windows) est un petit script qui **télécharge la bonne version de Maven** la première fois, puis l'utilise. La version est fixée dans `.mvn/wrapper/maven-wrapper.properties`, et commitée avec le projet.
- **N'importe qui peut construire le projet sans installer Maven**, et avec exactement la même version.
- **La CI** (module 7) l'utilisera aussi : la machine de build n'a rien à installer.

```bash
./mvnw test
```

Dans Git Bash, `./mvnw` remplace `mvn`. Sous PowerShell ou `cmd`, c'est `mvnw.cmd`.

**Le fichier `.gitattributes`** fixe les fins de ligne des deux scripts : `mvnw` est un script Unix, qui ne fonctionne qu'avec des fins de ligne `LF`, et `mvnw.cmd` un script Windows, en `CRLF`. Sans ce fichier, Git pourrait convertir `mvnw` en `CRLF` sous Windows, et le script ne fonctionnerait plus sous Linux, c'est-à-dire en CI.

**Le droit d'exécution.** Sous Linux, un script ne se lance que s'il est marqué **exécutable**. Git enregistre cette information pour chaque fichier, mais Windows n'a pas cette notion : un `mvnw` ajouté depuis Windows est enregistré comme un simple fichier texte (mode `100644`), et la CI refuserait de le lancer avec `Permission denied`. On le marque exécutable dans Git, une fois pour toutes :

```bash
git update-index --chmod=+x mvnw
```

`git ls-files -s mvnw` affiche alors le mode **`100755`**, celui d'un fichier exécutable.

## 5. La classe principale

```java
package com.exemple.library;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class LibraryApplication {

    public static void main(String[] args) {
        SpringApplication.run(LibraryApplication.class, args);
    }
}
```

### `@SpringBootApplication` : trois annotations en une

| Annotation | Ce qu'elle fait | Étape |
|---|---|---|
| `@SpringBootConfiguration` | la classe peut déclarer des objets à confier au conteneur | 2 |
| `@EnableAutoConfiguration` | Spring Boot configure automatiquement ce qu'il trouve dans les dépendances : une base de données si un driver est présent, un serveur web si le starter web est là… | 3 |
| `@ComponentScan` | Spring parcourt **ce package et tous ses sous-packages** pour trouver les classes à gérer | 2 |

⚠️ **La classe principale doit être dans le package de base**, au-dessus de tous les autres. Sinon, `@ComponentScan` ne voit pas les classes rangées à côté d'elle ou au-dessus.

### Ce que fait `SpringApplication.run`

1. **Créer le conteneur**, qu'on appelle aussi le **contexte d'application** (`ApplicationContext`),
2. **lire la configuration** : `application.properties`, les variables d'environnement…,
3. **appliquer l'autoconfiguration**,
4. **trouver tes classes** et les créer (à partir de l'étape 2),
5. **démarrer** l'application.

### Lire le démarrage

```
 :: Spring Boot ::                (v4.1.2)
INFO 39588 --- [library] [main] c.exemple.library.LibraryApplication : Starting LibraryApplication using Java 25.0.4.1 with PID 39588
INFO 39588 --- [library] [main] c.exemple.library.LibraryApplication : No active profile set, falling back to 1 default profile: "default"
INFO 39588 --- [library] [main] c.exemple.library.LibraryApplication : Started LibraryApplication in 0.607 seconds
```

| Morceau | Sens |
|---|---|
| `INFO` | le niveau du message. Les autres : `TRACE`, `DEBUG`, `WARN`, `ERROR` |
| `39588` | le numéro du processus |
| `[library]` | le nom de l'application, défini par `spring.application.name` |
| `[main]` | le *thread* qui écrit le message |
| `No active profile set` | aucun **profil** actif. Les profils (`dev`, `test`, `prod`…) arrivent à l'étape 3 |
| `Started … in 0.607 seconds` | le conteneur est prêt |

**Et pourquoi l'application s'arrête-t-elle aussitôt ?** Parce qu'elle n'a **rien à faire** : une fois le conteneur prêt, le `main` se termine, et le programme avec lui. Au module 5, le starter web lancera un serveur qui **attend** les requêtes : l'application restera alors démarrée jusqu'à ce que tu l'arrêtes.

## 6. Le test de démarrage

```java
@SpringBootTest
class LibraryApplicationTests {

    @Test
    void contextLoads() {
    }
}
```

**Un test vide, et pourtant il vérifie quelque chose.** `@SpringBootTest` démarre **tout le conteneur** avant le test. Si le démarrage échoue (une configuration incorrecte, une dépendance introuvable…), le test échoue. Il prouve donc que **l'application sait démarrer**.

| | Test unitaire | Test `@SpringBootTest` |
|---|---|---|
| Ce qu'il démarre | rien : tu crées tes objets avec `new` | tout le conteneur Spring |
| Vitesse | quelques millisecondes | une à plusieurs secondes |
| Quand l'utiliser | les règles du modèle, les services | vérifier que les pièces s'assemblent |

Tes tests actuels (`WorkoutSessionTest`, `WorkoutServiceTest`…) **restent des tests unitaires** : ils n'ont pas besoin de Spring, et c'est une qualité. Ne mets pas `@SpringBootTest` partout : la suite de tests deviendrait lente pour rien.

## 7. Organiser le code par fonctionnalité

### Par couche ou par fonctionnalité ?

🍳 On peut ranger une cuisine **par type d'ustensile** (tous les couteaux ensemble, toutes les casseroles ensemble), ou **par poste de travail** (le poste pâtisserie a ses couteaux et ses casseroles, le poste grill aussi). Quand tu prépares un dessert, le second rangement t'évite de traverser toute la cuisine.

⚙️

| Par couche | Par fonctionnalité |
|---|---|
| `controller/`, `service/`, `repository/`, `model/` | `book/`, `member/`, `loan/` |
| Une modification touche **plusieurs dossiers** | une modification reste **dans un seul dossier** |
| On ne voit pas ce que fait l'application en regardant les dossiers | les dossiers **racontent** ce que fait l'application |
| `public` partout, puisque tout se parle entre dossiers | ce qui est interne à une fonctionnalité peut rester **package-private** |

La bibliothèque, rangée par fonctionnalité :

```
com.exemple.library
├── LibraryApplication.java        ← dans le package de base, au-dessus de tout
├── book/
│   ├── Book.java
│   ├── Genre.java
│   ├── BookRepository.java
│   └── JdbcBookRepository.java
├── member/
│   └── …
└── loan/
    ├── Loan.java
    ├── LoanService.java           ← utilise book et member
    └── …
```

Les tests suivent **les mêmes packages** : `LoanServiceTest` va dans `src/test/java/com/exemple/library/loan/`.

**Les dépendances vont dans un seul sens.** Ici, `loan` utilise `book` et `member`, mais ni `book` ni `member` n'utilisent `loan`. Si deux packages dépendaient l'un de l'autre, on ne pourrait plus en comprendre un sans l'autre : c'est le signe qu'une classe est mal rangée.

### La visibilité entre packages

Tant que tout était dans le même package, la visibilité par défaut (**package-private**, sans mot-clé) suffisait. Dès qu'une classe change de package, ce qui n'est pas `public` devient **invisible** depuis les autres :

| Mot-clé | Visible depuis… |
|---|---|
| `public` | partout |
| *(aucun)* : package-private | uniquement le **même package** |
| `private` | uniquement la même classe |

Le compilateur le signale ainsi :

```
error: reported is not public in Fake; cannot be accessed from outside package
```

**C'est une protection, pas une gêne.** Une classe qui n'a pas besoin d'être vue ailleurs peut rester package-private : personne d'autre ne s'en servira par erreur. Quand une autre fonctionnalité en a vraiment besoin, on expose le **strict nécessaire**, par une méthode `public`, plutôt que d'ouvrir un attribut.

### Déplacer des classes avec IntelliJ

**Sélectionne la classe → Refactor → Move** (`F6`). IntelliJ déplace le fichier, met à jour la ligne `package`, et corrige les `import` de toutes les classes qui l'utilisent. Tu peux sélectionner plusieurs classes à la fois dans l'arborescence.

À la main, il faudrait déplacer le fichier, modifier sa ligne `package`, puis ajouter un `import` dans chaque fichier qui l'utilise : c'est exactement ce que fait le refactoring, sans risque d'oubli.

### ⚠️ Après un déplacement : `mvn clean`

Maven compile **de façon incrémentale** : il ne recompile que ce qui a changé, et **il ne supprime jamais** les `.class` dont la source a disparu. Après un déplacement, l'ancienne version compilée de chaque classe reste donc dans `target/`, à l'ancien emplacement.

Résultat : Surefire trouve **les deux versions de chaque test**, l'ancienne et la nouvelle. L'ancienne cherche des classes qui n'existent plus à cet endroit, et elle échoue :

```
[ERROR] com.maxime.forge.FileRecordNotifierTest.appendsOneLinePerRecord <<< ERROR!
Caused by: java.lang.ClassNotFoundException: com.maxime.forge.FileRecordNotifier
[ERROR] Tests run: 29, Failures: 0, Errors: 2, Skipped: 0
```

Deux indices trahissent ce piège : **plus de tests que prévu** (29 au lieu de 27), et des noms de classes **à l'ancien emplacement**. La solution est de repartir de zéro :

```bash
./mvnw clean test
```

`clean` supprime `target/`, et tout est recompilé à partir des sources actuelles. Prends le réflexe après chaque déplacement ou renommage de classe.

## 8. Ce que Spring va remplacer dans Forge

| Construit à la main | Remplacé par | Quand |
|---|---|---|
| `Main`, le point d'assemblage | le conteneur IoC | étape 2 |
| `ConnectionFactory`, une connexion par requête | une `DataSource` configurée, avec le pool HikariCP | étape 3 |
| les identifiants lus avec `System.getenv` | la configuration de Spring Boot | étape 3 |
| `JdbcExerciseRepository`, le JDBC brut | Spring Data JPA | module 4 |
| ta `DataAccessException` | la `DataAccessException` de Spring | module 4 |
