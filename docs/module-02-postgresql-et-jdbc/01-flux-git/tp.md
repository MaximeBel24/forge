# TP, module 2, étape 1 : le nouveau flux Git

> Cours associé : [cours.md](cours.md) · Sommaire du module : [README.md](../README.md)
> État : ✅ terminé

## Travail à faire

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

## 🔨 Casse-le exprès

1. Crée une branche jetable : `git switch -c essai`.
2. Crée un fichier `essai.txt`, puis commite-le : `chore: teste les branches`.
3. Lance `git log --oneline --graph --all` et repère tes trois branches.
4. Reviens sur la branche du module (`git switch module-02-postgresql-jdbc`). **À observer** : où est passé `essai.txt` ?
5. Retourne sur `essai`, puis reviens encore sur la branche du module.
6. Supprime la branche jetable avec `git branch -d essai`. **À observer** : pourquoi Git refuse-t-il ?
7. Supprime-la pour de bon avec `git branch -D essai`.
8. Sur GitHub, va dans l'onglet **Code** et ouvre la liste des branches. GitHub te propose peut-être déjà **Compare & pull request** : **ne l'ouvre pas encore**, ce sera pour l'étape 7.

## Critères de validation
- [x] Sur GitHub, `main` contient tes **10 commits**
- [x] `git branch -vv` montre `module-02-postgresql-jdbc` liée à `origin/module-02-postgresql-jdbc`
- [x] Le commit `docs: clôture le module 1 et ouvre le module 2` est visible sur GitHub, sur la branche du module
- [x] `git branch` ne liste plus que `main` et `module-02-postgresql-jdbc` (la branche `essai` est supprimée)
- [x] `git status` est propre
