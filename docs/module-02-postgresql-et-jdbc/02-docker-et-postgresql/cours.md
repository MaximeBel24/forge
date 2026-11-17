# Cours, module 2, étape 2 : Docker et PostgreSQL

> Une vraie base de données, lancée en une commande sans rien installer sur Windows, et la trace écrite de ce choix : ton premier ADR.
> TP associé : [tp.md](tp.md) · Sommaire du module : [README.md](../README.md)

## 1. Pourquoi une base de données ?

🍳 Aujourd'hui, Forge prend ses notes sur des **post-it** : les `HashMap`, perdues dès l'arrêt du programme. Au module 1, tu as aussi écrit dans un **cahier** (`records.log`) : ça survit à l'arrêt, mais pour retrouver « mon meilleur squat de mars », il faut relire tout le cahier, et rien n'empêche d'y écrire n'importe quoi.

Une base de données, c'est une **archive tenue par un archiviste**. Il range chaque fiche à sa place, retrouve n'importe laquelle instantanément, refuse ce qui ne respecte pas les règles, et ne perd rien, même si on coupe le courant au milieu d'une écriture.

⚙️

| Besoin | `HashMap` | Fichier | Base de données |
|---|---|---|---|
| Survivre à l'arrêt du programme | ❌ | ✅ | ✅ |
| Retrouver vite (« toutes mes séries de squat depuis mars ») | ✅, tant que tout tient en mémoire | ❌ il faut tout relire | ✅ requêtes et index |
| Faire respecter des règles (« pas de série sans exercice ») | seulement dans ton code | ❌ | ✅ contraintes |
| Tout ou rien (« la séance **et** ses séries, ou rien du tout ») | ❌ | ❌ | ✅ transactions |
| Plusieurs écritures en même temps sans rien casser | ❌ | ❌ | ✅ |

**Pourquoi PostgreSQL ?** C'est une base **relationnelle** (les données sont rangées dans des tables reliées entre elles), open source, réputée pour sa fiabilité et son respect du standard SQL. C'est aussi la base qu'on retrouvera sur AWS au module 7, et celle qui accueillera la recherche par IA au module 14 grâce à l'extension pgvector. Ce choix est documenté dans l'ADR 0001 (section 6).

## 2. Docker : livrer une application avec son environnement

### Le problème

Installer PostgreSQL directement sur Windows, c'est :
- un service qui tourne en permanence sur ta machine,
- une version à mettre à jour à la main,
- une désinstallation pénible,
- et le jour où un collègue, ou le serveur AWS, a une autre version : « ça marche sur ma machine », encore une fois.

### L'idée

🍳 Tu connais déjà le principe depuis le module 1 : **la classe et l'objet**.

| Docker | En clair | Ce que tu connais déjà |
|---|---|---|
| **Image** | un modèle figé : un mini-système Linux avec PostgreSQL déjà installé et configuré | une **classe** (le moule) |
| **Conteneur** | une image **en cours d'exécution**, isolée du reste de ta machine | un **objet** (une instance) |
| **Docker Hub** | le dépôt public des images | Maven Central |
| **Tag** (`postgres:18`) | la version d'une image | la `version` d'une dépendance |

Comme pour Maven, **on fixe toujours la version**. `postgres:latest` changerait de version majeure sans prévenir, le jour où une nouvelle sort.

### Le conteneur est jetable, le volume ne l'est pas

Un conteneur se supprime et se recrée en quelques secondes à partir de son image. Mais **tout ce qu'il a écrit à l'intérieur disparaît avec lui**.

🍳 Pour garder les données d'une base, on les range dans un **volume** : un **coffre posé à côté de la cuisine**. On peut démolir la cuisine et la reconstruire, le coffre reste là, avec tout son contenu.

### Les ports

Le conteneur est isolé, y compris son réseau. PostgreSQL écoute sur le port **5432 à l'intérieur du conteneur**. Pour le joindre depuis ta machine (et bientôt depuis ton code Java), on **publie** ce port :

```
"5432:5432"   →   port de ta machine : port du conteneur
```

