# Module 6 : l'API complète

> **Objectif** : faire de Forge une API prête pour la salle. Des tests qui tournent partout, des règles métier plus justes, des statistiques de progression calculées en SQL, et une porte d'entrée fermée à clé avant la mise en ligne du module 7.
> **État** : 🔄 étape 2 en cours

## Objectifs pédagogiques

À la fin de ce module, tu sais :
- lancer tes tests contre un PostgreSQL jetable, identique à celui de la production,
- ajouter une règle métier et une migration sur une base qui contient déjà des données,
- écrire des statistiques en SQL avancé, lire un plan d'exécution et choisir un index,
- retrouver automatiquement le commit qui a introduit un bug, et nettoyer l'historique d'une branche,
- sécuriser une API avec Spring Security.

## Les étapes

| Étape | Cours | TP | État |
|---|---|---|---|
| 1. Testcontainers : un PostgreSQL jetable pour les tests | [Cours](01-testcontainers/cours.html) | [TP](01-testcontainers/tp.html) | ✅ |
| 2. Les règles métier : une migration sur des données existantes, la liste des séances, corriger une série | [Cours](02-regles-metier/cours.html) | [TP](02-regles-metier/tp.html) | 🔄 |
| 3. Les statistiques en SQL avancé : fonctions de fenêtre, index, `EXPLAIN ANALYZE`, et `git bisect` | | | ⏳ |
| 4. La sécurité : Spring Security, et `git rebase -i` avant la pull request | | | ⏳ |

Tout le travail se fait sur la branche `module-06-api-complete`, et le module se termine par une pull request. Le choix de Testcontainers est expliqué dans l'[ADR 0004](../../decisions/0004-tests-avec-testcontainers.md).

## Lexique

| Terme | Définition courte |
|---|---|
| Testcontainers | la bibliothèque qui démarre de vrais conteneurs Docker pendant les tests, et les supprime à la fin |
| `@ServiceConnection` | l'annotation qui branche Spring Boot sur un conteneur : adresse, utilisateur, mot de passe |
| `@TestConfiguration` | une configuration réservée aux tests, à importer explicitement |
| Annotation composée | une annotation qui en regroupe plusieurs (`@IntegrationTest`) |
| Ryuk | le petit conteneur de Testcontainers qui supprime les autres, même si les tests s'arrêtent brutalement |
| Contexte Spring (en test) | l'application démarrée pour des tests, gardée en cache pour ceux qui ont la même configuration |
| Situation de concurrence | deux requêtes simultanées qui passent toutes deux une vérification, parce qu'aucune ne voit encore l'autre |
| Index unique partiel | un index unique limité aux lignes qui respectent une condition (`WHERE status = 'IN_PROGRESS'`) |
| Migration de données | une migration qui corrige les lignes existantes, avant d'ajouter une contrainte |
| `pg_dump` | la commande PostgreSQL qui sauvegarde une base dans un fichier SQL |
| `PUT` | le verbe HTTP qui remplace une ressource par celle du corps |
| `Pageable` / `Slice` | la page demandée / la page obtenue, qui sait s'il y a une suite |
| `SELECT new …` | une requête JPQL qui construit directement un `record` |
