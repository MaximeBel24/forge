# Module 2 : PostgreSQL et JDBC

> **Objectif** : faire survivre les données de Forge à l'arrêt du programme. On lance une vraie base PostgreSQL avec Docker, puis on la pilote **à la main** en JDBC, à travers de nouvelles implémentations des repositories. Et les services, eux, ne changent pas. C'est en écrivant ce code toi-même que tu comprendras ce que JPA et Spring Data feront à ta place au module 5.
> Ce module est aussi celui où tu commences à **travailler comme en équipe** : branches, GitHub, commits conventionnels et pull requests.
> **État** : 🔄 étapes 1 et 2 terminées, étape 3 à ton feu vert

## Objectifs pédagogiques

À la fin de ce module, tu sais :
- travailler avec des branches, un dépôt GitHub, des commits conventionnels et une pull request,
- lancer PostgreSQL avec Docker Compose, et comprendre images, conteneurs et volumes,
- écrire du SQL : tables, clés primaires et étrangères, insertions, requêtes, jointures, transactions,
- piloter une base en JDBC brut, et comprendre ainsi pourquoi JPA existe,
- protéger ton code contre l'injection SQL,
- documenter un choix technique dans un ADR.

## Les étapes

| Étape | Cours | TP | État |
|---|---|---|---|
| 1. Le nouveau flux Git : GitHub, branche du module, commits conventionnels | [Cours](01-flux-git/cours.md) | [TP](01-flux-git/tp.md) | ✅ |
| 2. PostgreSQL avec Docker Compose, et ton premier ADR | [Cours](02-docker-et-postgresql/cours.md) | [TP](02-docker-et-postgresql/tp.md) | ✅ |
| 3. Les bases du SQL : tables, clés, insertions, requêtes, jointures | | | ⏳ |
| 4. JDBC : se connecter et lire | | | ⏳ |
| 5. `JdbcExerciseRepository` | | | ⏳ |
| 6. `JdbcSessionRepository` : séances, séries et transactions | | | ⏳ |
| 7. La bascule en une ligne, casse-le exprès, puis la pull request | | | ⏳ |

Chaque étape reçoit son cours et son TP quand tu donnes le feu vert.

**À partir de ce module** : tous les commits suivent le format conventionnel ([cours de l'étape 1, section 3](01-flux-git/cours.md#3-les-commits-conventionnels)), et tout le travail se fait sur la branche `module-02-postgresql-jdbc`.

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
