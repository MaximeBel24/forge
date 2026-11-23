# Module 4 : JPA, Hibernate, Spring Data et Flyway

> **Objectif** : laisser Hibernate écrire le SQL courant, confier l'évolution du schéma à Flyway, et ranger enfin les séances en base, avec leurs transactions. Tu sauras ce que ces outils font à ta place, puisque tu as écrit ce code à la main au module 2.
> **État** : 🔄 étape 1 terminée, étape 2 à ton feu vert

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
| 1. Flyway et la première entité : les migrations, `Exercise` en JPA, le repository Spring Data | [Cours](01-flyway-et-premiere-entite/cours.md) | [TP](01-flyway-et-premiere-entite/tp.md) | ✅ |
| 2. L'agrégat séance : `WorkoutSession` et ses séries en base, `@Transactional` | | | ⏳ |
| 3. Les requêtes sur mesure : le meilleur 1RM en base, le problème N+1, l'injection SQL | | | ⏳ |

Tout le travail se fait sur la branche `module-04-jpa-et-flyway`, et le module se termine par une pull request.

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
