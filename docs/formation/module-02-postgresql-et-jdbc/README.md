# Module 2 : PostgreSQL et JDBC

> **Objectif** : faire survivre les données de Forge à l'arrêt du programme. On lance une vraie base PostgreSQL avec Docker, puis on la pilote **à la main** en JDBC, à travers de nouvelles implémentations des repositories. Et les services, eux, ne changent pas. C'est en écrivant ce code toi-même que tu comprendras ce que JPA et Spring Data feront à ta place au module 4.
> Ce module est aussi celui où tu commences à **travailler comme en équipe** : branches, GitHub, commits conventionnels et pull requests.
> **État** : ✅ terminé, en version raccourcie (étapes 1 à 5). Les étapes 6 et 7 sont mises de côté dans le parcours approfondi.

## Objectifs pédagogiques

À la fin de ce module, tu sais :
- travailler avec des branches, un dépôt GitHub, des commits conventionnels et une pull request,
- lancer PostgreSQL avec Docker Compose, et comprendre images, conteneurs et volumes,
- écrire du SQL : tables, clés primaires et étrangères, insertions, requêtes, jointures,
- piloter une base en JDBC brut, et comprendre ainsi pourquoi JPA existe,
- documenter un choix technique dans un ADR.

Les transactions et l'injection SQL, prévues aux étapes 6 et 7, sont reprises dans le module 4, avec Spring.

## Les étapes

| Étape | Cours | TP | État |
|---|---|---|---|
| 1. Le nouveau flux Git : GitHub, branche du module, commits conventionnels | [Cours](01-flux-git/cours.html) | [TP](01-flux-git/tp.html) | ✅ |
| 2. PostgreSQL avec Docker Compose, et ton premier ADR | [Cours](02-docker-et-postgresql/cours.html) | [TP](02-docker-et-postgresql/tp.html) | ✅ |
| 3. Les bases du SQL : tables, clés, insertions, requêtes, jointures | [Cours](03-bases-du-sql/cours.html) | [TP](03-bases-du-sql/tp.html) | ✅ |
| 4. JDBC : se connecter et lire | [Cours](04-jdbc/cours.html) | [TP](04-jdbc/tp.html) | ✅ |
| 5. `JdbcExerciseRepository` | [Cours](05-jdbc-exercise-repository/cours.html) | [TP](05-jdbc-exercise-repository/tp.html) | ✅ |
| 6. `JdbcSessionRepository` : séances, séries et transactions | sur la branche `parcours-approfondi` | | ⏸️ mis de côté |
| 7. La bascule en une ligne, l'injection SQL, puis la pull request | sur la branche `parcours-approfondi` | | ⏸️ mis de côté |

**Le parcours approfondi.** Les étapes 6 et 7, et l'ancien module 3 (le serveur HTTP à la main), sont gardés sur la branche **`parcours-approfondi`**, pour y revenir un jour. Le document `docs/parcours-approfondi.md` de cette branche décrit ce qui est fait, ce qui reste, et comment reprendre :

```bash
git switch parcours-approfondi
```

**À partir de ce module** : tous les commits suivent le format conventionnel ([cours de l'étape 1, section 3](01-flux-git/cours.html#les-commits-conventionnels)), et tout le travail se fait sur la branche `module-02-postgresql-jdbc`.

## Lexique

| Terme | Définition courte |
|---|---|
| Branche | une étiquette mobile sur un commit : une ligne de travail isolée |
| `HEAD` | l'endroit où tu te trouves : la branche active |
| Fusion (*merge*) | intégrer les commits d'une branche dans une autre |
| Remote / `origin` | un autre exemplaire du dépôt, ailleurs / le nom conventionnel du principal |
| Push / pull | envoyer / récupérer des commits |
| Upstream | la branche distante à laquelle une branche locale est liée |
| Commit conventionnel | un message au format `type(portée): description` |
| Pull request (PR) | une demande de fusion, relue sur GitHub |
| Image / conteneur | le modèle figé d'une application et de son environnement / une image en cours d'exécution |
| Volume | un stockage géré par Docker, qui survit à la suppression du conteneur |
| Port publié | une porte entre ta machine et le conteneur (`machine:conteneur`) |
| Docker Compose | l'outil qui lance les services décrits dans `compose.yaml` |
| Healthcheck | la commande qui permet à Docker de savoir si un service est prêt |
| `.env` / `.env.example` | les valeurs secrètes, jamais commitées / le modèle de ces valeurs, commité |
| psql | le client en ligne de commande de PostgreSQL |
| ADR | une page courte qui documente une décision technique : contexte, options, décision, conséquences |
| Table / ligne / colonne | un classeur de fiches au même format / une fiche / une rubrique typée |
| Contrainte | une règle que la base fait respecter : `NOT NULL`, `UNIQUE`, `CHECK`… |
| Clé primaire | la ou les colonnes qui identifient chaque ligne d'une table |
| Clé étrangère | une colonne qui contient la clé primaire d'une ligne d'une autre table |
| Intégrité référentielle | la garantie qu'une clé étrangère désigne toujours une ligne qui existe |
| `NULL` | l'absence de valeur. Se teste avec `IS NULL`, jamais avec `= NULL` |
| Jointure | le rapprochement des lignes de deux tables (`JOIN … ON`) |
| Agrégation | le résumé de plusieurs lignes en une valeur : `COUNT`, `SUM`, `MAX`… |
| JDBC | l'API standard de Java pour parler à une base de données (package `java.sql`) |
| Driver | l'implémentation de JDBC propre à une base, fournie par son éditeur |
| URL JDBC | l'adresse d'une base pour Java : `jdbc:postgresql://hôte:port/base` |
| `Connection` / `PreparedStatement` / `ResultSet` | la ligne ouverte avec la base / la requête avec ses paramètres `?` / les lignes du résultat, lues avec un curseur |
| `try-with-resources` | un `try` qui ferme automatiquement les ressources déclarées entre ses parenthèses |
| Variable d'environnement | une valeur fournie au programme par son environnement, lue avec `System.getenv` |
| Bloc de texte | une chaîne sur plusieurs lignes, entre `"""` |
| Reconstituer un objet | recréer en Java un objet lu en base, avec son identifiant d'origine |
| `this(…)` | l'appel d'un autre constructeur de la même classe, en première instruction |
| Exception maison | une classe d'exception propre au projet, qui emballe une exception technique et garde sa cause |
| Upsert | une insertion qui devient une mise à jour si la ligne existe déjà (`INSERT … ON CONFLICT`) |
| `valueOf` / `name()` | les deux traducteurs d'un enum : du texte vers la constante / de la constante vers le texte |
| `ordinal()` | la position d'une constante dans son enum. À ne jamais ranger en base : elle change si l'on réordonne l'enum |
| Test d'intégration | un test qui vérifie une classe avec ce qu'elle utilise vraiment, ici une base PostgreSQL |
| Pool de connexions | un réservoir de connexions ouvertes, prêtées à la demande, pour éviter d'en ouvrir une à chaque requête |
