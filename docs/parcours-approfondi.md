# Le parcours approfondi : JDBC complet et serveur HTTP à la main

> En novembre 2026, Forge passe directement à Spring Boot. Ce qui restait du parcours « tout à la main » est mis de côté sur la branche **`parcours-approfondi`**, pour pouvoir y revenir un jour et découvrir ces notions plus en détail.
> Ce document décrit ce qui est déjà fait, ce qui reste, et comment reprendre.

## Pourquoi ce parcours existe

Chaque outil de Spring règle un problème précis. Le parcours approfondi consiste à **construire ces mécanismes soi-même**, avant de les confier à Spring :

| Ce que tu construis à la main | Ce que Spring fait à ta place |
|---|---|
| Un repository JDBC complet, avec ses transactions | Spring Data JPA, `@Transactional` |
| Un serveur HTTP, ses routes et son JSON | Spring MVC, Tomcat, Jackson |

Les modules 0 et 1, et les étapes 1 à 5 du module 2, sont faits. Ils ont déjà couvert l'essentiel : l'injection de dépendances, puis JDBC jusqu'à un repository complet et testé.

## Comment reprendre

```bash
git switch parcours-approfondi
```

```bash
docker compose up -d
```

⚠️ **Le projet ne compile pas à la reprise** : `JdbcSessionRepository` est un brouillon inachevé (la méthode `toSession`, notamment). C'est le premier travail à faire.

Cette branche est un **parcours parallèle** : elle part de la fin de l'étape 5 du module 2, et n'a pas vocation à être fusionnée dans `main`, qui contient la version Spring Boot de Forge.

---

## Module 2 : ce qui reste

### Étape 6 : `JdbcSessionRepository`, séances, séries et transactions (en cours)

Le cours et le TP sont rédigés : [cours](module-02-postgresql-et-jdbc/06-jdbc-session-repository/cours.md) et [TP](module-02-postgresql-et-jdbc/06-jdbc-session-repository/tp.md).

**Déjà fait :**
- le constructeur de reconstitution de `WorkoutSession` (id, date, type, statut, séries), qui range sa propre copie de la liste.

**Reste à faire :**
- terminer `JdbcSessionRepository` : `save` dans une transaction (*upsert* de la séance, puis remplacement des séries en *batch*), `findById`, `findAll`, et les méthodes privées `toSession` et `findSets` (avec un `JOIN` sur `exercises`),
- les 6 tests d'intégration de `JdbcSessionRepositoryTest`, dont celui qui prouve l'annulation de la transaction (objectif : `Tests run: 32`),
- les 5 expériences du « casse-le exprès ».

### Étape 7 : la bascule, l'injection SQL et la pull request (prévue, non rédigée)

1. **La bascule en une ligne** : dans `Main`, remplacer les repositories en mémoire par `JdbcExerciseRepository` et `JdbcSessionRepository`, avec `ConnectionFactory.fromEnvironment()`. Les services ne changent pas d'une ligne : c'est l'aboutissement du module 1.
2. **Les données survivent** : lancer `Main` deux fois, et constater que la séance du premier lancement est toujours là. Ajuster le scénario en conséquence (les exercices existent déjà au second lancement).
3. **Casse-le exprès, l'injection SQL** : écrire une méthode `findByName` qui construit sa requête **par concaténation**, puis lui passer le nom `' OR '1'='1`. Constater qu'elle renvoie tous les exercices. Recommencer avec `'; DROP TABLE set_entries; --` sur la base de test. Puis corriger avec un paramètre `?`, et comprendre pourquoi le driver rend l'attaque impossible.
4. **La pull request du module** : ouvrir la PR, la relire dans GitHub, la fusionner.

---

## Module 3 : le serveur HTTP à la main (prévu, non rédigé)

**Objectif** : comprendre ce que fait Spring MVC en le construisant soi-même : écouter un port, lire une requête HTTP, appeler le bon code, transformer les objets en JSON et inversement, renvoyer le bon code de statut.

**L'outil** : `com.sun.net.httpserver.HttpServer`, un petit serveur HTTP fourni avec le JDK, sans aucune dépendance.

| Étape | Contenu |
|---|---|
| 1. HTTP brut | L'anatomie d'une requête (méthode, chemin, en-têtes, corps) et d'une réponse (code de statut, en-têtes, corps). Observer de vrais échanges avec `curl -v`. Un premier serveur qui répond sur `GET /health`. |
| 2. Lire | `GET /exercises` : la liste en JSON, écrit à la main, avec l'en-tête `Content-Type`. `GET /exercises/{id}` : découper le chemin à la main, et répondre 404 si l'exercice n'existe pas. |
| 3. Écrire | `POST /exercises` : lire le corps de la requête, le transformer en objet (d'abord à la main, puis avec Jackson pour comparer), valider, répondre 201 avec l'en-tête `Location`, ou 400 si le corps est invalide. |
| 4. Le routage et les erreurs | Une petite table de routes faite main, le 405 (méthode non autorisée), et la transformation des exceptions en réponses JSON d'erreur. |
| 5. L'assemblage | Brancher le serveur sur les services et les repositories JDBC, au point d'assemblage. Casse-le exprès : un JSON mal formé, un serveur sans gestion d'erreur, un identifiant invalide dans le chemin. |

**Ce que Spring remplacera ensuite :**

| Construit à la main | Équivalent Spring |
|---|---|
| `HttpServer`, l'écoute du port | Tomcat, intégré à Spring Boot |
| La table de routes, le découpage du chemin | `DispatcherServlet`, `@GetMapping`, `@PathVariable` |
| Le JSON écrit ou lu à la main | Jackson, appliqué automatiquement |
| Les codes de statut et en-têtes | `ResponseEntity`, `@ResponseStatus` |
| La transformation des exceptions | `@RestControllerAdvice`, `ProblemDetail` |
| La validation du corps | Bean Validation, `@Valid` |
