# TP, module 2 : PostgreSQL et JDBC

> **Objectif** : faire survivre les données de Forge à l'arrêt du programme. On lance une vraie base PostgreSQL avec Docker, puis on la pilote **à la main** en JDBC, à travers de nouvelles implémentations des repositories. Et les services, eux, ne changent pas.
> **Cours associé** : [module-02-postgresql-et-jdbc.md](../cours/module-02-postgresql-et-jdbc.md)
> **État** : 🔄 étape 1 en cours

## Objectifs pédagogiques

À la fin de ce TP, tu sais :
- travailler avec des branches, un dépôt GitHub, des commits conventionnels et une pull request,
- lancer PostgreSQL avec Docker Compose, et comprendre images, conteneurs et volumes,
- écrire du SQL : tables, clés primaires et étrangères, insertions, requêtes, jointures, transactions,
- piloter une base en JDBC brut, et comprendre ainsi pourquoi JPA existe,
- protéger ton code contre l'injection SQL,
- documenter un choix technique dans un ADR.

## Les étapes

| Étape | Contenu | État |
|---|---|---|
| 1 | Le nouveau flux Git : GitHub, branche du module, commits conventionnels | 🔄 |
| 2 | PostgreSQL avec Docker Compose, et ton premier ADR | ⏳ |
| 3 | Les bases du SQL : tables, clés, insertions, requêtes, jointures | ⏳ |
| 4 | JDBC : se connecter et lire | ⏳ |
| 5 | `JdbcExerciseRepository` | ⏳ |
| 6 | `JdbcSessionRepository` : séances, séries et transactions | ⏳ |
| 7 | La bascule en une ligne, casse-le exprès, puis la pull request | ⏳ |

Chaque étape est détaillée ici quand tu donnes le feu vert.

**À partir de ce module** : tous les commits suivent le format conventionnel (cours, section 3), et tout le travail se fait sur la branche `module-02-postgresql-jdbc`.

---

## Étape 1 : le nouveau flux Git 🔄

> Cours : partie A, sections 1 à 4

### Travail à faire

**1. Créer le dépôt sur GitHub**
- Sur github.com, crée un **New repository** nommé `forge`.
- Visibilité : à toi de choisir. **Privé** pour l'instant est un bon choix, tu pourras le rendre public quand tu voudras le montrer.
- ⚠️ Ne coche **rien** : ni README, ni `.gitignore`, ni licence. Le dépôt doit être **vide**.

**2. Relier ton dépôt local et envoyer `main`**

GitHub t'affiche l'URL du dépôt (`https://github.com/<ton-pseudo>/forge.git`).

```bash
git remote add origin https://github.com/<ton-pseudo>/forge.git
```

```bash
git remote -v
```

```bash
git push -u origin main
```

Au premier `push`, une fenêtre de connexion à GitHub s'ouvre dans ton navigateur.

**3. Créer la branche du module et l'envoyer**

```bash
git switch -c module-02-postgresql-jdbc
```

```bash
git push -u origin module-02-postgresql-jdbc
```

**4. Ton premier commit conventionnel**

Les supports mis à jour (clôture du module 1, ouverture du module 2) ne sont pas encore commités. Ils t'ont suivi sur la nouvelle branche. Commite-les au format conventionnel, puis envoie-les :

```bash
git add docs
```

```bash
git commit -m "docs: clôture le module 1 et ouvre le module 2"
```

```bash
git push
```

### 🔨 Casse-le exprès

1. Crée une branche jetable : `git switch -c essai`.
2. Crée un fichier `essai.txt`, puis commite-le : `chore: teste les branches`.
3. Lance `git log --oneline --graph --all` et repère tes trois branches.
4. Reviens sur la branche du module (`git switch module-02-postgresql-jdbc`). **À observer** : où est passé `essai.txt` ?
5. Retourne sur `essai`, puis reviens encore sur la branche du module.
6. Supprime la branche jetable avec `git branch -d essai`. **À observer** : pourquoi Git refuse-t-il ?
7. Supprime-la pour de bon avec `git branch -D essai`.
8. Sur GitHub, va dans l'onglet **Code** et ouvre la liste des branches. GitHub te propose peut-être déjà **Compare & pull request** : **ne l'ouvre pas encore**, ce sera pour l'étape 7.

### Critères de validation
- [ ] Sur GitHub, `main` contient tes **10 commits**
- [ ] `git branch -vv` montre `module-02-postgresql-jdbc` liée à `origin/module-02-postgresql-jdbc`
- [ ] Le commit `docs: clôture le module 1 et ouvre le module 2` est visible sur GitHub, sur la branche du module
- [ ] `git branch` ne liste plus que `main` et `module-02-postgresql-jdbc` (la branche `essai` est supprimée)
- [ ] `git status` est propre
