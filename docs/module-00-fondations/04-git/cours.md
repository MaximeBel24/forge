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
