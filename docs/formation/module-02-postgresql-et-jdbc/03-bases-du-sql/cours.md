# Cours, module 2, étape 3 : les bases du SQL

> Ranger les données dans des tables, faire respecter des règles par la base elle-même, puis lire, croiser et calculer. Tout se passe dans psql, sans une ligne de Java.
> TP associé : [tp.md](tp.md) · Sommaire du module : [README.md](../README.md)

## 1. Le modèle relationnel

🍳 L'archive de Forge est une **armoire de classeurs**. Chaque classeur contient des **fiches toutes au même format** : les mêmes rubriques, dans le même ordre.

⚙️

| 🍳 Image | ⚙️ Terme | Ce que tu connais en Java |
|---|---|---|
| Un classeur | une **table** | une classe |
| Une rubrique du formulaire | une **colonne**, avec un type | un attribut |
| Une fiche | une **ligne** | un objet |

Le **SQL** est le langage qui permet de parler à l'archiviste. On ne lui dit pas **comment** chercher, on lui décrit **ce qu'on veut** : « donne-moi les séries de squat, triées par date ».

**Les conventions d'écriture** :
- les noms de tables et de colonnes en **`snake_case`**, les tables au **pluriel** (`workout_sessions`),
- les mots-clés SQL en **majuscules** (`SELECT`, `FROM`), par convention de lisibilité,
- chaque instruction se termine par **`;`**,
- `-- …` est un commentaire,
- ⚠️ **un texte s'écrit entre guillemets simples** : `'Squat'`. Les guillemets doubles (`"Squat"`) désignent un **nom de colonne ou de table**, pas un texte.

## 2. Les types

Chaque colonne a un **type**, et la base refuse toute valeur qui ne lui correspond pas.

| Type SQL | Contient | Équivalent Java |
|---|---|---|
| `uuid` | un identifiant unique | `UUID` |
| `text` | du texte, sans limite de longueur | `String` |
| `integer` | un entier | `int` |
| `numeric(6,2)` | un nombre **exact** : 6 chiffres en tout, dont 2 après la virgule | `BigDecimal` (ou `double`) |
| `date` | une date, sans heure | `LocalDate` |
| `boolean` | vrai ou faux | `boolean` |

**Pourquoi `numeric` plutôt qu'un nombre à virgule flottante ?** Souviens-toi du module 0 : en `double`, `0.1 + 0.2` donne `0.30000000000000004`. `numeric` stocke la valeur **exacte**. Pour des kilos, comme pour de l'argent, c'est ce qu'on veut.

**Et les enums ?** PostgreSQL sait créer des types énumérés, mais le plus simple et le plus souple est une colonne `text` avec une contrainte qui liste les valeurs autorisées (section 3).

## 3. Les contraintes : les règles que la base fait respecter

🍳 L'archiviste **refuse** toute fiche non conforme : une rubrique obligatoire laissée vide, un numéro déjà attribué, une valeur hors limites.

⚙️

| Contrainte | Ce qu'elle garantit | Exemple |
|---|---|---|
| `PRIMARY KEY` | identifie chaque ligne : valeur **unique** et **obligatoire** | `id uuid PRIMARY KEY` |
| `NOT NULL` | la colonne ne peut pas être vide | `title text NOT NULL` |
| `UNIQUE` | pas deux lignes avec la même valeur | `email text NOT NULL UNIQUE` |
| `CHECK (…)` | la valeur respecte une condition | `CHECK (price >= 0)` |
| `REFERENCES` | la valeur existe dans une autre table (section 4) | `REFERENCES members (id)` |

**`NULL`** signifie « **pas de valeur** ». Ce n'est ni 0, ni un texte vide. Pour le tester, on écrit `IS NULL` ou `IS NOT NULL`, **jamais** `= NULL`.