🍳 C'est le **passe-plat** entre la cuisine du conteneur et la salle, ta machine. Si le port 5432 était déjà pris chez toi, on écrirait `"5433:5432"`, et on se connecterait au port 5433.

## 3. Docker Compose : décrire plutôt que taper

🍳 Comme avec Maven : plutôt que de retaper une longue commande à chaque fois, on écrit une **fiche** qui décrit ce qu'on veut, et Compose s'en occupe. `compose.yaml` est le `pom.xml` de ton environnement.

### Lire du YAML

- `clé: valeur`
- **L'indentation marque l'imbrication**, comme les balises en XML. On utilise des **espaces**, jamais de tabulations.
- `- élément` : un élément de liste.
- `# …` : un commentaire.
- Une valeur qui contient `:` se met entre guillemets (`"5432:5432"`).

### Un exemple, sur un autre sujet : un blog avec MariaDB

```yaml
services:
  database:                          # le nom du service, choisi librement
    image: mariadb:11.4              # l'image et son tag : version fixée
    environment:                     # variables lues par l'image au PREMIER démarrage
      MARIADB_DATABASE: ${DB_NAME}   # ${…} : valeur lue dans le fichier .env (section 4)
      MARIADB_USER: ${DB_USER}
      MARIADB_PASSWORD: ${DB_PASSWORD}
      MARIADB_ROOT_PASSWORD: ${DB_ROOT_PASSWORD}
    ports:
      - "3306:3306"                  # port de ta machine : port du conteneur
    volumes:
      - blog-db-data:/var/lib/mysql  # volume nommé : chemin des données DANS le conteneur
    healthcheck:                     # comment Docker sait que la base est prête
      test: ["CMD", "healthcheck.sh", "--connect", "--innodb_initialized"]
      interval: 5s
      timeout: 3s
      retries: 10

volumes:
  blog-db-data:                      # déclaration du volume nommé
```

**Chaque image a ses propres variables et son propre chemin de données.** Ils sont documentés sur sa page Docker Hub. Pour l'image `postgres` :
- **les variables** : `POSTGRES_USER`, `POSTGRES_PASSWORD` (obligatoire) et `POSTGRES_DB`,
- **la vérification « prête »** : la commande `pg_isready`, fournie dans l'image.

⚠️ **Le piège de PostgreSQL 18.** À partir de la version 18, l'image `postgres` range ses données dans un autre dossier. Le volume doit être monté sur **`/var/lib/postgresql`**, et non plus sur `/var/lib/postgresql/data` comme dans la plupart des tutos écrits pour les versions précédentes. Leçon générale : **les tutos vieillissent, c'est la documentation de l'image qui fait foi.**

### Les commandes Compose

| Commande | Effet |
|---|---|
| `docker compose up -d` | crée et démarre les services, en arrière-plan (`-d` pour *detached*) |
| `docker compose ps` | l'état des services : `running`, `healthy`… |
| `docker compose logs db` | les journaux du service `db` (`-f` pour les suivre en direct, `Ctrl+C` pour sortir) |
| `docker compose exec db <commande>` | lance une commande **dans** le conteneur |
| `docker compose stop` / `start` | arrête / redémarre, sans rien supprimer |
| `docker compose down` | arrête et **supprime les conteneurs**. Les volumes restent. |
| `docker compose down -v` | idem, **et supprime les volumes** : ⚠️ les données sont perdues |

## 4. Les secrets : le fichier `.env`

🍳 La combinaison du coffre ne s'écrit pas sur la fiche de mise en place affichée en cuisine.

⚙️ Compose lit automatiquement un fichier **`.env`** placé à côté de `compose.yaml`, et remplace chaque `${NOM}` par sa valeur.
- **`.env`** contient les vraies valeurs. Il va **dans le `.gitignore`**, et n'est jamais commité.
- **`.env.example`** contient les mêmes clés avec des valeurs factices. Lui est **commité** : il documente ce qu'il faut renseigner pour lancer le projet.

```
# .env.example
DB_NAME=blog
DB_USER=blog
DB_PASSWORD=change-me
DB_ROOT_PASSWORD=change-me
```

