# TP, module 0 : les fondations

> **Objectif** : mettre en place un projet Java propre, compris de bout en bout, sans aucun assistant de génération.
> **Cours associé** : [module-00-fondations.md](../cours/module-00-fondations.md)
> **État** : ✅ terminé

## Objectifs pédagogiques

À la fin de ce TP, tu sais :
- écrire un `pom.xml` à la main et expliquer chacune de ses lignes,
- vérifier quel Java utilisent ton terminal, Maven et ton IDE, et les aligner,
- respecter la structure Maven et utiliser les packages,
- écrire et lancer des tests JUnit,
- versionner un projet avec Git.

---

## Exercice 0.1 : le projet Maven ✅

**Contexte** : le projet `C:\Dev\projects\forge` est vide. On veut un projet Maven minimal, avec JUnit pour les tests.

**Travail à faire**
1. Ouvre le dossier dans IntelliJ, puis crée `pom.xml` à la racine. Fais ensuite clic droit sur le fichier → **Add as Maven Project**.
2. **Tape** le `pom.xml` toi-même. Seul l'en-tête `<project xmlns=…>` peut être copié-collé.
   - GAV : `com.maxime` / `forge` / `0.1.0-SNAPSHOT`
   - Java : `maven.compiler.release`
   - Encodage : UTF-8
   - Dépendance : `org.junit.jupiter:junit-jupiter`, dernière version sur central.sonatype.com, avec le scope adapté

**Critères de validation**
- [x] `mvn dependency:tree` affiche `com.maxime:forge:jar:0.1.0-SNAPSHOT` en première ligne
- [x] JUnit apparaît avec `:test`, suivi de ses dépendances transitives
- [x] `BUILD SUCCESS`

**🔨 Casse-le exprès**
1. Supprime une balise fermante, lance la commande et lis l'erreur.
2. Mets une version de JUnit inexistante (`99.0.0`). Où Maven est-il allé chercher ?
3. Lance `mvn help:effective-pom` et repère `src/main/java` et `maven-surefire-plugin`.

---

## Exercice 0.2 : l'environnement Java ✅

**Contexte** : plusieurs JDK cohabitent sur la machine. `java` et `mvn` n'utilisent pas forcément le même.

**Travail à faire**
1. Installe un **JDK 25 LTS** (Eclipse Temurin) via IntelliJ : **File → Project Structure → SDK → Add SDK → Download JDK**.
2. Fais pointer les `JAVA_HOME` système et utilisateur vers ce JDK.
3. Nettoie le `PATH` : retire les entrées qui passent devant, et répare les entrées mal formées.
4. Dans Git Bash, désactive l'initialisation de SDKMAN dans `~/.bashrc` (en commentant les lignes, sans les supprimer).
5. Passe `maven.compiler.release` à `25`, **en dernier**.

**Critères de validation**
- [x] `java -version` affiche 25, après réouverture du terminal
- [x] `mvn -v` affiche `Java version: 25…`
- [x] IntelliJ utilise le même JDK 25 comme SDK du projet

---

## Exercice 0.3 : les dossiers, les packages et le premier test ✅

**Contexte** : première vraie règle de Forge, le **1RM estimé** (formule d'Epley).

**Travail à faire**
1. Crée la structure `src/main/java`, `src/main/resources`, `src/test/java`, puis le package `com.maxime.forge` dans `main` et dans `test`.
2. Crée `OneRepMax` avec `public static double estimate(double weightKg, int reps)` :
   - si `reps == 1` : renvoie `weightKg`,
   - sinon : `weightKg * (1 + reps / 30.0)`.
3. Crée `OneRepMaxTest`, avec un `@DisplayName` sur chaque test :

| Test | Entrée | Attendu |
|---|---|---|
| `returnsLiftedWeightForSingleRep` | 100 kg × 1 | `100.0` |
| `appliesEpleyFormulaFor8Reps` | 80 kg × 8 | `101.33` (marge `0.01`) |
| `appliesEpleyFormulaFor6Reps` | 85 kg × 6 | `102.0` (marge `0.01`) |

**Critères de validation**
- [x] Les classes sont dans `com.maxime.forge`, pas dans le package par défaut
- [x] `mvn test` affiche `Tests run: 3, Failures: 0` et `BUILD SUCCESS`

**🔨 Casse-le exprès**
1. Remplace `30.0` par `30`. Quels tests échouent, et que dit le message ?
2. Retire la marge du test 80 × 8.
3. Renomme la classe de test en `OneRepMaxCheck`. Combien de tests s'exécutent ?
4. Change la ligne `package` du test en `package com.maxime;`.

---

## Exercice 0.4 : versionner avec Git ✅

**Travail à faire**
1. `git init -b main`
2. Crée le `.gitignore` (`target/`, `.idea/`, `*.iml`), puis vérifie avec `git status` que ces éléments ont disparu.
3. `git add .`, puis `git commit -m "Initialise le projet Maven avec le calcul du 1RM"`

**Critères de validation**
- [x] `git log --oneline` affiche 1 commit, sur `main`
- [x] `git status` est propre, et `target/` et `.idea/` ne sont pas suivis

**🔨 Casse-le exprès**
1. Modifie `OneRepMax`, puis lance `git status` et `git diff`. Annule ensuite avec `git restore`.
2. Lance `mvn test`, puis `git status` : `target/` n'apparaît pas.
