# 0001. PostgreSQL avec Docker compose

- Statut : Accepté
- Date : 2026-14-07

## Contexte

Forge perd ses données à l'arrêt. Le module 2 veut du JDBC sur une vraie base. La production sera sur AWS (module 8). Il
n'y a qu'un seul utilisateur.

## Options envisagées

**1. PostgreSQL installé directement sur Windows**

- Avantage : aucune dépendance à Docker, la base est disponible dès le démarrage du PC.
- Inconvénient : un service qui tourne en permanence, une version à mettre à jour à la main, et une installation à
  refaire à l'identique sur chaque nouvelle machine.

**2. H2, une base Java embarquée dans l'application**

- Avantage : rien à installer ni à lancer. Une simple dépendance Maven suffit, et la base démarre avec le programme.
- Inconvénient : ce n'est pas PostgreSQL. Ses types et ses fonctions SQL diffèrent, donc une requête validée sur H2
  peut échouer en production.

**3. SQLite, une base contenue dans un simple fichier**

- Avantage : un seul fichier, aucun serveur à lancer, et largement suffisant pour un seul utilisateur.
- Inconvénient : ce n'est pas le moteur prévu en production. Son typage est plus permissif que celui de PostgreSQL,
  et il n'accepte qu'une écriture à la fois.

**4. PostgreSQL avec Docker Compose**

- Avantage : le même moteur et la même version qu'en production, lancés en une commande, avec une configuration
  versionnée dans `compose.yaml`.
- Inconvénient : Docker Desktop doit être installé et lancé pour pouvoir développer.

## Décision

On utilise PostgreSQL 18, lancé avec Docker Compose. C'est le même moteur que celui prévu en production sur AWS, et il
se lance en une commande, sans rien installer sur Windows.

## Conséquences

**Positif**

- Le développement et la production utilisent le même moteur et la même version majeure. Une requête qui fonctionne en
  local fonctionnera en production, ce qui ne serait pas garanti avec H2 ou SQLite.
- Lancer Forge sur une nouvelle machine demande trois choses : Docker Desktop, un fichier `.env` créé à partir de
  `.env.example`, et `docker compose up -d`.
- La version de la base est fixée dans `compose.yaml` (`postgres:18`) et versionnée avec le code.
- La recherche par IA du module 15 (pgvector) est une extension de PostgreSQL : il n'y aura pas de changement de base à
  prévoir.

**Négatif**

- Docker Desktop doit tourner pour développer et pour lancer l'application. Il consomme de la mémoire, et le premier
  téléchargement de l'image dépend du réseau.
- Les données vivent dans le volume `forge-db-data`. Un `docker compose down -v` les efface : tant que Forge n'est pas
  en production (module 8), les séances saisies en local ne sont pas à l'abri.
- L'image PostgreSQL 18 range ses données dans `/var/lib/postgresql`. Les tutoriels écrits pour les versions
  précédentes, qui montent `/var/lib/postgresql/data`, ne s'appliquent plus tels quels.

**À faire**

- Garder le mot de passe dans `.env`, hors de Git.
- Les tests des repositories JDBC auront besoin que la base soit lancée. Testcontainers, prévu au module 7, rendra
  cette étape automatique.