**Mais ces règles existent déjà dans ton code Java !** Oui : ton `SetEntry` refuse déjà 0 répétition. On les écrit **aussi** dans la base, parce que le code Java n'est pas le seul à pouvoir écrire dedans : une requête tapée à la main dans psql, un autre programme, ou un bug. C'est la **défense en profondeur** : chaque couche protège les données, sans compter sur les autres.

## 4. Les relations : clé primaire et clé étrangère

🍳 La fiche d'un emprunt ne recopie pas tout le livre ni tout l'adhérent. Elle note seulement **leurs numéros de fiche**. Et l'archiviste vérifie que ces numéros **existent vraiment**.

⚙️
- **La clé primaire** identifie une ligne dans **sa** table.
- **La clé étrangère** est une colonne qui contient la clé primaire d'une ligne d'**une autre** table. La base garantit que cette ligne existe : c'est l'**intégrité référentielle**.

**Une liste devient une table.** En Java, un adhérent peut avoir une `List` d'emprunts. En SQL, une colonne ne contient qu'**une** valeur. Les emprunts vont donc dans **leur propre table**, et **chaque emprunt porte le numéro de son adhérent**. Dans une relation « un adhérent a plusieurs emprunts », c'est toujours le côté « plusieurs » qui porte la clé étrangère.

**Que se passe-t-il quand on supprime la ligne référencée ?**

| Réglage de la clé étrangère | Effet |
|---|---|
| *(par défaut)* | la suppression est **refusée** tant que d'autres lignes y font référence |
| `ON DELETE CASCADE` | les lignes qui y font référence sont **supprimées avec elle** |

On choisit `CASCADE` quand les lignes n'ont **pas de sens sans leur parent** : des emprunts sans adhérent, des séries sans séance.

**La clé primaire composée.** Certaines lignes n'ont pas d'identité propre : elles se reconnaissent par **une combinaison** de colonnes. On écrit alors `PRIMARY KEY (colonne_a, colonne_b)` à la fin de la table. C'est le pendant, en base, de la distinction entre **entité** et **valeur** du module 1.

## 5. Créer des tables

Exemple sur un autre sujet, la bibliothèque du module 1 :

```sql
CREATE TABLE members (
    id    uuid PRIMARY KEY,
    name  text NOT NULL,
    email text NOT NULL UNIQUE
);

CREATE TABLE books (
    id    uuid PRIMARY KEY,
    title text NOT NULL,
    genre text NOT NULL CHECK (genre IN ('NOVEL', 'SCIENCE', 'COMIC')),   -- l'équivalent d'un enum
    price numeric(6,2) NOT NULL CHECK (price >= 0)
);

CREATE TABLE loans (
    book_id     uuid NOT NULL REFERENCES books (id),                      -- refus de supprimer un livre emprunté
    member_id   uuid NOT NULL REFERENCES members (id) ON DELETE CASCADE,  -- les emprunts partent avec l'adhérent
    loan_date   date NOT NULL,
    return_date date,                                                     -- NULL tant que le livre n'est pas rendu
    PRIMARY KEY (book_id, loan_date)                                      -- un emprunt = un livre + une date
);
```

**L'ordre compte.** `loans` fait référence à `books` et à `members` : ces deux tables doivent exister **avant**. Pour supprimer, c'est l'inverse : on commence par la table qui dépend des autres.

**Un script qu'on peut relancer.** En tête de fichier, on supprime les tables si elles existent, dans l'ordre inverse de leur création :

```sql
DROP TABLE IF EXISTS loans;
DROP TABLE IF EXISTS books;
DROP TABLE IF EXISTS members;
```

On peut ainsi relancer le script autant de fois qu'on veut pendant la mise au point. ⚠️ Il **efface les données** à chaque fois : c'est une méthode de développement. Au module 4, Flyway fera évoluer le schéma sans rien perdre.

## 6. Écrire et lire des données

**Insérer**

```sql
INSERT INTO members (id, name, email)
VALUES (gen_random_uuid(), 'Alice', 'alice@exemple.com');     -- gen_random_uuid() fabrique un UUID
```

