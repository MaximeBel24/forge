# TP, module 0, étape 1 : le projet Maven

> Cours associé : [cours.md](cours.md) · Sommaire du module : [README.md](../README.md)
> État : ✅ terminé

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

