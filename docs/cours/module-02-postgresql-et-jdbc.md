# Cours, module 2 : PostgreSQL et JDBC

> Faire survivre les données de Forge à l'arrêt du programme : une vraie base PostgreSQL, lancée avec Docker, et pilotée **à la main** en JDBC. C'est en écrivant ce code toi-même que tu comprendras ce que JPA et Spring Data feront à ta place au module 5.
> Ce module est aussi celui où tu commences à **travailler comme en équipe** : branches, GitHub, commits conventionnels et pull requests.
> Pour chaque notion, 🍳 **l'image** d'abord, puis ⚙️ **la technique**.
> TP associé : [tp-02-postgresql-et-jdbc.md](../tp/tp-02-postgresql-et-jdbc.md)

## Sommaire

- **Partie A : travailler comme en équipe** (étape 1)
  1. [Les branches](#1-les-branches)
  2. [GitHub : le dépôt distant](#2-github--le-dépôt-distant)
  3. [Les commits conventionnels](#3-les-commits-conventionnels)
  4. [La pull request](#4-la-pull-request)
- *Les parties suivantes sont ajoutées au fil des étapes : Docker et PostgreSQL, les bases du SQL, JDBC, les transactions.*
- [Lexique](#lexique)

---

# Partie A : travailler comme en équipe

## 1. Les branches

🍳 La branche `main`, c'est **la carte officielle du restaurant** : tout ce qui y figure est servi aux clients, et doit donc toujours fonctionner. On ne teste pas une nouvelle recette directement sur la carte. On l'essaie d'abord dans une **cuisine d'essai** : c'est la **branche**. Quand la recette est au point et que le chef l'a goûtée (la relecture), elle **rejoint la carte** (la fusion).

⚙️
- Une **branche** est une **étiquette mobile** posée sur un commit. Chaque nouveau commit fait avancer l'étiquette de la branche sur laquelle tu te trouves.
- **`HEAD`** désigne l'endroit où tu te trouves en ce moment : la branche active.
- Les commits faits sur une branche **n'existent pas** sur `main` tant qu'on ne les fusionne pas.
- Changer de branche **change les fichiers** de ton dossier, pour refléter l'état de cette branche.

| Commande | Effet |
|---|---|
| `git branch` | liste les branches locales (`*` devant la branche active) |
| `git switch -c <nom>` | crée une branche **à partir de l'endroit où tu es**, et s'y place |
| `git switch <nom>` | se place sur une branche existante |
| `git log --oneline --graph --all` | dessine l'historique de **toutes** les branches |
| `git branch -d <nom>` | supprime une branche **déjà fusionnée** (refuse sinon, par sécurité) |
| `git branch -D <nom>` | supprime une branche **même non fusionnée** : ses commits sont alors perdus |

⚠️ Les modifications **non commitées** suivent quand tu changes de branche. Commite (ou mets de côté) avant de changer, pour ne pas mélanger les sujets.

**Dans Forge, à partir de maintenant** : chaque module vit sur **sa branche** (`module-02-postgresql-jdbc`), et `main` ne reçoit que des modules terminés et relus.

## 2. GitHub : le dépôt distant

🍳 Ton dépôt Git local, c'est **ton carnet de recettes**, chez toi. GitHub, c'est à la fois :
- un **coffre-fort en ligne** qui en garde une copie (si ton PC tombe en panne, rien n'est perdu),
- une **salle de réunion** où l'on présente une nouvelle recette avant de l'ajouter à la carte : la pull request,
- une **vitrine** : ton portfolio, le jour où tu rends le dépôt public.

⚙️
- Un **remote** (dépôt distant) est un autre exemplaire du dépôt, ailleurs. Par convention, le principal s'appelle **`origin`**.
- **`git push`** envoie tes commits vers le remote. **`git pull`** récupère ceux qui n'y sont pas encore chez toi.
- **`git push -u origin <branche>`** : le `-u` lie ta branche locale à celle du remote (*upstream*). Ensuite, un simple `git push` ou `git pull` suffit.
- **L'authentification** : Git pour Windows inclut le *Git Credential Manager*. Au premier `push` en HTTPS, une fenêtre de connexion à GitHub s'ouvre dans ton navigateur, puis ta session est mémorisée.

| Commande | Effet |
|---|---|
| `git remote add origin <url>` | déclare le dépôt distant |
| `git remote -v` | affiche les dépôts distants déclarés |
| `git push -u origin main` | envoie `main` et lie les deux branches (la première fois) |
| `git push` / `git pull` | envoie / récupère, une fois la liaison faite |
| `git branch -vv` | montre, pour chaque branche, à quelle branche distante elle est liée |

⚠️ **Créer le dépôt GitHub vide.** Ne coche ni README, ni `.gitignore`, ni licence à la création. Sinon, GitHub crée un premier commit que ton dépôt local ne connaît pas, et ton premier `push` sera refusé.

⚠️ **Jamais de secret dans un dépôt**, même privé : mots de passe, clés d'API, clés AWS. Un secret commité reste dans l'historique, même après avoir été supprimé du fichier. On verra comment s'en protéger dès l'étape 2, avec le mot de passe de la base.

## 3. Les commits conventionnels

🍳 Jusqu'ici, tes étiquettes de sauvegarde étaient des phrases libres. Les **commits conventionnels**, c'est une **étiquette normalisée** : un coup d'œil suffit pour savoir s'il s'agit d'une nouveauté, d'une correction ou de documentation. Et un programme sait les lire, lui aussi.

⚙️ Le format : `type(portée): description`

| Type | Quand l'utiliser | Exemple dans Forge |
|---|---|---|
| `feat` | une nouvelle fonctionnalité | `feat(jdbc): ajoute JdbcExerciseRepository` |
| `fix` | une correction de bug | `fix(model): accepte un RPE de 10` |
| `test` | ajout ou modification de tests uniquement | `test(workout): vérifie qu'une série refusée n'annonce rien` |
| `refactor` | restructurer le code sans changer son comportement | `refactor(workout): extrait findBestOneRepMax` |
| `docs` | documentation | `docs(module-02): ajoute le cours de l'étape 1` |
| `build` | build et dépendances | `build: ajoute le driver PostgreSQL` |
| `chore` | maintenance qui ne touche pas au code livré | `chore(git): ignore records.log` |
| `ci` | intégration continue | (module 8) |

**Les règles** :
- **la portée** (entre parenthèses) est facultative : elle indique la partie du code concernée,
- **la description** est à l'impératif (« ajoute », pas « ajouté »), commence par une minuscule, et n'a pas de point final. Le type reste en anglais, mais la description peut être en français,
- **un `!` après le type** (`feat!:`) signale un changement **qui casse la compatibilité**.

**Pourquoi c'est utile** :
- **l'historique se lit d'un coup d'œil** : `git log --oneline` devient une liste triée par nature,
- **les notes de version s'écrivent toutes seules** à chaque jalon 🏁 : les `feat` dans « Nouveautés », les `fix` dans « Corrections »,
- **le numéro de version se déduit** : un `fix` augmente le CORRECTIF, un `feat` le MINEUR, et un `!` le MAJEUR. C'est le versionnage sémantique vu au module 0.

## 4. La pull request

🍳 La **réunion de dégustation** : tu présentes la nouvelle recette (les modifications de ta branche), le relecteur la goûte et commente, tu ajustes, et seulement ensuite, la recette rejoint la carte.

⚙️ Une **pull request** (PR) est une **demande de fusion** d'une branche dans `main`, faite sur GitHub. Elle contient :
- **une description** : ce qui change et pourquoi,
- **le diff** complet de la branche,
- **les commentaires de relecture**, ligne par ligne,
- plus tard (module 8), **les vérifications automatiques** : les tests doivent passer avant la fusion.

Dans Forge, la pull request du module 2 sera ouverte à la **dernière étape**, une fois tout le module terminé.

---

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