**Lire**

```sql
SELECT title, price          -- les colonnes voulues (* pour toutes)
FROM books                   -- la table
WHERE genre = 'NOVEL'        -- le filtre sur les lignes
ORDER BY title               -- le tri (DESC pour l'ordre inverse)
LIMIT 10;                    -- au maximum 10 lignes
```

**Modifier et supprimer**

```sql
UPDATE loans
SET return_date = CURRENT_DATE
WHERE book_id = '…' AND return_date IS NULL;

DELETE FROM members
WHERE email = 'alice@exemple.com';
```

⚠️ **Un `UPDATE` ou un `DELETE` sans `WHERE` s'applique à toutes les lignes de la table.** C'est l'accident le plus classique en SQL. Écris toujours le `WHERE` en premier.

## 7. Croiser les tables : les jointures

### Les données de l'exemple

Cette section et la suivante utilisent toutes les mêmes données, celles de la bibliothèque. Dans la table `loans`, les colonnes contiennent en réalité des identifiants : on affiche ici les noms, pour que ce soit lisible.

**`books`**

| title | genre | price |
|---|---|---|
| Dune | NOVEL | 9.90 |
| Fondation | NOVEL | 8.50 |
| Cosmos | SCIENCE | 0.00 |
| Astérix | COMIC | 12.00 |

**`members`** : Alice, Bob et Chloé.

**`loans`**

| livre | adhérent | loan_date |
|---|---|---|
| Dune | Alice | 2026-10-01 |
| Cosmos | Alice | 2026-10-03 |
| Dune | Bob | 2026-10-05 |
| Astérix | Alice | 2026-10-07 |

Trois choses à garder en tête : **Dune** a été emprunté deux fois, **Fondation** ne l'a jamais été, et **Chloé** n'a jamais rien emprunté.

### `JOIN` : agrafer les fiches qui vont ensemble

🍳 Tu poses deux classeurs côte à côte : les livres et les emprunts. Pour chaque fiche de livre, tu cherches dans l'autre classeur les fiches d'emprunt qui portent **son numéro**, et tu **agrafes** chaque paire trouvée.

⚙️

```sql
SELECT b.title, l.loan_date
FROM books b
JOIN loans l ON l.book_id = b.id;     -- b et l sont des alias, pour raccourcir
```

| title | loan_date |
|---|---|
| Astérix | 2026-10-07 |
| Cosmos | 2026-10-03 |
| Dune | 2026-10-01 |
| Dune | 2026-10-05 |

Deux choses à remarquer :
- **Dune apparaît deux fois.** Le résultat contient **une ligne par paire agrafée**. Une jointure peut donc multiplier les lignes.
- **Fondation a disparu.** Aucune fiche d'emprunt ne porte son numéro : il n'y avait rien à agrafer, et la ligne n'apparaît pas dans le résultat.

### `LEFT JOIN` : garder toutes les lignes d'une table

🍳 Cette fois, la table des livres est une **liste d'appel**. Tu veux **tous** les noms de la liste dans le résultat, sans exception. Pour chacun, tu cherches ses emprunts. Quand tu n'en trouves aucun, tu gardes **quand même** le livre, et tu **laisses vides** les cases des emprunts.

⚙️ La « table de gauche », c'est tout simplement **celle qui est écrite avant `LEFT JOIN`** dans la requête, puisqu'on la lit de gauche à droite. C'est elle, la liste d'appel : **toutes ses lignes sont gardées**. La table écrite après, à droite, est celle **où l'on cherche** des correspondances.

```sql
SELECT b.title, l.loan_date
FROM books b              -- à gauche : la liste d'appel, toutes ses lignes seront gardées
LEFT JOIN loans l         -- à droite : on y cherche des correspondances
       ON l.book_id = b.id;
```

| title | loan_date |
|---|---|
| Astérix | 2026-10-07 |
| Cosmos | 2026-10-03 |
| Dune | 2026-10-01 |
| Dune | 2026-10-05 |
| **Fondation** | *(vide : `NULL`)* |

