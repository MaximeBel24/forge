# Cours, module 0, étape 3 : la structure du projet et les tests

> Les dossiers Maven, les packages, et l'anatomie d'un test JUnit.
> TP associé : [tp.md](tp.md) · Sommaire du module : [README.md](../README.md)

## 1. La structure d'un projet et les packages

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

## 2. Les tests avec JUnit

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

C'est la même idée que **JPA**, l'API, et **Hibernate**, le moteur : on y reviendra au module 4.

### Les pièges

- ⚠️ **Un test vide passe.** JUnit le compte comme réussi.
- ⚠️ **Fais échouer chaque test au moins une fois** (en cassant exprès le code testé) avant de lui faire confiance.
- 💡 **`static` est adapté à un calcul pur**, qui n'a besoin d'aucun autre objet, comme `OneRepMax.estimate`. On verra au module 1 pourquoi ce n'est plus le cas dès qu'une classe dépend d'autres classes.
