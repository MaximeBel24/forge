# Cours, module 0, étape 2 : l'environnement Java

> LTS, `PATH`, `JAVA_HOME` : savoir quel Java tourne, et pourquoi.
> TP associé : [tp.md](tp.md) · Sommaire du module : [README.md](../README.md)

## 1. Le JDK sur ta machine

### LTS ou non-LTS

🍳 Java sort une nouvelle version tous les 6 mois. Tous les deux ans, l'une d'elles est une **LTS** (*Long Term Support*) : comme un téléphone qui reçoit des mises à jour de sécurité pendant des années. Les autres ne sont suivies que jusqu'à la sortie de la suivante.

⚙️ Java 17, 21 et 25 sont des LTS. Java 24 est une version intermédiaire, qui ne reçoit plus de correctifs depuis la sortie de Java 25. **Pour un projet qu'on garde longtemps, on choisit une LTS.** Forge utilise Java 25.

### PATH et JAVA_HOME : deux façons de trouver Java

🍳
- **`PATH`**, c'est un **annuaire** que Windows parcourt de haut en bas quand tu tapes une commande. Le premier qui correspond gagne.
- **`JAVA_HOME`**, c'est une **adresse** que les outils comme Maven consultent directement, sans passer par l'annuaire.

Si les deux ne mènent pas au même endroit, `java` et `mvn` n'utilisent pas le même Java.

⚙️ **L'ordre de priorité** : le dernier réglage appliqué gagne.

| Ordre | Niveau | Remarque |
|---|---|---|
| 1 | Variables **système** Windows | Dans le `Path` système, `%JAVA_HOME%` est remplacé par le `JAVA_HOME` **système**, jamais par celui de l'utilisateur. |
| 2 | Variables **utilisateur** Windows | Le `Path` utilisateur est lu **après** le `Path` système. |
| 3 | `~/.bashrc` (Git Bash uniquement) | Un outil comme SDKMAN peut y réécrire `JAVA_HOME` et `PATH` à chaque ouverture du terminal. |

**Vérifier** :

```bash
java -version
```

```bash
mvn -v
```

Les variables d'environnement ne sont lues **qu'au lancement** d'un programme. Après une modification, il faut fermer et rouvrir les terminaux et l'IDE.
