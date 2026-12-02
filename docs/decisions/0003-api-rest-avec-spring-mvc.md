# 0003. Exposer Forge par une API REST, avec Spring MVC

- Statut : Accepté
- Date : 2026-11-25

## Contexte

Forge range ses exercices, ses séances et ses séries dans PostgreSQL, mais on ne peut s'en servir qu'en lançant le
scénario de démo. L'application mobile React Native (module 8) devra lire et écrire ces données depuis la salle, à
travers le réseau. Il faut donc ouvrir le cœur de Forge au monde extérieur, avec un contrat stable que l'application
mobile pourra suivre.

## Options envisagées

**1. Une API REST en JSON, avec Spring MVC**

- Avantage : le standard le plus répandu. Chaque client (navigateur, `curl`, application mobile) sait parler HTTP et
  JSON, et Spring MVC est le module web historique de Spring, celui qu'on rencontre dans la plupart des projets.
- Avantage : un modèle simple, une requête traitée par un thread, qui s'accorde avec JPA et ses transactions.
- Inconvénient : un thread bloqué par requête en attente. Sans importance pour une application à un seul utilisateur.

**2. Une API REST avec Spring WebFlux (programmation réactive)**

- Avantage : beaucoup de connexions simultanées avec peu de threads.
- Inconvénient : un modèle de programmation plus difficile, et JPA reste bloquant : il faudrait changer d'accès aux
  données (R2DBC). Une complexité sans besoin réel dans Forge.

**3. GraphQL**

- Avantage : le client choisit exactement les champs qu'il reçoit.
- Inconvénient : un schéma, un outillage et des pièges de plus (dont un problème N+1 propre à GraphQL), pour un seul
  client dont on maîtrise les besoins.

## Décision

Forge expose une API REST en JSON, écrite avec Spring MVC (`spring-boot-starter-webmvc`). Les URL commencent par
`/api`. Les entités ne sortent jamais telles quelles : chaque réponse passe par un DTO, un `record` dédié au contrat de
l'API. `spring.jpa.open-in-view` est désactivé.

## Conséquences

**Positif**

- L'application devient utilisable sans le scénario de démo, avec `curl`, puis avec l'application mobile.
- Le contrat JSON est séparé des entités : on peut renommer un attribut ou réorganiser une entité sans casser
  l'application mobile.
- Sans `open-in-view`, une collection paresseuse oubliée provoque une erreur visible dès les tests, au lieu de requêtes
  cachées pendant l'écriture de la réponse.

**Négatif**

- Chaque réponse demande un DTO et sa conversion : un peu de code en plus.
- Le service doit charger tout ce que la réponse affiche avant la fin de sa transaction (avec `JOIN FETCH`, par
  exemple).

**À faire**

- Gérer les erreurs de façon uniforme (codes HTTP, format des messages d'erreur) : étape 3 du module 5.
- Sécuriser l'API avant sa mise en ligne : module 6.
