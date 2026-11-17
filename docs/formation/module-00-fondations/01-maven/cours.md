# Cours, module 0, étape 1 : Maven

> Ce qui se passe quand un programme Java tourne, le rôle de Maven, et le `pom.xml` ligne par ligne.
> TP associé : [tp.md](tp.md) · Sommaire du module : [README.md](../README.md)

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
