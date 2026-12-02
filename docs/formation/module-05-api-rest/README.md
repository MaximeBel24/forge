# Module 5 : l'API REST avec Spring MVC

> **Objectif** : ouvrir Forge au monde extérieur. Une API REST en JSON, que tu peux appeler avec `curl` aujourd'hui, et que l'application mobile appellera demain. Tu sauras ce qui circule vraiment sur le réseau, et ce que Spring MVC fait à ta place entre la requête HTTP et ton service.
> **État** : ✅ terminé

## Objectifs pédagogiques

À la fin de ce module, tu sais :
- lire une requête et une réponse HTTP brutes : verbe, URL, en-têtes, code de statut, corps,
- expliquer le trajet d'une requête dans Spring MVC, du serveur Tomcat jusqu'à ton controller,
- écrire des controllers REST qui lisent et écrivent des ressources,
- séparer le contrat JSON de tes entités grâce aux DTO,
- valider les données reçues avant qu'elles n'atteignent ton domaine,
- renvoyer des erreurs claires et uniformes, avec le bon code HTTP.

## Les étapes

| Étape | Cours | TP | État |
|---|---|---|---|
| 1. HTTP et les premiers endpoints : Spring MVC, les controllers en lecture, les DTO de réponse | [Cours](01-premiers-endpoints/cours.html) | [TP](01-premiers-endpoints/tp.html) | ✅ |
| 2. Écrire par l'API : `POST`, les DTO de requête, la validation | [Cours](02-ecrire-par-l-api/cours.html) | [TP](02-ecrire-par-l-api/tp.html) | ✅ |
| 3. Les erreurs : les codes HTTP, `ProblemDetail` et `@RestControllerAdvice` | [Cours](03-gestion-des-erreurs/cours.html) | [TP](03-gestion-des-erreurs/tp.html) | ✅ |

Tout le travail se fait sur la branche `module-05-api-rest`, et le module se termine par une pull request. Le choix de l'API REST est expliqué dans l'[ADR 0003](../../decisions/0003-api-rest-avec-spring-mvc.md).

Les supports de ce module sont des pages HTML : ouvre-les dans ton navigateur (dans IntelliJ, clic droit sur le fichier → **Open In** → **Browser**).

## Bilan

**Ce que tu as construit :**
- [x] une API REST de 7 endpoints : lister, chercher, lire et créer des exercices ; lire et démarrer une séance, y noter des séries, la terminer
- [x] des DTO de réponse et de requête, séparés des entités : aucune entité ne sort de l'API
- [x] le chargement complet d'une séance par le service (`JOIN FETCH`), avec `open-in-view` désactivé
- [x] la validation des requêtes (`@Valid`), en plus des règles du domaine
- [x] le bon code HTTP pour chaque cas : `200`, `201` et `Location`, `400`, `404`, `409`, `500`
- [x] un guichet central des erreurs, au format `ProblemDetail`, qui désigne les champs fautifs et ne laisse fuir aucun détail technique

**Le code à la fin du module** : 66 tests. Forge se pilote entièrement par HTTP, sur le port 8090 : une séance de salle se démarre, se complète et se termine avec `curl`, sans le scénario de démo.

**Et pour le module 6** : l'API complète. Des règles métier plus riches, des statistiques de progression en SQL avancé, des tests contre un PostgreSQL jetable avec Testcontainers, et la sécurité, avant la mise en ligne du module 7.

## Lexique

| Terme | Définition courte |
|---|---|
| HTTP | le protocole des échanges web : une requête du client, une réponse du serveur, en texte |
| Verbe (méthode) HTTP | l'action demandée : `GET` lire, `POST` créer, `PUT` remplacer, `DELETE` supprimer |
| Code de statut | le nombre qui résume la réponse : `200` OK, `404` introuvable, `500` erreur du serveur… |
| En-tête (*header*) | une information sur l'échange, au format `Nom: valeur` (`Content-Type: application/json`) |
| JSON | le format texte des données échangées : objets `{}`, tableaux `[]`, textes, nombres |
| REST | un style d'API : des ressources désignées par des URL, manipulées avec les verbes HTTP |
| Endpoint | un couple verbe + URL que l'API sait traiter (`GET /api/exercises`) |
| Spring MVC | le module web de Spring : il transforme une requête HTTP en appel de méthode Java |
| `DispatcherServlet` | l'aiguilleur de Spring MVC : il reçoit chaque requête et choisit la méthode à appeler |
| Tomcat embarqué | le serveur web lancé par Spring Boot, à l'intérieur de ton application |
| `@RestController` | une classe dont les méthodes répondent à des requêtes HTTP, en JSON |
| `@PathVariable` / `@RequestParam` | une valeur lue dans le chemin (`/exercises/{id}`) / dans les paramètres (`?search=dév`) |
| `ResponseEntity` | une réponse complète : code de statut, en-têtes et corps |
| DTO | un objet dédié au transport des données : le contrat de l'API, séparé des entités |
| Jackson | la bibliothèque qui convertit les objets Java en JSON, et inversement |
| `open-in-view` | le réglage qui garde la session Hibernate ouverte pendant toute la requête HTTP. Désactivé dans Forge |
| MockMvc | l'outil de test qui simule des requêtes HTTP sur l'application, sans vrai réseau |
| `@RequestBody` | le paramètre de controller rempli avec le corps JSON de la requête |
| `201 Created` et `Location` | le code d'une création réussie, et l'en-tête qui donne l'adresse de la nouvelle ressource |
| `415 Unsupported Media Type` | le refus d'un corps dont le `Content-Type` n'est pas accepté |
| Jakarta Validation | la spécification des annotations de validation (`@NotNull`, `@Min`…). Hibernate Validator en est l'implémentation |
| `@Valid` | l'annotation qui déclenche la validation d'un paramètre avant l'appel de la méthode |
| `@NotBlank` | refuse un texte `null`, vide ou fait d'espaces |
| `MethodArgumentNotValidException` | l'exception levée par Spring quand une validation échoue : elle donne un `400` |
| `409 Conflict` | la requête est valide, mais l'état actuel l'interdit (un nom déjà pris, une séance terminée) |
| `ProblemDetail` (RFC 9457) | le format standard d'une réponse d'erreur : `status`, `title`, `detail`, `instance`, en `application/problem+json` |
| `@RestControllerAdvice` | une classe qui traite les exceptions de tous les controllers |
| `@ExceptionHandler` | la méthode qui fabrique la réponse pour un type d'exception |
| `ResponseEntityExceptionHandler` | la classe de Spring qui traduit déjà en `ProblemDetail` les erreurs détectées par Spring MVC |
| Logger (SLF4J) | l'outil qui écrit les messages du programme, avec la date, le niveau et la pile d'appels |