La seule différence avec le `JOIN` porte sur les lignes **sans correspondance** :

| Livre | Avec `JOIN` | Avec `LEFT JOIN` |
|---|---|---|
| Dune (2 emprunts) | 2 lignes | 2 lignes |
| Cosmos, Astérix (1 emprunt chacun) | 1 ligne chacun | 1 ligne chacun |
| Fondation (aucun emprunt) | **absent** | **1 ligne**, avec les colonnes d'emprunt à `NULL` |

**L'ordre des tables change donc le résultat.** Place à gauche la table dont tu veux garder **toutes** les lignes. Il existe aussi `RIGHT JOIN`, qui garde toutes les lignes de droite, mais on l'utilise rarement : il suffit d'inverser l'ordre des tables.

### Trouver ce qui n'a pas de correspondance

🍳 Dans la liste d'appel complétée, tu ne gardes que les noms dont **la case est restée vide**.

⚙️ C'est un `LEFT JOIN`, suivi d'un `WHERE` qui ne garde que les lignes où une colonne de droite vaut `NULL` :

```sql
SELECT b.title
FROM books b
LEFT JOIN loans l ON l.book_id = b.id
WHERE l.book_id IS NULL;          -- la case de l'emprunt est restée vide
```

Résultat : **Fondation**, le seul livre jamais emprunté.

On teste `l.book_id` parce que c'est une colonne **obligatoire** dans `loans` : quand une correspondance existe, elle n'est jamais vide. Si elle vaut `NULL`, c'est forcément qu'aucune correspondance n'a été trouvée.

## 8. Calculer : agrégations, `GROUP BY` et `CASE`

Les exemples utilisent les mêmes données qu'à la section 7.

### Le principe : plusieurs lignes entrent, une seule sort

🍳 Plutôt que de sortir toutes les fiches et de compter toi-même, tu demandes le résultat à l'archiviste. Il parcourt les fiches et te rend **un seul chiffre**.

⚙️ Les **fonctions d'agrégation** :

| Fonction | Ce qu'elle renvoie |
|---|---|
| `COUNT(*)` | le nombre de **lignes** |
| `COUNT(colonne)` | le nombre de valeurs **non vides** (non `NULL`) dans cette colonne |
| `SUM(…)` | la somme |
| `MAX(…)` / `MIN(…)` | la plus grande / la plus petite valeur |
| `AVG(…)` | la moyenne |

```sql
SELECT COUNT(*)             AS nb_livres,
       SUM(price)           AS total,
       MAX(price)           AS plus_cher,
       ROUND(AVG(price), 2) AS moyenne
FROM books;
```

| nb_livres | total | plus_cher | moyenne |
|---|---|---|---|
| 4 | 30.40 | 12.00 | 7.60 |

Les 4 livres sont entrés, et **une seule ligne** est sortie. `AS` donne un nom à chaque colonne du résultat, et `ROUND(…, 2)` arrondit à 2 décimales.

### Calculer sur chaque ligne, puis agréger

À l'intérieur d'une agrégation, on peut écrire un **calcul**. La base l'applique d'abord à **chaque ligne**, puis elle agrège les résultats :

```sql
SELECT SUM(price * 1.2) AS total_ttc
FROM books;
```

| Livre | `price` | `price * 1.2` |
|---|---|---|
| Dune | 9.90 | 11.88 |
| Fondation | 8.50 | 10.20 |
| Cosmos | 0.00 | 0.00 |
| Astérix | 12.00 | 14.40 |
| | **`SUM`** | **36.48** |

C'est exactement la forme de ta requête **d** : `reps × weight_kg` pour chaque série, puis la somme de tous ces volumes.

### Une formule avec une division : le piège des entiers

