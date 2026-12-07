# Module 0 : les fondations

> **Objectif** : mettre en place un projet Java propre, compris de bout en bout, sans aucun assistant de génération.
> **État** : ✅ terminé

## Objectifs pédagogiques

À la fin de ce module, tu sais :
- écrire un `pom.xml` à la main et expliquer chacune de ses lignes,
- vérifier quel Java utilisent ton terminal, Maven et ton IDE, et les aligner,
- respecter la structure Maven et utiliser les packages,
- écrire et lancer des tests JUnit,
- versionner un projet avec Git.

## Les étapes

| Étape | Cours | TP | État |
|---|---|---|---|
| 1. Maven et le `pom.xml` | [Cours](01-maven/cours.html) | [TP](01-maven/tp.html) | ✅ |
| 2. L'environnement Java | [Cours](02-environnement-java/cours.html) | [TP](02-environnement-java/tp.html) | ✅ |
| 3. La structure du projet et les tests | [Cours](03-structure-et-tests/cours.html) | [TP](03-structure-et-tests/tp.html) | ✅ |
| 4. Git | [Cours](04-git/cours.html) | [TP](04-git/tp.html) | ✅ |

## Lexique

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
