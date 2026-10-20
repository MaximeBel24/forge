# TP, module 2, étape 4 : JDBC, se connecter et lire

> Cours associé : [cours.md](cours.md) · Sommaire du module : [README.md](../README.md)
> État : 🔄 en cours

**Objectif** : écrire un petit programme Java qui se connecte à la base de Forge, et y retrouve les exercices, les séries de ta séance et ton meilleur 1RM. Les requêtes, tu les as déjà écrites à l'étape 3 : il s'agit maintenant de les envoyer depuis Java, et d'en lire les résultats.

Tout se passe sur la branche `module-02-postgresql-jdbc`. La base doit tourner (`docker compose up -d`), avec le jeu de données de `seed.sql`.

## Travail à faire

### 1. Le driver PostgreSQL

Ajoute la dépendance dans le `pom.xml` :

| groupId | artifactId | version | scope |
|---|---|---|---|
| `org.postgresql` | `postgresql` | `42.7.14` (la dernière sur Maven Central) | `runtime` |

Recharge Maven dans IntelliJ, puis vérifie :

```bash
mvn dependency:tree
```

Tu dois y voir la ligne `org.postgresql:postgresql:jar:42.7.14:runtime`.

### 2. La classe `JdbcDemo`

Dans `com.maxime.forge`, crée une classe `JdbcDemo`, avec :
- **une méthode `main`**, qui déclare `throws SQLException`,
- **une méthode privée `requiredEnv(String name)`**, qui lit une variable d'environnement et lève une `IllegalStateException` explicite si elle est absente ou vide,
- **l'URL de connexion**, construite avec la variable `POSTGRES_DB` : `jdbc:postgresql://localhost:5432/` suivi du nom de la base.

L'utilisateur et le mot de passe viennent de `POSTGRES_USER` et `POSTGRES_PASSWORD`. **Aucun secret dans le code.**

### 3. Les variables d'environnement

1. Lance `JdbcDemo` une première fois depuis IntelliJ. Il doit **échouer immédiatement**, avec ton message « Variable d'environnement manquante ». C'est ton *fail fast* qui fonctionne.
2. **Run → Edit Configurations…**, choisis `JdbcDemo`, puis remplis **Environment variables**. Si le champ n'apparaît pas, passe par **Modify options → Environment variables**.

   ```
   POSTGRES_USER=forge;POSTGRES_PASSWORD=ton-mot-de-passe;POSTGRES_DB=forge
   ```

3. Relance.

### 4. Ce que le programme doit afficher

Une seule `Connection`, ouverte au début dans un `try-with-resources`. Chaque `PreparedStatement` et chaque `ResultSet` a aussi son propre `try-with-resources`. Les requêtes sont écrites dans des blocs de texte `"""`, et nomment leurs colonnes (pas de `SELECT *`).

**a. La version de la base**

```
Connecté à PostgreSQL 18.6 (Debian 18.6-1.pgdg13+2)
```

**b. Les exercices, triés par nom**

```
Développé couché (CHEST)
Squat (LEGS)
```

**c. Les séries de la séance**, dans l'ordre. L'identifiant de la séance est passé en **paramètre `?`**, et non écrit dans le texte de la requête.

```
Série 1 : Développé couché, 80.00 kg × 8 @7.0
Série 2 : Développé couché, 85.00 kg × 6 @8.0
Série 3 : Développé couché, 90.00 kg × 3 @9.0
```

**d. Le meilleur 1RM par exercice** (ta requête **e** de l'étape 3)

```
Meilleur 1RM, Développé couché : 102.00 kg
```

### 5. Une question pour préparer l'étape 5

Essaie de construire un objet `Exercise` à partir d'une ligne que tu viens de lire. **À observer** : que devient l'identifiant lu en base ? Ne cherche pas à corriger : ce sera le point de départ de l'étape 5.

## 🔨 Casse-le exprès

Lis à chaque fois le message complet de l'exception, puis remets tout en ordre.

1. **La base est arrêtée** : `docker compose stop`, puis lance le programme. Relance la base ensuite avec `docker compose start`.
2. **Le mauvais mot de passe** : change-le dans la configuration de lancement.
3. **Le driver absent** : mets la dépendance PostgreSQL en commentaire, puis recharge Maven. **À observer** : ton code **compile-t-il** toujours ? Et à l'exécution ?
4. **Une colonne qui n'existe pas** : lis `rows.getString("nom")` au lieu de `"name"`.
5. **Le curseur oublié** : pour les exercices, remplace ta boucle `while (rows.next())` par une lecture directe de la première ligne, sans appeler `next()`.

## Critères de validation
- [x] Le driver est dans le `pom.xml`, en version `42.7.14` et en scope `runtime`
- [x] Aucun secret dans le code : les trois valeurs viennent des variables d'environnement, avec un *fail fast* si l'une manque
- [x] Le programme affiche la version de la base, les 2 exercices, les 3 séries et le meilleur 1RM (102.00 kg)
- [x] L'identifiant de la séance est passé en paramètre `?`
- [x] Chaque `Connection`, `PreparedStatement` et `ResultSet` est fermé par un `try-with-resources`
- [x] Les 5 expériences du « casse-le exprès » sont faites, et le code est remis en ordre
- [ ] Les commits sont au format conventionnel, et poussés

## Commits proposés
- `build: ajoute le driver JDBC PostgreSQL`
- `feat(jdbc): lit les exercices, les séries et les records avec JDBC`
- `docs(module-02): ajoute le cours et le TP de l'étape 4`