Un calcul SQL s'écrit **comme en Java** : mêmes opérateurs (`+`, `-`, `*`, `/`), mêmes parenthèses. La seule différence : à la place des variables, on écrit des **noms de colonnes**. Pour chaque ligne, la base remplace chaque colonne par la valeur de cette ligne, comme le ferait une boucle `for` sur la table.

Exemple : un prix TTC, avec un taux de TVA rangé dans une colonne **entière** `vat_rate` (20 pour 20 %).

```sql
SELECT title, price, vat_rate,
       price * (1 + vat_rate / 100.0) AS price_ttc
FROM books;
```

| title | price | vat_rate | `vat_rate / 100.0` | `price_ttc` | Avec `/ 100` à la place |
|---|---|---|---|---|---|
| Dune | 9.90 | 20 | 0.20 | **11.88** | 9.90 ❌ |
| Astérix | 12.00 | 5 | 0.05 | **12.60** | 12.00 ❌ |

⚠️ `vat_rate` et `100` sont **deux entiers** : `20 / 100` donne `0` en division entière, le prix ne change pas, et **aucune erreur** ne prévient. Avec `100.0`, l'un des deux est décimal, et la division donne bien `0.20`. Pour la formule d'Epley, c'est la même chose avec `reps / 30.0`.

### `GROUP BY` : un calcul par groupe

🍳 Tu commences par trier les fiches en **piles** : une pile par genre. Puis tu fais le calcul sur **chaque pile**, séparément. Tu obtiens **une ligne de résultat par pile**.

```
Pile NOVEL   : Dune (9.90), Fondation (8.50)   →  2 livres, total 18.40
Pile SCIENCE : Cosmos (0.00)                   →  1 livre,  total  0.00
Pile COMIC   : Astérix (12.00)                 →  1 livre,  total 12.00
```

⚙️

```sql
SELECT genre, COUNT(*) AS nb_livres, SUM(price) AS total
FROM books
GROUP BY genre;
```

| genre | nb_livres | total |
|---|---|---|
| COMIC | 1 | 12.00 |
| NOVEL | 2 | 18.40 |
| SCIENCE | 1 | 0.00 |

⚠️ **La règle du `GROUP BY`** : dans le `SELECT`, chaque colonne doit être **soit dans le `GROUP BY`, soit dans une fonction d'agrégation**. Sinon :

```sql
SELECT genre, title, COUNT(*) FROM books GROUP BY genre;
```

```
ERROR:  column "books.title" must appear in the GROUP BY clause or be used in an aggregate function
```

**Pourquoi ?** La pile NOVEL contient **deux** titres, Dune et Fondation. Lequel afficher sur l'unique ligne de cette pile ? La base refuse de choisir au hasard.

### Une jointure, puis un `GROUP BY`

Le nombre d'emprunts par adhérent :

```sql
SELECT m.name, COUNT(*) AS nb_emprunts
FROM loans l
JOIN members m ON m.id = l.member_id
GROUP BY m.name;
```

| name | nb_emprunts |
|---|---|
| Alice | 3 |
| Bob | 1 |

**Où est Chloé ?** Elle n'a aucun emprunt : avec un `JOIN`, elle disparaît avant même que les piles soient faites. Pour l'avoir avec 0, il faut la mettre dans la **liste d'appel** : un `LEFT JOIN`, avec `members` à gauche.

```sql
SELECT m.name, COUNT(l.book_id) AS nb_emprunts
FROM members m
LEFT JOIN loans l ON l.member_id = m.id
GROUP BY m.name;
```

⚠️ **Et là, `COUNT(*)` et `COUNT(colonne)` ne donnent plus le même résultat :**

| name | `COUNT(*)` | `COUNT(l.book_id)` |
|---|---|---|
| Alice | 3 | 3 |
| Bob | 1 | 1 |
| Chloé | **1** ❌ | **0** ✅ |

Avec le `LEFT JOIN`, Chloé a **une ligne**, dont les cases d'emprunt sont vides. `COUNT(*)` compte les lignes, et trouve donc 1. `COUNT(l.book_id)` compte les valeurs **non vides** de la colonne, et trouve 0.