**Pourquoi s'embêter pour une base locale ?** Le mot de passe n'a rien de critique ici. Mais c'est ce réflexe qui protégera tes clés AWS au module 7. Et un secret commité **reste dans l'historique Git**, même après avoir été supprimé du fichier.

⚠️ **Ajoute `.env` au `.gitignore` avant de créer le fichier.** Sinon, IntelliJ risque de l'ajouter à Git dès sa création, comme `records.log` au module 1.

💡 **`$$` dans `compose.yaml`.** Compose remplace lui-même les `${…}` en lisant le `.env`. Si tu veux qu'une variable soit lue **par le conteneur**, au moment où la commande s'exécute (par exemple dans un healthcheck), double le dollar : `$${POSTGRES_USER}`. Compose le transformera en `${POSTGRES_USER}`, que le conteneur lira dans son propre environnement.

## 5. Se connecter avec psql

`psql` est le client en ligne de commande de PostgreSQL. Il est déjà présent dans l'image : pas besoin de l'installer sur Windows.

```bash
docker compose exec db psql -U <utilisateur> -d <base>
```

| Dans psql | Effet |
|---|---|
| `SELECT version();` | une requête SQL. Elle se termine **toujours** par `;` |
| `\conninfo` | à quelle base, avec quel utilisateur, sur quel port tu es connecté |
| `\l` | la liste des bases |
| `\dt` | la liste des tables de la base courante |
| `\d nom_table` | la structure d'une table |
| `\?` | l'aide des commandes psql |
| `\q` | quitter |

Les commandes qui commencent par `\` sont propres à psql. Elles ne font pas partie du SQL et ne prennent pas de `;`.

💡 **Si Git Bash répond `the input device is not a TTY`**, préfixe la commande par `winpty`, ou lance-la depuis PowerShell ou le terminal d'IntelliJ.

## 6. L'ADR : garder la trace d'une décision

🍳 C'est le **carnet de bord du chef** : pourquoi on a choisi ce fournisseur plutôt qu'un autre, à quelle date, et en sachant quoi. Six mois plus tard, quand quelqu'un demande « pourquoi on n'a pas pris X ? », la réponse est écrite. Et ce quelqu'un, c'est souvent toi.

⚙️ Un **ADR** (*Architecture Decision Record*) est une page courte, au format suivant :

```markdown
# 0001. Titre de la décision

- Statut : Accepté
- Date : 2026-10-07

## Contexte
Le problème et ses contraintes, sans parler encore de solution.

## Options envisagées
Chaque option, avec ses avantages et ses inconvénients.

## Décision
L'option retenue, en une ou deux phrases, et pourquoi.

## Conséquences
Ce que ça implique : le positif, le négatif, ce qu'il faudra faire.
```

**Les règles :**
- **une décision par ADR**, en une page au maximum,
- **numéroté**, dans `docs/decisions/` (`0001-…`, `0002-…`),
- **on n'efface jamais un ADR.** Si la décision change, on en écrit un nouveau, et l'ancien passe au statut « Remplacé par 000X ». L'historique des raisonnements reste lisible,
- **les statuts possibles** : Proposé, Accepté, Remplacé, Abandonné.

**Un exemple, sur un autre sujet :**

```markdown
# 0003. Mettre en cache les articles avec Redis

- Statut : Accepté
- Date : 2026-03-12

## Contexte
La page d'accueil du blog charge les 20 derniers articles à chaque visite. Aux heures
de pointe, la base répond en 800 ms et le serveur sature.

## Options envisagées
- **Cache en mémoire dans l'application** : rien à installer, mais perdu à chaque
  redémarrage, et pas partagé entre nos deux serveurs.
- **Redis** : partagé, très rapide, expiration automatique, mais un service de plus
  à faire tourner et à surveiller.
- **Seulement ajouter un index** : simple, mais insuffisant (450 ms mesurées).

## Décision
On utilise Redis, avec une expiration de 5 minutes, parce que l'application tourne
sur deux serveurs et que le cache doit être partagé entre eux.

## Conséquences
- La page d'accueil passe sous les 50 ms.
- Un article publié peut mettre jusqu'à 5 minutes à apparaître.
- Redis rejoint le `compose.yaml` et la supervision.
```
