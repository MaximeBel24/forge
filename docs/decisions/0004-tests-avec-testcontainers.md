# 0004. Tester contre un PostgreSQL jetable, avec Testcontainers

- Statut : Accepté
- Date : 2026-12-02

## Contexte

Les tests d'intégration de Forge utilisent la base `forge_test`, dans le conteneur Docker Compose du poste de
développement. Deux problèmes sont apparus :

- deux suites lancées en même temps se partagent cette base : chacune vide les tables de l'autre, et des dizaines de tests
  échouent sans raison apparente (vécu le 2026-12-02, puis reproduit sur deux copies du projet),
- les tests dépendent de la machine : il faut lancer la base, créer `forge_test`, et avoir un fichier `.env`. Le serveur
  d'intégration continue du module 7 n'aura rien de tout ça.

## Options envisagées

**1. Garder la base `forge_test` partagée**

- Avantage : rien à changer, et aucun conteneur à démarrer.
- Inconvénient : les deux problèmes ci-dessus restent entiers.

**2. Une base en mémoire (H2)**

- Avantage : très rapide, sans Docker.
- Inconvénient : ce n'est pas PostgreSQL. Les migrations, les types (`numeric`, `uuid`) et le SQL avancé du module se
  comporteraient autrement : les tests pourraient passer, et la production échouer.

**3. Testcontainers**

- Avantage : chaque suite démarre son propre PostgreSQL 18, la même version qu'en production, et le supprime à la fin.
- Avantage : ni `.env` ni base à préparer. Docker suffit, y compris sur le serveur d'intégration continue.
- Inconvénient : quelques secondes de démarrage, et Docker obligatoire pour lancer les tests.

## Décision

Les tests d'intégration utilisent Testcontainers, avec un seul conteneur `postgres:18` partagé par toute la suite. Une
annotation `@IntegrationTest` regroupe la configuration commune. Hors de Testcontainers, l'adresse de la base de test est
volontairement injoignable.

## Conséquences

**Positif**

- Les données de deux suites ne se mélangent plus.
- Les tests se lancent sur n'importe quelle machine qui a Docker.
- Aucun test ne peut toucher la base de développement par erreur : l'adresse par défaut ne mène nulle part, et le
  garde-fou `current_database()` reste en place.

**Négatif**

- Sans Docker, les tests d'intégration ne démarrent pas. Les tests unitaires, eux, n'en ont pas besoin.
- Testcontainers télécharge deux images à la première utilisation (`postgres:18` et `testcontainers/ryuk`).

**À faire**

- Utiliser la même configuration dans l'intégration continue : module 7.
