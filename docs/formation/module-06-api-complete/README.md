# Module 6 : l'API complète

> **Objectif** : faire de Forge une API prête pour la salle. Des tests qui tournent partout, des règles métier plus justes, des statistiques de progression calculées en SQL, et une porte d'entrée fermée à clé avant la mise en ligne du module 7.
> **État** : 🔄 étape 3 en cours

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
| 2. Les règles métier : une migration sur des données existantes, la liste des séances, corriger une série | [Cours](02-regles-metier/cours.html) | [TP](02-regles-metier/tp.html) | ✅ |
| 3. Les statistiques en SQL avancé : renommer la base, fonctions de fenêtre, index, `EXPLAIN ANALYZE`, et `git bisect` | [Cours](03-statistiques-sql/cours.html) | [TP](03-statistiques-sql/tp.html) | 🔄 |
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
| `ALTER TABLE … RENAME` | renommer une table, une colonne, un index ou une contrainte, sans copier aucune donnée |
| `ddl-auto: validate` | Hibernate compare les entités au schéma au démarrage, et refuse de démarrer s'il manque une table ou une colonne |
| `date_trunc` | ramène une date au début de sa semaine, de son mois… ; renvoie un horodatage, d'où le `::date` |
| `generate_series` | fabrique une suite de valeurs, par exemple tous les lundis d'une période |
| CTE (`WITH`) | un résultat intermédiaire nommé, utilisable ensuite comme une table |
| Fonction de fenêtre (`OVER`) | calcule une valeur pour chaque ligne à partir de lignes voisines, sans les fusionner |
| Cadre (`ROWS BETWEEN`) | les lignes de la fenêtre prises en compte autour de la ligne courante ; par défaut, du début jusqu'à elle |
| Moyenne mobile | la moyenne des dernières valeurs, ici des quatre dernières semaines |
| `lag` / `lead` | la valeur de la ligne précédente / suivante dans la fenêtre |
| `EXPLAIN ANALYZE` | exécute vraiment la requête, et affiche son plan avec les vrais temps |
| Plan d'exécution | la façon dont PostgreSQL a choisi d'exécuter une requête : un arbre de nœuds |
| `Seq Scan` | lire toute la table, ligne par ligne |
| `Index Scan` / `Bitmap Index Scan` | passer par un index pour n'aller qu'aux lignes voulues |
| Index B-tree | une structure triée par valeur, qui donne l'adresse des lignes ; PostgreSQL n'en crée pas pour les clés étrangères |
| Sélectivité | la part des lignes qu'une condition garde ; un index aide quand elle est faible |
| `ANALYZE` | met à jour les statistiques dont le planificateur se sert pour choisir un plan |
| `git bisect` | la recherche dichotomique du commit qui a introduit un bug |
| `git bisect run` | la même recherche, automatique : un script juge chaque commit (0 bon, 1 mauvais, 125 sauté) |
| `git revert` | crée un nouveau commit qui défait un commit précédent, sans réécrire l'histoire |
