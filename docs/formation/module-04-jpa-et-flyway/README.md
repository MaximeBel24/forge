# Module 4 : JPA, Hibernate, Spring Data et Flyway

> **Objectif** : laisser Hibernate écrire le SQL courant, confier l'évolution du schéma à Flyway, et ranger enfin les séances en base, avec leurs transactions. Tu sauras ce que ces outils font à ta place, puisque tu as écrit ce code à la main au module 2.
> **État** : ✅ terminé

## Objectifs pédagogiques

À la fin de ce module, tu sais :
- expliquer la différence entre JPA, Hibernate et Spring Data,
- faire évoluer un schéma avec des migrations Flyway,
- transformer une classe en entité, sans renoncer à l'encapsulation,
- obtenir un repository en déclarant seulement une interface,
- ranger un agrégat complet (une séance et ses séries), dans une transaction,
- écrire des requêtes sur mesure, repérer le problème N+1 et te protéger de l'injection SQL.

## Les étapes

| Étape | Cours | TP | État |
|---|---|---|---|
| 1. Flyway et la première entité : les migrations, `Exercise` en JPA, le repository Spring Data | [Cours](01-flyway-et-premiere-entite/cours.html) | [TP](01-flyway-et-premiere-entite/tp.html) | ✅ |
| 2. L'agrégat séance : `WorkoutSession` et ses séries en base, `@Transactional` | [Cours](02-agregat-seance/cours.html) | [TP](02-agregat-seance/tp.html) | ✅ |
| 3. Les requêtes sur mesure : le problème N+1, `@Query` en JPQL, la recherche, l'injection SQL | [Cours](03-requetes-sur-mesure/cours.html) | [TP](03-requetes-sur-mesure/tp.html) | ✅ |

Tout le travail se fait sur la branche `module-04-jpa-et-flyway`, et le module se termine par une pull request.

## Bilan

**Ce que tu sais faire maintenant :**
- [x] versionner un schéma avec Flyway : les migrations numérotées, le *baseline* d'une base existante, et la règle d'or (on ne modifie jamais une migration appliquée)
- [x] expliquer qui fait quoi entre JPA, Hibernate et Spring Data
- [x] transformer une classe en entité sans renoncer à l'encapsulation, et laisser `ddl-auto: validate` vérifier le mapping au démarrage
- [x] obtenir un repository en déclarant une interface : requêtes dérivées et `@Query` en JPQL
- [x] ranger un agrégat complet : une entité racine, des valeurs `@Embeddable` dans une `@ElementCollection` ordonnée
- [x] expliquer le chargement paresseux, le contexte de persistance et le *dirty checking*, et lire une `LazyInitializationException`
- [x] faire de chaque cas d'utilisation une transaction avec `@Transactional`, et savoir quand elle valide ou annule
- [x] repérer un problème N+1 dans le SQL généré, et choisir le bon remède
- [x] garder une règle métier à un seul endroit, et rendre l'injection SQL impossible avec des paramètres

**Le code à la fin du module** : 44 tests. Les exercices, les séances et leurs séries sont rangés dans PostgreSQL. Flyway garde le schéma, Hibernate écrit le SQL, et chaque opération de `WorkoutService` est une transaction. Le code de production ne contient plus aucune requête SQL écrite à la main. Les faux repositories, eux, servent toujours aux tests unitaires.

**Et pour le module 5** : Forge s'ouvre au monde. Une API REST avec Spring MVC (controllers, DTO, validation, gestion des erreurs), un passage « sous le capot » de HTTP avec `curl -v`, et `spring.jpa.open-in-view` désactivé, pour que les erreurs de chargement restent visibles.

## Lexique

| Terme | Définition courte |
|---|---|
| ORM | le mapping objet-relationnel : la traduction automatique entre objets et tables |
| JPA (*Jakarta Persistence*) | la spécification : les annotations et interfaces standard de la persistance en Java |
| Hibernate | l'implémentation de JPA : le moteur qui génère et exécute le SQL |
| Spring Data JPA | la couche qui génère les repositories à partir d'interfaces |
| Migration | un fichier SQL numéroté qui fait évoluer le schéma |
| `flyway_schema_history` | la table où Flyway note les migrations appliquées |
| *Baseline* | le point de départ déclaré pour une base qui existait avant Flyway |
| Checksum | l'empreinte d'une migration, qui détecte toute modification après son exécution |
| `ddl-auto` | ce qu'Hibernate a le droit de faire sur le schéma. Avec Flyway : `validate` |
| Entité (`@Entity`) | une classe liée à une table, identifiée par `@Id` |
| Requête dérivée | une requête déduite du nom d'une méthode de repository (`findByName`) |
| `merge` | l'opération JPA qui enregistre ou remplace un objet : un `SELECT`, puis un `INSERT` ou un `UPDATE` |
| `getMostSpecificCause()` | la méthode qui remonte jusqu'à l'erreur d'origine dans une chaîne d'exceptions |
| Agrégat, racine | un groupe d'objets rangé d'un bloc, et l'objet par lequel on y accède toujours (`WorkoutSession`) |
| Valeur (`@Embeddable`) | un objet sans identité, défini par ses valeurs, qui vit et meurt avec son propriétaire (`SetEntry`) |
| `@ElementCollection` | une collection de valeurs, rangée dans sa propre table |
| `@OrderColumn` | la colonne qui garde la position de chaque élément d'une `List` |
| Chargement paresseux (*lazy*) | une collection lue en base au premier accès seulement |
| `LazyInitializationException` | l'accès à une collection paresseuse après la fermeture de la session |
| Contexte de persistance | les entités suivies par la session Hibernate en cours : une par transaction |
| *Dirty checking* | la comparaison de chaque entité à sa photo, qui génère les `UPDATE` |
| *Flush* | l'envoi du SQL en attente à la base, au plus tard avant le `COMMIT` |
| Transaction | un groupe de requêtes validé (`COMMIT`) ou annulé (`ROLLBACK`) en entier |
| `@Transactional` | l'annotation qui fait d'une méthode une transaction, grâce à un proxy |
| Proxy | l'objet que Spring place devant un bean, pour ajouter un comportement autour de ses méthodes |
| Problème N+1 | une requête pour une liste, puis une requête de plus par élément de la liste |
| `JOIN FETCH` | la jointure JPQL qui remplit une collection dans la même requête |
| `@EntityGraph` | l'annotation qui précise, sur une méthode de repository, les attributs à charger tout de suite |
| JPQL | le langage de requête de JPA : du SQL écrit sur les classes et leurs attributs |
| `@Query` | l'annotation qui donne sa requête à une méthode de repository, en JPQL ou en SQL natif (`nativeQuery = true`) |
| Paramètre nommé | un trou dans la requête (`:exerciseId`), dont la valeur est envoyée à part |
| Injection SQL | un texte saisi par l'utilisateur qui devient du SQL, parce qu'il a été collé dans la requête |
