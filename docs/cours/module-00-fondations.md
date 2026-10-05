# Cours, module 0 : les fondations

> Maven, le JDK, la structure d'un projet, les tests JUnit et Git.
> Pour chaque notion, 🍳 **l'image** d'abord, puis ⚙️ **la technique**.
> TP associé : [tp-00-fondations.md](../tp/tp-00-fondations.md)

## Sommaire

1. [Ce qui se passe quand un programme Java tourne](#1-ce-qui-se-passe-quand-un-programme-java-tourne)
2. [Maven : pourquoi et comment](#2-maven--pourquoi-et-comment)
3. [Le pom.xml ligne par ligne](#3-le-pomxml-ligne-par-ligne)
4. [Le JDK sur ta machine](#4-le-jdk-sur-ta-machine)
5. [La structure d'un projet et les packages](#5-la-structure-dun-projet-et-les-packages)
6. [Les tests avec JUnit](#6-les-tests-avec-junit)
7. [Git : sauvegarder son travail](#7-git--sauvegarder-son-travail)
8. [Lexique](#8-lexique)

---

## 1. Ce qui se passe quand un programme Java tourne

🍳 Tu écris une **recette** en langage humain : ce sont tes fichiers `.java`. L'ordinateur ne sait pas la lire directement. Un **traducteur** la réécrit donc dans une langue de cuisine universelle : ce sont les fichiers `.class`. Ensuite, n'importe quelle **cuisine** qui parle cette langue peut préparer le plat, qu'elle soit sous Windows, Mac ou Linux.

⚙️

| 🍳 Image | ⚙️ Terme | Rôle |
|---|---|---|
| La recette | le code source (`.java`) | ce que tu écris |
| Le traducteur | le compilateur (`javac`) | transforme les `.java` en `.class` |
| La recette traduite | le bytecode (`.class`) | lisible par n'importe quelle JVM |
| La cuisine | la **JVM** (*Java Virtual Machine*) | exécute le bytecode |
| La cuisine complète, avec le traducteur | le **JDK** (*Java Development Kit*) | le compilateur, la JVM et les outils de développement |
| Un produit tout prêt | une **bibliothèque** (`.jar`) | du code écrit par d'autres, livré sous forme d'archive de `.class` |

C'est pour ça que Java tourne partout : on traduit une seule fois, et chaque système a sa propre JVM.

---

## 2. Maven : pourquoi et comment

### Le problème sans Maven

🍳 Imagine une cuisine sans aucune organisation. Chaque cuisinier fait ses courses de son côté, oublie que sa pâte feuilletée toute prête avait besoin d'un beurre particulier, et enchaîne les étapes à la main. Résultat : le plat n'a jamais le même goût d'une cuisine à l'autre. C'est le fameux « **ça marche sur ma machine** ».

⚙️ Sans Maven, il faudrait :
- télécharger chaque `.jar` à la main, plus ceux dont il dépend lui-même,
- les donner un par un à `javac` et à `java`,
- lancer les tests avec un autre outil,
- refaire tout ça à l'identique sur chaque machine de l'équipe.

### Les trois rôles de Maven

🍳 Maven est un **chef de cuisine** très organisé. On lui donne une **fiche technique**, le `pom.xml`, et il s'occupe de trois choses :

| Rôle | 🍳 Image | ⚙️ Technique |
|---|---|---|
| **Gérer les dépendances** | Il fait les courses au marché de gros, ingrédients des ingrédients compris, et range tout dans un garde-manger. | Il télécharge depuis **Maven Central**, avec les dépendances **transitives**, et garde tout en cache dans `~/.m2/repository`. |
| **Suivre un cycle de vie** | Il suit toujours les mêmes étapes, dans le même ordre. | `compile` → `test` → `package` → `install`… Lancer une phase exécute toutes celles qui la précèdent. |
| **Imposer une convention** | Chaque chose a sa place dans la cuisine. | Si les fichiers sont à leurs emplacements standards, il n'y a rien à configurer. |

⚠️ **Maven n'organise pas ton projet à ta place.** Il **s'attend** à trouver chaque chose à un endroit précis. Un fichier mal rangé n'est pas déplacé : il est tout simplement ignoré.

### Les plugins

🍳 Le chef ne cuisine pas lui-même : il délègue chaque étape à un **commis**.

⚙️ Chaque phase est exécutée par un **plugin** :
- `maven-compiler-plugin` pour la compilation,
- `maven-surefire-plugin` pour les tests,
- `maven-jar-plugin` pour créer le `.jar`.

Tu ne les déclares pas : ils viennent du **super POM** (cf. section 3).

### Les commandes utiles

| Commande | Effet |
|---|---|
| `mvn compile` | compile `src/main/java` dans `target/classes` |
| `mvn test` | compile, puis exécute les tests |
| `mvn package` | compile, teste, puis crée le `.jar` dans `target/` |
| `mvn clean` | supprime `target/` |
| `mvn clean test` | repart de zéro, puis teste |
| `mvn dependency:tree` | affiche l'arbre des dépendances, transitives comprises |
| `mvn help:effective-pom` | affiche le pom **complet**, avec tout ce qui est hérité |
| `mvn -v` | affiche la version de Maven **et du Java qui le fait tourner** |

---

## 3. Le pom.xml ligne par ligne

### Lire du XML

- `<nom>valeur</nom>` : une case du formulaire et son contenu.
- Des balises dans des balises : des sous-parties.
- **Toute balise ouverte doit être fermée.**
- **Majuscules et minuscules comptent** : `<groupID>` n'est pas `<groupId>`.
- `<!-- ... -->` : un commentaire, ignoré par Maven.

### Le pom de Forge

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">

    <modelVersion>4.0.0</modelVersion>

    <groupId>com.maxime</groupId>
    <artifactId>forge</artifactId>
    <version>0.1.0-SNAPSHOT</version>

    <properties>
        <maven.compiler.release>25</maven.compiler.release>
        <project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>
    </properties>

    <dependencies>
        <dependency>
            <groupId>org.junit.jupiter</groupId>
            <artifactId>junit-jupiter</artifactId>
            <version>6.1.3</version>
            <scope>test</scope>
        </dependency>
    </dependencies>
</project>
```

| Bloc | 🍳 Image | ⚙️ Technique |
|---|---|---|
| `<?xml …?>` | la mention « formulaire officiel » en haut du papier | annonce un fichier XML encodé en UTF-8 |
| `<project xmlns=…>` | le formulaire pré-imprimé de la chaîne de restaurants | la balise racine, plus le lien vers le **schéma** (`.xsd`) qui permet l'autocomplétion. C'est la seule partie qu'on copie-colle. |
| `<modelVersion>` | « fiche au format n°4 » | la version du **format** du fichier : toujours `4.0.0` avec Maven 3. ⚠️ Ce n'est **pas** la version du projet. |
| `groupId`, `artifactId`, `version` | la référence produit : fabricant, nom, version | l'identité du projet (le **GAV**, voir ci-dessous) |
| `<properties>` | les réglages du four | la version de Java ciblée et l'encodage des fichiers |
| `<dependencies>` | la liste de courses | les bibliothèques, chacune avec son GAV et son scope |

### Le GAV : l'identité d'un projet

Chaque bibliothèque au monde est identifiée par trois valeurs :

- **`groupId`** : qui fabrique le projet. Par convention, c'est un nom de domaine **à l'envers** (`com.maxime`, `org.junit.jupiter`). C'est unique au monde, et ça se lit du plus général au plus précis.
- **`artifactId`** : le nom du projet, en minuscules, avec des tirets. Il donne son nom au `.jar` : `forge-0.1.0-SNAPSHOT.jar`.
- **`version`** : au format `MAJEUR.MINEUR.CORRECTIF`.
  - **CORRECTIF** : on corrige un bug, sans rien changer d'autre.
  - **MINEUR** : on ajoute quelque chose, sans rien casser.
  - **MAJEUR** : on casse la compatibilité avec la version précédente.
  - `0.x` veut dire « en développement, rien n'est promis ».
  - **`-SNAPSHOT`** veut dire « version de travail, qui peut encore changer ». Une version sans `-SNAPSHOT` est figée pour toujours.

⚠️ **Deux bibliothèques peuvent porter le même `artifactId`.** Sur Maven Central, `org.eclipse.jdt:junit` est une copie de JUnit 3 datant de 2007, pas le vrai JUnit. Pour choisir le bon résultat :
1. le `groupId` doit être celui du **projet officiel**,
2. la **date de publication** doit être récente,
3. le **numéro de version** doit être propre. Une date collée dans la version, comme `-v20070606`, est suspecte.

### Les properties

- **`maven.compiler.release`** : la version de Java **ciblée**. Le compilateur refuse ce qui n'existe pas encore dans cette version, et produit des `.class` exécutables par toute JVM de cette version ou plus récente. Elle doit être **inférieure ou égale** à la version du JDK qui fait tourner Maven. Dans les vieux projets, tu verras `maven.compiler.source` et `maven.compiler.target` à la place : `release` remplace les deux, en plus strict.
- **`project.build.sourceEncoding`** : sans elle, les accents peuvent être cassés sur une autre machine. Sous Windows, l'encodage par défaut n'a historiquement pas été l'UTF-8.
- **Tes propres variables** : tu déclares `<junit.version>6.1.3</junit.version>`, puis tu écris `${junit.version}` ailleurs dans le fichier.

### Les scopes : où une dépendance est disponible

| Scope | 🍳 Image | ⚙️ Disponible pour… | Exemple |
|---|---|---|---|
| `compile` *(par défaut)* | va dans l'assiette | tout le code, et livré avec l'application | Jackson, Gson |
| `test` | la cuillère du goûteur | **uniquement** `src/test`, jamais livré | JUnit, Mockito |
| `runtime` | servi seulement au moment du repas | l'exécution, mais pas la compilation | un driver JDBC |
| `provided` | fourni par le restaurant | la compilation, mais c'est l'environnement d'exécution qui le fournit | l'API Servlet fournie par Tomcat |

### Le super POM et le lien avec Spring Boot

🍳 Le **règlement de la chaîne de restaurants** : chaque cuisine en hérite automatiquement (où ranger les choses, quels commis sont présents). Toi, tu n'écris que ce qui est propre à ton plat.

⚙️ Ton `pom.xml` hérite d'un pom parent invisible, le **super POM**. Il définit la convention des dossiers et les plugins par défaut. `mvn help:effective-pom` te montre le résultat complet.

> 💡 `spring-boot-starter-parent` est une **franchise** qui ajoute son propre règlement par-dessus : elle a déjà choisi les versions de centaines de bibliothèques. C'est pour ça qu'on n'écrit jamais de `<version>` pour les dépendances Spring.

---

## 4. Le JDK sur ta machine

### LTS ou non-LTS

🍳 Java sort une nouvelle version tous les 6 mois. Tous les deux ans, l'une d'elles est une **LTS** (*Long Term Support*) : comme un téléphone qui reçoit des mises à jour de sécurité pendant des années. Les autres ne sont suivies que jusqu'à la sortie de la suivante.

⚙️ Java 17, 21 et 25 sont des LTS. Java 24 est une version intermédiaire, qui ne reçoit plus de correctifs depuis la sortie de Java 25. **Pour un projet qu'on garde longtemps, on choisit une LTS.** Forge utilise Java 25.

### PATH et JAVA_HOME : deux façons de trouver Java

🍳
- **`PATH`**, c'est un **annuaire** que Windows parcourt de haut en bas quand tu tapes une commande. Le premier qui correspond gagne.
- **`JAVA_HOME`**, c'est une **adresse** que les outils comme Maven consultent directement, sans passer par l'annuaire.

Si les deux ne mènent pas au même endroit, `java` et `mvn` n'utilisent pas le même Java.

⚙️ **L'ordre de priorité** : le dernier réglage appliqué gagne.

| Ordre | Niveau | Remarque |
|---|---|---|
| 1 | Variables **système** Windows | Dans le `Path` système, `%JAVA_HOME%` est remplacé par le `JAVA_HOME` **système**, jamais par celui de l'utilisateur. |
| 2 | Variables **utilisateur** Windows | Le `Path` utilisateur est lu **après** le `Path` système. |
| 3 | `~/.bashrc` (Git Bash uniquement) | Un outil comme SDKMAN peut y réécrire `JAVA_HOME` et `PATH` à chaque ouverture du terminal. |

**Vérifier** :

```bash
java -version
```

```bash
mvn -v
```

Les variables d'environnement ne sont lues **qu'au lancement** d'un programme. Après une modification, il faut fermer et rouvrir les terminaux et l'IDE.

---

## 5. La structure d'un projet et les packages

### Les dossiers

🍳 Chaque tiroir de la cuisine a une fonction. Et le matériel de contrôle qualité n'est jamais rangé avec les plats servis : le goûteur goûte le plat, mais le plat ne contient jamais le goûteur.

⚙️

```
forge/
├── pom.xml
└── src/
    ├── main/
    │   ├── java/          ← le code livré
    │   └── resources/     ← les fichiers non-Java (config, SQL…), copiés tels quels
    └── test/
        ├── java/          ← les tests, jamais livrés
        └── resources/
target/                    ← généré par Maven : on n'y touche jamais, on ne le commite jamais
```

- Le code de `test` **voit** le code de `main`. L'inverse est **faux**.
- Dans IntelliJ : `src/main/java` apparaît en **bleu**, et `src/test/java` en **vert**. Si ce n'est pas le cas, le projet n'est pas chargé comme projet Maven. Fais alors clic droit sur `pom.xml` → **Add as Maven Project**.

### Les packages

🍳 Ce sont les rayons étiquetés du tiroir. L'étiquette sert aussi de **nom de famille** : « la Béchamel du rayon sauces » n'est pas « la Béchamel du rayon desserts ».

⚙️
- **Un package, c'est un dossier.** `com.maxime.forge` correspond à `com/maxime/forge/`.
- **Le vrai nom d'une classe, c'est `package.Classe`.** Par exemple, `java.util.List` et `java.awt.List` ne se confondent pas.
- **La convention** : le package de base est `groupId` + `artifactId`, donc `com.maxime.forge`.
- **La première ligne de chaque fichier** est `package com.maxime.forge;`. Elle doit correspondre **exactement** aux dossiers.
- **Un test est dans le même package que la classe qu'il teste**, même si les dossiers racines diffèrent.

⚠️ **Le package par défaut** (une classe sans ligne `package`) est à proscrire :
- Java **interdit d'importer** une classe du package par défaut depuis un vrai package,
- Spring Boot, lancé depuis le package par défaut, parcourt toutes les classes de toutes les bibliothèques.

---

## 6. Les tests avec JUnit

### L'anatomie d'un test

🍳 Un test est une **fiche de contrôle qualité** : *je prépare*, *je lance*, *je vérifie*. On peut le raconter en une phrase : « **Étant donné** …, **quand** …, **alors** … ».

⚙️ C'est le schéma **Arrange / Act / Assert** :

```java
package com.exemple.shop;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

class PriceTest {

    @Test
    void addsTwentyPercentVat() {
        // Arrange : préparer
        double amount = 100.0;

        // Act : agir
        double result = Price.withVat(amount);

        // Assert : vérifier (attendu, obtenu, marge d'erreur)
        assertEquals(120.0, result, 0.001);
    }
}
```

### Les règles

- **Le nom de la classe finit par `Test`.** Sinon Surefire ne la trouve pas, et il ne prévient pas.
- **Le fichier porte le nom de la classe** (une règle de Java).
- **`@Test` vient de `org.junit.jupiter.api.Test`.** `org.junit.Test` est JUnit 4 : ne mélange jamais les deux.
- **Une méthode de test** : `void`, sans paramètre, pas `private`. `public` n'est pas nécessaire.
- **`import static`** permet d'écrire `assertEquals(...)` au lieu de `Assertions.assertEquals(...)`.
- **`assertEquals(attendu, obtenu)`** : l'ordre compte. S'il est inversé, le message d'erreur sera trompeur.

### Les `double` et la marge d'erreur

Un `double` est une **approximation** : `0.1 + 0.2` donne `0.30000000000000004`. Dès qu'une valeur vient d'un **calcul**, on compare avec une marge : `assertEquals(101.33, result, 0.01)`. Une valeur renvoyée telle quelle, sans calcul, peut se comparer sans marge.

### Nommer un test

On nomme un test d'après le **comportement** vérifié, pas d'après les valeurs utilisées.
- ❌ `hundredEuros()` : on ne sait pas ce qui est vérifié.
- ✅ `addsTwentyPercentVat()` : on sait immédiatement quelle règle est cassée.

**Choisis une forme et garde-la partout.** Forge utilise un verbe à la troisième personne : `returnsLiftedWeightForSingleRep`, `refusesZeroReps`.

**`@DisplayName("…")`** affiche une phrase libre, en français, dans les résultats des tests. Mets-le sur tous les tests d'une classe, ou sur aucun.

### Les versions de JUnit

| Version | Coordonnées | Ce qu'on écrit |
|---|---|---|
| JUnit 3 | `junit:junit:3.x` | la classe `extends TestCase`, les méthodes commencent par `test…` |
| JUnit 4 (2006) | `junit:junit:4.x` | `@Test` importé de `org.junit.Test` |
| JUnit 5 « Jupiter » (2017) | `org.junit.jupiter` | `@Test` importé de `org.junit.jupiter.api.Test` |
| JUnit 6 (2025) | `org.junit.jupiter` | même API que la 5, nécessite Java 17 au minimum |

**L'API et le moteur sont deux choses distinctes** :
- `junit-jupiter-api` contient ce que **tu écris** (`@Test`, `assertEquals`…),
- `junit-jupiter-engine` contient ce qui **exécute** les tests,
- `junit-jupiter` **regroupe les deux**. C'est celui qu'on déclare.

C'est la même idée que **JPA**, l'API, et **Hibernate**, le moteur : on y reviendra au module 5.

### Les pièges

- ⚠️ **Un test vide passe.** JUnit le compte comme réussi.
- ⚠️ **Fais échouer chaque test au moins une fois** (en cassant exprès le code testé) avant de lui faire confiance.
- 💡 **`static` est adapté à un calcul pur**, qui n'a besoin d'aucun autre objet, comme `OneRepMax.estimate`. On verra au module 1 pourquoi ce n'est plus le cas dès qu'une classe dépend d'autres classes.

---

## 7. Git : sauvegarder son travail

🍳 Git, ce sont les **points de sauvegarde d'un jeu vidéo**. Avant de sauvegarder, tu remplis un **sac** avec ce qui doit entrer dans la sauvegarde. Il y a aussi une liste de choses qu'on ne sauvegarde **jamais**.

⚙️

| 🍳 Image | ⚙️ Terme | Commande |
|---|---|---|
| Activer les sauvegardes | créer le dépôt (`.git`) | `git init -b main` |
| Remplir le sac | la *staging area* | `git add <fichier>` ou `git add .` |
| Sauvegarder | un *commit* | `git commit -m "message"` |
| Où j'en suis ? | *status* | `git status` (à lancer tout le temps) |
| Qu'est-ce qui a changé ? | *diff* | `git diff` |
| La liste des sauvegardes | *log* | `git log --oneline` |
| Annuler une modification | *restore* | `git restore <fichier>` |
| Ce qu'on ne sauvegarde jamais | le fichier `.gitignore` | aucune |

**Le `.gitignore` de Forge** : on ignore ce qui est **regénéré** et ce qui est **propre à ta machine**.

```
target/
.idea/
*.iml
```

**Les bonnes pratiques** :
- **un commit = un seul sujet**, pour garder un historique lisible et pouvoir annuler l'un sans toucher à l'autre,
- **un message court qui dit ce que fait le commit** : « Ajoute le modèle : exercices, séries et séances »,
- **terminer chaque fichier texte par un retour à la ligne**. Sinon `git diff` affiche `\ No newline at end of file`,
- un `AM` dans `git status` signifie qu'IntelliJ a ajouté le fichier à Git à sa création (`A`), et qu'il a été modifié depuis (`M`). Le `git add .` final enregistre la dernière version.

---

## 8. Lexique

| Terme | Définition courte |
|---|---|
| JDK / JVM | la boîte à outils de développement / la machine qui exécute le bytecode |
| Bytecode | le code compilé (`.class`), indépendant du système |
| Bibliothèque (`.jar`) | du code tout prêt, écrit par d'autres |
| Maven Central | le dépôt public des bibliothèques Java |
| `.m2` | le cache local des bibliothèques téléchargées |
| Dépendance transitive | une dépendance d'une dépendance |
| GAV | `groupId` + `artifactId` + `version` : l'identité d'un projet |
| Scope | où une dépendance est disponible (`compile`, `test`…) |
| Plugin | l'outil qui exécute une phase Maven |
| Super POM | le pom parent invisible dont tout projet hérite |
| SNAPSHOT | une version de travail, qui peut encore changer |
| LTS | une version de Java maintenue sur le long terme |
| PATH / JAVA_HOME | l'annuaire des commandes / l'adresse de Java pour les outils |
| Package | un dossier, et le nom de famille des classes qu'il contient |
| Arrange / Act / Assert | les trois temps d'un test : préparer, agir, vérifier |
| Commit | un point de sauvegarde Git |
