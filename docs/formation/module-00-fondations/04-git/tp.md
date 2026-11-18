# TP, module 0, étape 4 : versionner avec Git

> Cours associé : [cours.md](cours.md) · Sommaire du module : [README.md](../README.md)
> État : ✅ terminé

**Travail à faire**
1. `git init -b main`
2. Crée le `.gitignore` (`target/`, `.idea/`, `*.iml`), puis vérifie avec `git status` que ces éléments ont disparu.
3. `git add .`, puis `git commit -m "Initialise le projet Maven avec le calcul du 1RM"`

**Critères de validation**
- [x] `git log --oneline` affiche 1 commit, sur `main`
- [x] `git status` est propre, et `target/` et `.idea/` ne sont pas suivis

**🔨 Casse-le exprès**
1. Modifie `OneRepMax`, puis lance `git status` et `git diff`. Annule ensuite avec `git restore`.
2. Lance `mvn test`, puis `git status` : `target/` n'apparaît pas.
