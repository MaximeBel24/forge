# Cours, module 0, étape 4 : Git

> Sauvegarder son travail : commits, `.gitignore` et bonnes pratiques.
> TP associé : [tp.md](tp.md) · Sommaire du module : [README.md](../README.md)

## 1. Git : sauvegarder son travail

🍳 Git, ce sont les **points de sauvegarde d'un jeu vidéo**. Avant de sauvegarder, tu remplis un **sac** avec ce qui doit entrer dans la sauvegarde. Il y a aussi une liste de choses qu'on ne sauvegarde **jamais**.

⚙️

| 🍳 Image | ⚙️ Terme | Commande |
|---|---|---|
| Activer les sauvegardes | créer le dépôt (`.git`) | `git init -b main` |
| Remplir le sac | la *staging area* | `git add <fichier>` ou `git add .` |
| Sauvegarder | un *commit* | `git commit -m "message"` |
| Où j'en suis ? | *status* | `git status` (à lancer tout le temps) |
| Qu'est-ce qui a changé ? | *diff* | `git diff` |
| La liste des sauvegardes | *log* | `git log --oneline` |
| Annuler une modification | *restore* | `git restore <fichier>` |
| Ce qu'on ne sauvegarde jamais | le fichier `.gitignore` | aucune |

**Le `.gitignore` de Forge** : on ignore ce qui est **regénéré** et ce qui est **propre à ta machine**.

```
target/
.idea/
*.iml
```

**Les bonnes pratiques** :
- **un commit = un seul sujet**, pour garder un historique lisible et pouvoir annuler l'un sans toucher à l'autre,
- **un message court qui dit ce que fait le commit** : « Ajoute le modèle : exercices, séries et séances »,
- **terminer chaque fichier texte par un retour à la ligne**. Sinon `git diff` affiche `\ No newline at end of file`,
- un `AM` dans `git status` signifie qu'IntelliJ a ajouté le fichier à Git à sa création (`A`), et qu'il a été modifié depuis (`M`). Le `git add .` final enregistre la dernière version.

## 2. Revenir en arrière

🍳 Selon ce que tu veux effacer, il y a une gomme différente : une pour une page pas encore sauvegardée, une pour les feuilles volantes ajoutées au classeur, et une pour revenir à un ancien point de sauvegarde.

⚙️ Git distingue trois sortes de changements, et chacun a sa commande :

| Ce que tu veux annuler | Commande | Récupérable ensuite ? |
|---|---|---|
| Les modifications d'un fichier **suivi**, pas encore commitées | `git restore <fichier>` (ou `git restore .` pour tous) | ❌ non |
| Un fichier mis dans la zone de préparation par erreur | `git restore --staged <fichier>` : il sort du sac, mais tes modifications restent sur le disque | ✅ rien n'est perdu |
| Les fichiers **non suivis** (`??` dans `git status`) | `git clean -n -d` pour **voir** ce qui serait supprimé, puis `git clean -f -d` pour supprimer | ❌ non |
| Des **commits** faits sur la branche | `git reset --hard <commit>` : la branche revient à ce commit, et tout ce qui suit est effacé du dossier | ⚠️ seulement via `git reflog` |

**Les règles de prudence :**
- **toujours lancer `git status` avant**, pour savoir exactement ce qui va disparaître,
- **`git clean` : d'abord `-n`** (*dry run*, « à blanc »). Il liste les fichiers sans rien supprimer,
- **`git clean -e <motif>`** exclut des fichiers du nettoyage. Par exemple, `git clean -n -d -e docs/` garde le dossier `docs`,
- **les fichiers ignorés** (`.env`, `target/`, `.idea/`) ne sont **jamais** touchés par `git clean`, sauf avec l'option `-x`. Ne l'utilise pas : tu perdrais ton `.env`,
- **`git reset --hard` sur des commits déjà poussés** réécrit l'histoire : il faudrait ensuite forcer l'envoi (`git push --force`), ce qui peut casser le travail des autres. Sur une branche partagée, on préfère **`git revert <commit>`**, qui crée un nouveau commit annulant l'ancien.

**`git reflog`, le filet de sécurité.** Git garde la liste de tous les endroits où ta branche est passée, y compris les commits « effacés » par un `reset`. Pour en récupérer un : `git reflog`, repérer son numéro, puis `git reset --hard <numéro>`. Les fichiers jamais commités, en revanche, ne sont pas dans le reflog.