### `CASE` : un `if / else` appliqué à chaque ligne

🍳 Une règle que l'on applique à chaque fiche, **avant** de faire les calculs.

```sql
SELECT title, price,
       CASE WHEN genre = 'COMIC' THEN price * 0.9   -- 10 % de remise sur les BD
            ELSE price
       END AS prix_effectif
FROM books;
```

| title | price | prix_effectif |
|---|---|---|
| Astérix | 12.00 | 10.80 |
| Dune | 9.90 | 9.90 |
| Fondation | 8.50 | 8.50 |
| Cosmos | 0.00 | 0.00 |

### Tout ensemble : un `CASE` dans un `MAX`, par groupe

```sql
SELECT genre,
       MAX(CASE WHEN genre = 'COMIC' THEN price * 0.9 ELSE price END) AS prix_max_effectif
FROM books
GROUP BY genre;
```

Cette requête se lit en **trois temps** :
1. **`CASE`** calcule le prix effectif de **chaque livre** (le tableau précédent),
2. **`GROUP BY`** range les livres en **piles**, une par genre,
3. **`MAX`** garde **le plus grand** prix effectif de chaque pile.

| genre | prix_max_effectif |
|---|---|
| COMIC | 10.80 |
| NOVEL | 9.90 |
| SCIENCE | 0.00 |

C'est la structure de ta requête **e** : la formule d'Epley à la place de la remise, et l'exercice à la place du genre.

### Filtrer les groupes : `HAVING`

- **`WHERE`** filtre les **lignes**, **avant** de faire les piles.
- **`HAVING`** filtre les **piles**, **après** le calcul.

```sql
SELECT genre, COUNT(*) AS nb_livres
FROM books
GROUP BY genre
HAVING COUNT(*) > 1;              -- seulement les genres qui ont plus d'un livre
```

Résultat : **NOVEL**, avec 2 livres.

### L'ordre dans lequel la base travaille

On n'écrit pas une requête dans l'ordre où la base l'exécute :

| Ordre | Clause | Ce qu'elle fait |
|---|---|---|
| 1 | `FROM` et `JOIN` | rassembler les lignes |
| 2 | `WHERE` | écarter des lignes |
| 3 | `GROUP BY` | faire les piles |
| 4 | `HAVING` | écarter des piles |
| 5 | `SELECT` | calculer les colonnes du résultat : agrégations, `CASE`, alias `AS` |
| 6 | `ORDER BY` | trier |
| 7 | `LIMIT` | garder les N premières lignes |

C'est pour ça qu'on ne peut pas utiliser dans un `WHERE` un nom défini avec `AS` dans le `SELECT` : au moment du `WHERE`, il n'existe pas encore.

### Arrondir, et le piège de la division entière

- **`ROUND(valeur, 2)`** arrondit à 2 décimales. Sans lui, la base garde toute la précision de ses calculs : `SUM(price * 1.2)` s'affiche `36.480`.
- ⚠️ **La division entière existe aussi en SQL.** `7 / 2` donne `3`, parce que les deux nombres sont entiers. Pour une division décimale, l'un des deux doit être décimal : `7 / 2.0` donne `3.5`. C'est le même piège que le `30` et le `30.0` de la formule d'Epley, au module 0.

## 9. Exécuter un fichier SQL

On range le SQL dans des fichiers `.sql`, versionnés avec le code, et on les envoie à psql :

```bash
docker compose exec -T db psql -U forge -d forge < db/schema.sql
```

- **`< db/schema.sql`** envoie le contenu du fichier à la commande, comme si tu le tapais au clavier.
- **`-T`** indique à Docker de ne pas ouvrir de terminal interactif, puisque l'entrée vient d'un fichier.

psql affiche le résultat de chaque instruction. Par défaut, il **continue après une erreur** : relis donc bien toute la sortie, pas seulement la dernière ligne.
