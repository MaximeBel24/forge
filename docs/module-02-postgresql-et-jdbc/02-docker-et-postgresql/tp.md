# TP, module 2, étape 2 : PostgreSQL avec Docker Compose, et ton premier ADR

> Cours associé : [cours.md](cours.md) · Sommaire du module : [README.md](../README.md)
> État : 🔄 en cours

Tout se fait sur la branche `module-02-postgresql-jdbc`, à la racine du projet (à côté du `pom.xml`).

## Travail à faire

### 1. Docker Desktop

Lance **Docker Desktop** et attends qu'il indique *Engine running*. Ensuite, vérifie :

```bash
docker version
```

La réponse doit contenir une section **Server**. Sinon, Docker Desktop n'est pas encore prêt.

### 2. Les secrets : `.env` et `.env.example`

1. **D'abord**, ajoute `.env` au `.gitignore`.
2. **Ensuite**, crée `.env` avec trois variables :
   - `POSTGRES_USER=forge`
   - `POSTGRES_PASSWORD=` un mot de passe de ton choix
   - `POSTGRES_DB=forge`
3. Crée `.env.example` avec les **mêmes clés**, et `change-me` comme mot de passe.
4. Vérifie avec `git status` : `.env.example` apparaît, `.env` non.

### 3. Le fichier `compose.yaml`

Crée `compose.yaml` avec un seul service, nommé **`db`** :
- **image** : `postgres:18`
- **variables d'environnement** : `POSTGRES_USER`, `POSTGRES_PASSWORD` et `POSTGRES_DB`, lues dans le `.env` avec `${…}`
- **port** : `5432:5432` (j'ai vérifié, le port 5432 est libre sur ta machine)
- **volume nommé** : `forge-db-data`, monté sur **`/var/lib/postgresql`** (⚠️ pas `/var/lib/postgresql/data`, cf. le cours)
- **healthcheck** : `pg_isready -U … -d …` avec l'utilisateur et la base lus **par le conteneur** (`$${…}`), en `CMD-SHELL`, avec `interval: 5s`, `timeout: 3s` et `retries: 10`

Aucun mot de passe ne doit apparaître en clair dans `compose.yaml`.

### 4. Démarrer et vérifier

```bash
docker compose up -d
```

Le premier lancement télécharge l'image (quelques centaines de Mo). Les suivants seront instantanés.

```bash
docker compose ps
```

Attends que le service `db` affiche **`healthy`**.

```bash
docker compose logs db
```

Repère la ligne `database system is ready to accept connections`.

### 5. Se connecter avec psql

```bash
docker compose exec db psql -U forge -d forge
```

Dans psql, lance `SELECT version();`, `\conninfo` et `\l`, puis quitte avec `\q`.

Si Git Bash répond `the input device is not a TTY`, préfixe la commande par `winpty`.

### 6. Ton premier ADR

Crée **`docs/decisions/0001-postgresql-avec-docker-compose.md`**, au format du cours (section 6).

| Partie | Ce qu'elle doit contenir |
|---|---|
| **Contexte** | Forge perd ses données à l'arrêt. Le module 2 veut du JDBC sur une vraie base. La production sera sur AWS (module 8). Il n'y a qu'un seul utilisateur. |
| **Options** | Au moins quatre options, avec un avantage et un inconvénient chacune : PostgreSQL installé sur Windows, H2 (une base Java embarquée dans l'application), SQLite (une base dans un simple fichier), PostgreSQL avec Docker Compose. |
| **Décision** | L'option retenue, et **pourquoi**, en une ou deux phrases. |
| **Conséquences** | Au moins un point positif et un point négatif. Par exemple, ce qu'il faut maintenant pour lancer Forge sur une nouvelle machine. |

Des puces suffisent. Si tu préfères, demande-moi un premier jet, et tu l'ajusteras.

## 🔨 Casse-le exprès

**1. Les données survivent-elles ?**
1. Dans psql :
   ```sql
   CREATE TABLE ping (message text);
   INSERT INTO ping VALUES ('coucou');
   SELECT * FROM ping;
   ```
2. Quitte psql, puis lance `docker compose down` et `docker compose up -d`.
3. Reconnecte-toi et relance le `SELECT`. **À observer** : la ligne est-elle toujours là ?
4. Recommence avec `docker compose down -v` au lieu de `down`. **À observer** : et maintenant ?

**2. Le mot de passe obligatoire**
1. Renomme `.env` en `.env.bak`, puis lance `docker compose down -v` et `docker compose up -d`.
2. **À observer** : les avertissements de Compose, puis `docker compose ps` et `docker compose logs db`. Que dit PostgreSQL ?
3. Pourquoi le `-v` est-il nécessaire pour voir l'erreur ? Indice : les variables `POSTGRES_…` ne sont lues qu'au **premier** démarrage, quand le volume est vide.
4. Remets le `.env` en place.

**3. Le chemin de l'ancien tuto**
1. Monte le volume sur `/var/lib/postgresql/data`, puis lance `docker compose down -v` et `docker compose up -d`.
2. **À observer** : le conteneur démarre-t-il ? S'il démarre, refais l'expérience 1 : tes données survivent-elles à un `down` puis un `up` ?
3. Remets `/var/lib/postgresql`, puis relance avec `docker compose down -v` et `docker compose up -d`.

## Critères de validation
- [x] `docker compose ps` affiche le service `db` en `running (healthy)`
- [x] Dans psql, `SELECT version();` affiche PostgreSQL 18
- [x] Aucun mot de passe dans `compose.yaml`. `.env` est ignoré par Git, et `.env.example` est versionné
- [ ] Les données survivent à `down` puis `up`, et disparaissent après `down -v`
- [ ] L'ADR 0001 est dans `docs/decisions/`, au statut Accepté
- [ ] Les commits sont au format conventionnel, et poussés sur la branche

## Commits proposés
- `build(docker): lance PostgreSQL 18 avec Docker Compose` : `compose.yaml`, `.env.example`, `.gitignore`
- `docs(adr): ajoute l'ADR 0001 sur PostgreSQL avec Docker Compose`
- `docs(module-02): ajoute le cours et le TP de l'étape 2` : les supports de cette étape
