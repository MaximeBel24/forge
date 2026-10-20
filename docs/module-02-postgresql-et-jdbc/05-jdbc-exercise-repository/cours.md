# Cours, module 2, étape 5 : un repository JDBC

> Écrire une vraie implémentation de `ExerciseRepository`, branchée sur PostgreSQL, et la tester contre une vraie base. En chemin : reconstituer un objet lu en base, transformer une `SQLException` en exception maison, et confier l'ouverture des connexions à un seul objet.
> TP associé : [tp.md](tp.md) · Sommaire du module : [README.md](../README.md)

## 1. Reconstituer un objet lu en base

🍳 Ton moule actuel, le constructeur d'`Exercise`, **tamponne un nouveau numéro** sur chaque objet. C'est parfait pour un exercice qui **naît** dans le programme. Mais pour un exercice qui **existe déjà** dans l'archive, il faut un **second moule**, qui accepte le numéro d'origine au lieu d'en inventer un.

⚙️ On écrit donc **deux constructeurs**, et le premier **délègue** au second avec `this(…)` :

```java
public class Book {

    private final UUID id;
    private final String title;

    public Book(String title) {                    // un livre qui NAÎT dans le programme
        this(UUID.randomUUID(), title);            // → délègue au constructeur complet
    }

    public Book(UUID id, String title) {           // un livre qui EXISTE DÉJÀ (lu en base)
        this.id = Objects.requireNonNull(id, "id est obligatoire");
        this.title = Objects.requireNonNull(title, "title est obligatoire");
    }
}
```

- **`this(…)`** appelle un autre constructeur de la même classe. Il doit être la **toute première instruction** du constructeur.
- **Les règles sont écrites une seule fois**, dans le constructeur complet. Les deux façons de créer un livre passent donc par les mêmes vérifications.

**Une alternative que tu croiseras : les méthodes de fabrique nommées.** Le constructeur devient `private`, et deux méthodes `static` disent clairement l'intention : `Book.create(title)` et `Book.restore(id, title)`. C'est plus explicite, mais il faut alors remplacer tous les `new Book(…)` du projet. Pour Forge, les deux constructeurs suffisent.

## 2. Une exception maison pour les erreurs de stockage

### Le problème

Presque toutes les méthodes de JDBC peuvent lever une `SQLException`, qui est une exception **vérifiée**. Or ton interface `ExerciseRepository` ne la déclare pas, et ne doit pas la déclarer :
- **l'interface est un contrat indépendant du stockage.** `InMemoryExerciseRepository` ne lève jamais de `SQLException`. Si l'interface la déclarait, elle serait soudée à JDBC : c'est le couplage du module 1,
- **les services ne sauraient pas quoi en faire.** Un service ne peut rien réparer quand la base est injoignable. L'obliger à attraper ou à déclarer cette exception ne ferait qu'encombrer tout le code.

### La solution : emballer, en gardant la cause

Comme pour l'`IOException` de ton `FileRecordNotifier`, on attrape l'exception vérifiée, et on lève une exception **non vérifiée** à la place. Cette fois, on crée **sa propre classe d'exception** :

```java
public class StorageException extends RuntimeException {    // RuntimeException → non vérifiée

    public StorageException(String message, Throwable cause) {
        super(message, cause);                               // le constructeur de RuntimeException fait le travail
    }
}
```

Et dans un repository :

```java
} catch (SQLException e) {
    throw new StorageException("Impossible de lire le livre " + id, e);
}
```

- **Le message dit ce que tu essayais de faire**, avec le contexte (l'identifiant). L'exception d'origine dit seulement ce que la base a répondu.
- **La cause (`e`) est conservée.** La stack trace affichera ton message en haut, puis la `SQLException` d'origine, dans une section `Caused by:`. Sans la cause, la vraie raison de l'échec serait **perdue**.

> 💡 Spring fait exactement ça : il transforme toutes les `SQLException` en une famille d'exceptions non vérifiées, dont la mère s'appelle… `DataAccessException`.

## 3. Une fabrique de connexions

🍳 Plutôt que chaque repository garde dans un coin le numéro de téléphone et le code d'accès de l'archiviste, on confie ces informations à **un seul standardiste**. Quand un repository a besoin d'une ligne, il la lui demande.

⚙️ Une petite classe connaît l'URL, l'utilisateur et le mot de passe, et sait **ouvrir une connexion**. Les repositories la **reçoivent par leur constructeur** : c'est encore l'injection de dépendances.

```java
public class ConnectionFactory {

    private final String url;
    private final String user;
    private final String password;

    public ConnectionFactory(String url, String user, String password) {
        this.url = Objects.requireNonNull(url, "url est obligatoire");
        this.user = Objects.requireNonNull(user, "user est obligatoire");
        this.password = Objects.requireNonNull(password, "password est obligatoire");
    }

    public static ConnectionFactory fromEnvironment(String database) {     // méthode de fabrique
        return new ConnectionFactory(
                "jdbc:postgresql://localhost:5432/" + database,
                requiredEnv("LIBRARY_DB_USER"),
                requiredEnv("LIBRARY_DB_PASSWORD"));
    }

    public Connection open() throws SQLException {
        return DriverManager.getConnection(url, user, password);
    }

    private static String requiredEnv(String name) { /* … comme dans JdbcDemo … */ }
}
```

**Une connexion par opération.** Chaque méthode du repository ouvre sa connexion, l'utilise, puis la ferme avec un `try-with-resources`. C'est simple et sûr : aucune connexion ne reste ouverte par erreur.

Le prix : ouvrir une connexion prend quelques millisecondes (réseau, authentification). Les vraies applications utilisent donc un **pool de connexions**, qui garde quelques connexions ouvertes et les prête à la demande. Spring Boot en fournit un automatiquement, **HikariCP**, au module 4.

## 4. `save` : ranger, ou remplacer

Dans ton `InMemoryExerciseRepository`, `save` fait un `put` dans la `HashMap` : il **ajoute** l'exercice, ou le **remplace** si l'identifiant existe déjà. Ton implémentation JDBC doit respecter **le même contrat**.

Un simple `INSERT` ne suffit pas : il échouerait au second `save` du même exercice, à cause de la clé primaire. PostgreSQL propose un **`INSERT … ON CONFLICT`**, qu'on appelle aussi *upsert* (*update* + *insert*) :

```sql
INSERT INTO books (id, title, genre)
VALUES (?, ?, ?)
ON CONFLICT (id) DO UPDATE           -- si cet id existe déjà…
SET title = EXCLUDED.title,          -- … remplace par les nouvelles valeurs
    genre = EXCLUDED.genre;
```

`EXCLUDED` désigne la ligne qu'on **essayait** d'insérer.

⚠️ `ON CONFLICT (id)` ne gère que les conflits **sur l'identifiant**. Un doublon sur une autre contrainte, par exemple un nom déjà pris par un **autre** exercice, lève toujours une erreur. C'est voulu : c'est la contrainte `UNIQUE` qui fait son travail.

Pour un `INSERT`, un `UPDATE` ou un `DELETE`, on appelle **`executeUpdate()`**, qui renvoie le **nombre de lignes** touchées.

Pour ranger un enum dans une colonne, et pour le relire : voir la section suivante. La méthode `save` complète, case par case, est détaillée en section 6.2.

## 5. Les enums entre Java et la base

### Le principe : deux langues, et un traducteur dans chaque sens

🍳 La base et ton code ne parlent pas la même langue :
- **la base ne connaît que du texte.** Dans la colonne `genre`, il est écrit `'NOVEL'`, c'est tout,
- **ton code Java veut un enum.** Le constructeur de `Book` attend un `Genre`, pas un `String`, et le compilateur refuse tout le reste.

Il faut donc un **traducteur dans chaque sens** :

| Sens | Traducteur | Il prend… | Il rend… |
|---|---|---|---|
| **Base → Java** (lire) | `Genre.valueOf(texte)` | un `String` : `"NOVEL"` | un `Genre` : `Genre.NOVEL` |
| **Java → base** (écrire) | `genre.name()` | un `Genre` : `Genre.NOVEL` | un `String` : `"NOVEL"` |

Ces deux méthodes existent **dans tous les enums**, sans que tu aies à les écrire : Java les génère automatiquement.

Les exemples de cette section ajoutent un **genre** au livre : `Book(UUID id, String title, Genre genre)`, avec `enum Genre { NOVEL, SCIENCE, COMIC }`.

### Lire : d'abord lire le texte, ensuite le convertir

Le chemin complet, type par type :

```
colonne genre  →  rows.getString("genre")  →  "NOVEL"   →  Genre.valueOf(…)  →  Genre.NOVEL  →  constructeur
  (en base)                                    (String)                          (Genre) ✅
```

**La version détaillée**, avec le type de chaque variable :

```java
private Book toBook(ResultSet rows) throws SQLException {
    UUID id          = rows.getObject("id", UUID.class);
    String title     = rows.getString("title");
    String genreText = rows.getString("genre");       // 1. lire : un String, "NOVEL"
    Genre genre      = Genre.valueOf(genreText);       // 2. convertir : un Genre, Genre.NOVEL
    return new Book(id, title, genre);                 // le constructeur reçoit bien un Genre ✅
}
```

Le `String` `genreText` ne va **jamais** dans le constructeur. Il sert seulement à nourrir `valueOf`, et c'est **ce que renvoie `valueOf`** qu'on passe au constructeur.

**La version courte**, sans variable intermédiaire. Java exécute les appels imbriqués **de l'intérieur vers l'extérieur** : d'abord `getString`, ensuite `valueOf`.

```java
return new Book(rows.getObject("id", UUID.class),
                rows.getString("title"),
                Genre.valueOf(rows.getString("genre")));
```

Les deux versions font exactement la même chose. La version détaillée est plus facile à relire et à déboguer : on voit le type de chaque étape.

💡 **Nomme différemment les deux formes de la même donnée** : `genreText` pour le texte, `genre` pour l'enum. Avec deux noms trop proches, une valeur en dur (`Genre.valueOf("NOVEL")`) peut se glisser à la place de la variable, sans aucune erreur, et tous tes objets auraient alors le même genre.

### Écrire : `name()`, puis `setString`

```java
statement.setObject(1, book.getId());
statement.setString(2, book.getTitle());
statement.setString(3, book.getGenre().name());      // Genre.NOVEL → "NOVEL"
```

La colonne est de type `text` : on y écrit le **texte** de la constante, avec `setString`.

### Les erreurs classiques, et leurs messages

J'ai provoqué chacune de ces erreurs. Voici ce que répondent Java et le driver :

| Erreur | Ce qui se passe | Message |
|---|---|---|
| `Genre.valueOf("genre")` : le **nom de la colonne** au lieu de **son contenu** | `valueOf` cherche une constante appelée `genre` | `IllegalArgumentException : No enum constant …Genre.genre` |
| `Genre.valueOf("novel")` | **les majuscules comptent** : la constante s'appelle `NOVEL` | `IllegalArgumentException : No enum constant …Genre.novel` |
| `Genre.valueOf("NOVEL ")` | **une espace en trop suffit** | `IllegalArgumentException : No enum constant …Genre.NOVEL ` |
| `Genre.valueOf(null)` | la colonne était vide (`NULL`) | `NullPointerException : Name is null` |
| `rows.getString("genr")` | une **faute dans le nom de la colonne** | `Le nom de colonne genr n'a pas été trouvé dans ce ResultSet.` |
| `rows.getObject("genre", Genre.class)` | le driver ne sait pas convertir du texte en **ton** enum | `PSQLException : conversion to class … from text not supported` |
| `new Book(id, title, rows.getString("genre"))` | un `String` passé là où le constructeur attend un `Genre` | **erreur de compilation** : le code ne compile même pas |

La dernière ligne est la meilleure des protections : c'est le **typage** qui t'empêche de te tromper. L'erreur apparaît avant même de lancer le programme.

### Pourquoi la conversion ne devrait jamais échouer chez toi

Ta table contient une contrainte `CHECK (genre IN ('NOVEL', 'SCIENCE', 'COMIC'))` : la base **refuse** toute autre valeur. Tant que la liste du `CHECK` et les constantes de l'enum sont **identiques**, `valueOf` trouvera toujours une constante correspondante.

⚠️ **Le jour où tu renommes ou supprimes une constante**, il faut **aussi** :
- mettre à jour les lignes existantes en base (`UPDATE books SET genre = 'FICTION' WHERE genre = 'NOVEL'`),
- et modifier la contrainte `CHECK`.

Sinon, les anciennes lignes contiennent encore l'ancien texte, et `valueOf` échoue à la lecture. Au module 5, Flyway rangera ce genre de changement dans une **migration** versionnée.

### Ce qu'on n'utilise pas, et pourquoi

| Méthode | Ce qu'elle renvoie | Pourquoi on ne s'en sert pas pour la base |
|---|---|---|
| `genre.toString()` | par défaut, le même texte que `name()` | **elle peut être redéfinie** pour un affichage (`"Roman"`). Le jour où quelqu'un le fait, tout ce qui est écrit en base change. `name()`, lui, ne peut **jamais** être redéfini |
| `genre.ordinal()` | la **position** de la constante dans l'enum : 0, 1, 2… | **un simple réordonnancement change tous les numéros.** Ajoute `ESSAY` en tête de l'enum, et tous les romans déjà rangés sous le numéro 0 deviennent des essais, sans aucune erreur |

> 💡 **À retenir pour le module 5** : JPA propose les deux façons de ranger un enum, `@Enumerated(EnumType.STRING)` (le texte) et `@Enumerated(EnumType.ORDINAL)` (la position). Et c'est **`ORDINAL` qui est choisi par défaut**. Tu sauras pourquoi il faut toujours écrire `STRING`.

### Et les enums natifs de PostgreSQL ?

PostgreSQL sait créer un vrai type énuméré : `CREATE TYPE genre AS ENUM ('NOVEL', 'SCIENCE', 'COMIC')`. On ne l'utilise pas dans Forge :
- **en JDBC, une colonne de ce type n'accepte pas directement un `setString`**, il faut une conversion explicite dans la requête,
- **supprimer ou renommer une valeur** d'un type énuméré est bien plus contraignant que de modifier un `CHECK`.

Une colonne `text` avec un `CHECK` offre la même protection, en restant plus simple à faire évoluer.

## 6. Un repository JDBC complet

On reprend le livre avec son genre (section 5) : `Book(UUID id, String title, Genre genre)`, rangé dans cette table :

```sql
CREATE TABLE books (
    id    uuid PRIMARY KEY,
    title text NOT NULL,
    genre text NOT NULL CHECK (genre IN ('NOVEL', 'SCIENCE', 'COMIC'))
);
```

Tout le code de cette section a été exécuté sur une vraie base PostgreSQL avant d'être écrit ici.

### 6.1 Le squelette commun à toutes les méthodes

Que la méthode lise ou écrive, elle suit toujours les mêmes étapes :

| Étape | Ce qu'on fait | En code |
|---|---|---|
| 1 | **Écrire la requête**, avec un `?` par valeur | un bloc de texte `"""` |
| 2 | **Ouvrir la connexion et préparer la requête** | dans les parenthèses d'un `try-with-resources` |
| 3 | **Remplir les cases `?`**, dans l'ordre | `setObject`, `setString`, `setInt`… |
| 4 | **Exécuter** | `executeUpdate()` pour écrire, `executeQuery()` pour lire |
| 5 | **Lire le résultat** *(seulement pour une lecture)* | `if (rows.next())` ou `while (rows.next())`, puis `toBook` |
| 6 | **Traduire l'erreur** | `catch (SQLException e)` → `throw new StorageException(…, e)` |

### 6.2 `save` : écrire une ligne

```java
@Override
public void save(Book book) {
    Objects.requireNonNull(book, "book est obligatoire");        // fail fast, avant tout accès à la base

    String sql = """
            INSERT INTO books (id, title, genre)
            VALUES (?, ?, ?)
            ON CONFLICT (id) DO UPDATE
            SET title = EXCLUDED.title,
                genre = EXCLUDED.genre
            """;                                                   // 1. la requête : 3 cases à remplir

    try (Connection connection = connections.open();               // 2. ouvrir…
         PreparedStatement statement = connection.prepareStatement(sql)) {   // … et préparer

        statement.setObject(1, book.getId());                      // 3. case 1 : l'id (un UUID → setObject)
        statement.setString(2, book.getTitle());                   //    case 2 : le titre (un String)
        statement.setString(3, book.getGenre().name());            //    case 3 : le genre, traduit en texte

        statement.executeUpdate();                                 // 4. exécuter l'écriture

    } catch (SQLException e) {                                     // 6. traduire l'erreur, en gardant la cause
        throw new StorageException("Impossible d'enregistrer le livre " + book.getId(), e);
    }
}
```

**Les cases, une par une :**

| Case | Colonne | Valeur Java | Méthode |
|---|---|---|---|
| 1 | `id` | `book.getId()`, un `UUID` | `setObject` |
| 2 | `title` | `book.getTitle()`, un `String` | `setString` |
| 3 | `genre` | `book.getGenre().name()`, le texte de l'enum | `setString` |

L'ordre des cases suit **l'ordre des `?` dans le texte de la requête**, c'est-à-dire ici l'ordre des colonnes du `VALUES`. Les `EXCLUDED.…` du `ON CONFLICT` ne sont pas des cases : ils réutilisent les valeurs déjà fournies.

**Pas de `ResultSet` dans une écriture.** Un `INSERT` ne renvoie pas de lignes à lire : il n'y a donc ni `executeQuery`, ni `rows.next()`.

**Ce que renvoie `executeUpdate()`** : le **nombre de lignes** touchées, sous la forme d'un `int`. Pour l'*upsert*, c'est toujours **1** : une ligne insérée, ou une ligne mise à jour. On peut donc l'ignorer ici. Il devient précieux pour un `UPDATE … WHERE id = ?` : **0** veut dire qu'aucune ligne ne porte cet identifiant.

```java
int updated = statement.executeUpdate();
if (updated == 0) {
    throw new IllegalArgumentException("Livre introuvable : " + book.getId());
}
```

**Pourquoi le `requireNonNull` en première ligne ?** Sans lui, un `save(null)` planterait plus loin, sur `book.getId()`, avec une `NullPointerException` sans message. Avec lui, le refus est immédiat, et le message dit exactement ce qui manque.

### 6.3 `findById` : lire au plus une ligne

```java
@Override
public Optional<Book> findById(UUID id) {
    String sql = """
            SELECT id, title, genre
            FROM books
            WHERE id = ?
            """;

    try (Connection connection = connections.open();
         PreparedStatement statement = connection.prepareStatement(sql)) {

        statement.setObject(1, id);                                // remplir la case AVANT d'exécuter

        try (ResultSet rows = statement.executeQuery()) {          // d'où ce second try, imbriqué
            if (rows.next()) {                                     // au plus une ligne : un if, pas un while
                return Optional.of(toBook(rows));
            }
            return Optional.empty();                               // aucune ligne : la boîte vide
        }

    } catch (SQLException e) {
        throw new StorageException("Impossible de lire le livre " + id, e);
    }
}
```

**Pourquoi deux `try` ?** Il faut **remplir la case** (`setObject`) **avant** d'exécuter la requête. Or on ne peut pas écrire d'instruction entre les parenthèses d'un `try-with-resources`. On ouvre donc le `ResultSet` dans un second `try`, une fois la case remplie.

### 6.4 `findAll` : lire plusieurs lignes

```java
@Override
public List<Book> findAll() {
    String sql = """
            SELECT id, title, genre
            FROM books
            ORDER BY title
            """;

    try (Connection connection = connections.open();
         PreparedStatement statement = connection.prepareStatement(sql);
         ResultSet rows = statement.executeQuery()) {              // pas de case à remplir : un seul try suffit

        List<Book> books = new ArrayList<>();                      // la liste à remplir
        while (rows.next()) {                                      // une itération par ligne
            books.add(toBook(rows));
        }
        return books;

    } catch (SQLException e) {
        throw new StorageException("Impossible de lire les livres", e);
    }
}
```

- **Un seul `try`.** Il n'y a aucune case à remplir : on peut exécuter la requête directement dans les parenthèses du `try`, et les trois ressources sont fermées ensemble.
- **`ORDER BY title`.** Sans tri explicite, l'ordre des lignes n'est pas garanti (étape 4).
- **Pas besoin de copie défensive.** La liste est **créée à chaque appel** : personne d'autre ne la possède, contrairement à la liste interne d'une séance. On peut donc la renvoyer telle quelle.
- **Aucune ligne ?** La boucle ne tourne pas, et la méthode renvoie une liste **vide**, jamais `null`.

### 6.5 `toBook` : une ligne → un objet

```java
private Book toBook(ResultSet rows) throws SQLException {
    UUID id = rows.getObject("id", UUID.class);
    String title = rows.getString("title");
    Genre genre = Genre.valueOf(rows.getString("genre"));
    return new Book(id, title, genre);                             // le constructeur qui GARDE l'id
}
```

- **Elle lit la ligne sur laquelle se trouve le curseur.** C'est la méthode appelante qui a fait le `next()`, `toBook` ne le fait jamais.
- **Elle déclare `throws SQLException`**, parce que les `get…` peuvent en lever une. Ce n'est pas un problème : c'est une méthode `private`, appelée seulement à l'intérieur des `try` des méthodes publiques, qui se chargent de traduire l'erreur.
- **`findById` et `findAll` l'utilisent toutes les deux.** La transformation d'une ligne en objet n'est écrite qu'une seule fois. C'est très exactement le travail qu'**Hibernate** fera à ta place au module 5.

### 6.6 La classe complète

```java
public class JdbcBookRepository implements BookRepository {

    private final ConnectionFactory connections;

    public JdbcBookRepository(ConnectionFactory connections) {
        this.connections = Objects.requireNonNull(connections, "connections est obligatoire");
    }

    @Override
    public void save(Book book) {
        Objects.requireNonNull(book, "book est obligatoire");
        String sql = """
                INSERT INTO books (id, title, genre)
                VALUES (?, ?, ?)
                ON CONFLICT (id) DO UPDATE
                SET title = EXCLUDED.title,
                    genre = EXCLUDED.genre
                """;
        try (Connection connection = connections.open();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setObject(1, book.getId());
            statement.setString(2, book.getTitle());
            statement.setString(3, book.getGenre().name());
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new StorageException("Impossible d'enregistrer le livre " + book.getId(), e);
        }
    }

    @Override
    public Optional<Book> findById(UUID id) {
        String sql = """
                SELECT id, title, genre
                FROM books
                WHERE id = ?
                """;
        try (Connection connection = connections.open();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setObject(1, id);
            try (ResultSet rows = statement.executeQuery()) {
                if (rows.next()) {
                    return Optional.of(toBook(rows));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new StorageException("Impossible de lire le livre " + id, e);
        }
    }

    @Override
    public List<Book> findAll() {
        String sql = """
                SELECT id, title, genre
                FROM books
                ORDER BY title
                """;
        try (Connection connection = connections.open();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rows = statement.executeQuery()) {
            List<Book> books = new ArrayList<>();
            while (rows.next()) {
                books.add(toBook(rows));
            }
            return books;
        } catch (SQLException e) {
            throw new StorageException("Impossible de lire les livres", e);
        }
    }

    private Book toBook(ResultSet rows) throws SQLException {
        UUID id = rows.getObject("id", UUID.class);
        String title = rows.getString("title");
        Genre genre = Genre.valueOf(rows.getString("genre"));
        return new Book(id, title, genre);
    }
}
```

Les imports : `java.sql.Connection`, `PreparedStatement`, `ResultSet` et `SQLException`, puis `java.util.ArrayList`, `List`, `Objects`, `Optional` et `UUID`.

### 6.7 Écrire ou lire : le récapitulatif

| | Écrire (`save`) | Lire une ligne (`findById`) | Lire plusieurs lignes (`findAll`) |
|---|---|---|---|
| Requête | `INSERT`, `UPDATE`, `DELETE` | `SELECT … WHERE id = ?` | `SELECT … ORDER BY …` |
| Exécution | `executeUpdate()` | `executeQuery()` | `executeQuery()` |
| Ce qu'on récupère | un `int` : le nombre de lignes touchées | un `ResultSet` | un `ResultSet` |
| Lecture | aucune | `if (rows.next())` | `while (rows.next())` |
| Ce que renvoie la méthode | rien (`void`) | un `Optional` | une `List`, éventuellement vide |
| Nombre de `try` | un | deux : la case est remplie avant l'exécution | un : aucune case à remplir |

## 7. Tester un repository JDBC : le test d'intégration

### Test unitaire ou test d'intégration ?

| | Test unitaire | Test d'intégration |
|---|---|---|
| Ce qu'il vérifie | une classe seule, isolée | une classe **avec** ce qu'elle utilise réellement : ici, une vraie base PostgreSQL |
| Vitesse | quelques millisecondes | plus lent : il faut se connecter à la base |
| Ce qu'il lui faut | rien | **la base doit tourner** |
| Dans Forge | `WorkoutSessionTest`, `WorkoutServiceTest`… | `JdbcExerciseRepositoryTest` |

Un fake ne servirait à rien ici : ce qu'on veut vérifier, ce sont **tes requêtes SQL** et **ta transformation des lignes en objets**. Seule une vraie base peut le faire.

### Une base dédiée aux tests

🍳 On ne fait pas les essais de cuisine dans la vaisselle du service.

⚙️ Les tests **effacent** les tables avant chaque test, pour partir d'un état connu. On ne le fait donc **jamais** dans la base de développement, qui contient tes données : on crée une **seconde base**, sur le même serveur, réservée aux tests.

```java
@BeforeEach
void cleanDatabase() throws SQLException {
    try (Connection connection = connections.open();
         PreparedStatement statement = connection.prepareStatement("TRUNCATE loans, books, members")) {
        statement.executeUpdate();
    }
}
```

- **`TRUNCATE`** vide des tables d'un coup, bien plus vite qu'un `DELETE`. On liste ensemble les tables qui se référencent, sinon les clés étrangères le refuseraient.
- **Un test peut déclarer `throws SQLException`**, comme un `main`. Si l'exception survient, le test échoue avec son message.

### Les variables d'environnement des tests

Les tests ont besoin de l'utilisateur et du mot de passe, eux aussi :
- **dans IntelliJ** : **Run → Edit Configurations… → Edit configuration templates… → JUnit → Environment variables**. Ce modèle s'applique aux configurations de test créées **ensuite**. Supprime les anciennes, pour qu'IntelliJ les recrée.
- **dans Git Bash** : `set -a; source .env; set +a`, puis `mvn test`.

⚠️ **Le prix à payer** : à partir de maintenant, `mvn test` exige que **Docker tourne** et que les **variables soient définies**. C'est contraignant, et c'est exactement le problème que réglera **Testcontainers** au module 7 : chaque exécution des tests lancera elle-même une base PostgreSQL toute neuve, puis la jettera.

### Quoi tester sur un repository, et pourquoi

Un repository promet un **contrat** : ranger, retrouver, lister, remplacer. Chaque test vérifie **une promesse** de ce contrat, et doit pouvoir **échouer** si la promesse n'est pas tenue. Les exemples utilisent `JdbcBookRepository` (section 6). Grâce au `TRUNCATE` du `@BeforeEach`, **chaque test démarre avec une base vide**.

#### 1. Ranger, puis retrouver : rien ne se perd en route

**La promesse** : ce qu'on range, on le retrouve à l'identique, **identifiant compris**.

```java
@Test
void savesAndFindsById() {
    Book book = new Book("Dune", Genre.NOVEL);                 // l'id aléatoire suffit : on réutilise book.getId()
    repository.save(book);

    Book found = repository.findById(book.getId()).orElseThrow();

    assertEquals(book.getId(), found.getId());                  // l'identifiant a survécu à l'aller-retour
    assertEquals("Dune", found.getTitle());
    assertEquals(Genre.NOVEL, found.getGenre());
}
```

`orElseThrow()` ouvre la boîte. Si elle est vide, le test échoue tout de suite avec `NoSuchElementException: No value present`, au lieu de planter plus loin sur un `null`.

#### 2. Chercher ce qui n'existe pas : une boîte vide, pas une erreur

**La promesse** : `findById` d'un identifiant inconnu renvoie `Optional.empty()`. Ni `null`, ni exception.

```java
@Test
void returnsEmptyForUnknownId() {
    Optional<Book> found = repository.findById(UUID.randomUUID());   // un id que personne n'a rangé

    assertTrue(found.isEmpty());
}
```

Il n'y a **rien à préparer** : la base est vide. Le test échouerait si la méthode renvoyait `null`, si elle levait une exception, ou si elle oubliait le `if (rows.next())`.

#### 3. Lister : tout, et dans le bon ordre

**La promesse** : `findAll` renvoie **toutes** les lignes, **triées**, quel que soit l'ordre dans lequel elles ont été rangées.

```java
@Test
void findsAllSortedByTitle() {
    repository.save(new Book("Fondation", Genre.NOVEL));        // rangés dans l'ordre INVERSE
    repository.save(new Book("Dune", Genre.NOVEL));             // de l'ordre alphabétique

    List<Book> all = repository.findAll();

    List<String> titles = all.stream().map(Book::getTitle).toList();
    assertEquals(List.of("Dune", "Fondation"), titles);
}
```

- **Pourquoi ranger dans l'ordre inverse ?** Si tu rangeais « Dune » en premier, le test passerait **même sans `ORDER BY`** : la base renverrait les lignes dans leur ordre d'insertion, qui serait aussi le bon. C'est le piège de l'étape 4. En rangeant à l'envers, seul un vrai tri peut faire passer le test.
- **`all.stream().map(Book::getTitle).toList()`** transforme la liste de livres en une liste de titres : un titre par livre, dans le même ordre. On compare ensuite deux `List<String>` avec `assertEquals`, élément par élément. Ici, aucune marge n'est nécessaire : des textes se comparent exactement, contrairement à des `double`.
- **Ce test vérifie aussi le nombre** : une liste de trois titres ne serait pas égale à `List.of("Dune", "Fondation")`.

#### 4. Ranger à nouveau le même livre : il est remplacé, pas dupliqué

**La promesse** : `save` d'un objet dont l'identifiant existe déjà **remplace** la ligne, exactement comme le `put` d'une `HashMap`.

```java
@Test
void updatesExistingBook() {
    Book original = new Book("Dune", Genre.NOVEL);
    repository.save(original);

    Book renamed = new Book(original.getId(), "Dune, édition collector", Genre.NOVEL);   // MÊME id, nouveau titre
    repository.save(renamed);

    assertEquals("Dune, édition collector", repository.findById(original.getId()).orElseThrow().getTitle());
    assertEquals(1, repository.findAll().size());               // remplacé, pas ajouté
}
```

- **Pourquoi un deuxième objet, et pas une modification du premier ?** Parce que `Book` est **immuable** : ses attributs sont `final`, et il n'a pas de setter. Pour « changer » son titre, on crée **une nouvelle version du même livre**, c'est-à-dire un nouvel objet qui porte **le même identifiant**. C'est la notion d'entité du module 1 : un livre, c'est son identifiant, pas l'objet Java qui le représente à un instant donné. C'est ici que le constructeur à **trois** paramètres devient indispensable.
- **Pourquoi deux vérifications ?** La première prouve que la ligne a été **mise à jour**. La seconde prouve qu'**aucune ligne n'a été ajoutée** : la table ne contient qu'un seul livre.

#### 5. Une contrainte violée : traduite en exception maison, avec sa cause

**La promesse** : quand la base refuse une écriture, le repository lève **son** exception (`StorageException`), et garde l'erreur d'origine en cause.

Exemple avec un adhérent, dont l'e-mail est `UNIQUE` :

```java
@Test
void refusesDuplicateEmail() {
    repository.save(new Member("Alice", "alice@exemple.com"));

    StorageException e = assertThrows(StorageException.class,
            () -> repository.save(new Member("Alice bis", "alice@exemple.com")));   // un AUTRE adhérent, même e-mail

    SQLException cause = assertInstanceOf(SQLException.class, e.getCause());       // la cause est gardée…
    assertEquals("23505", cause.getSQLState());                                     // … et c'est une violation d'unicité
    assertEquals(1, repository.findAll().size());                                   // le refus n'a laissé aucune trace
}
```

- **La différence avec le test 4** : ici, le second objet a **un autre identifiant** (le constructeur à deux paramètres en tire un au hasard). Le `ON CONFLICT (id)` ne s'applique donc pas, et c'est la contrainte `UNIQUE` qui refuse.
- **`assertInstanceOf(Type.class, objet)`** vérifie que l'objet est bien de ce type, **et le renvoie converti** dans ce type. On peut ainsi appeler `getSQLState()` dessus.
- **`getSQLState()`** renvoie le **code d'erreur standard** de la base, sur 5 caractères. Les codes qui commencent par `23` désignent une violation de contrainte :

| Code | Contrainte violée |
|---|---|
| `23505` | `UNIQUE` (ou clé primaire) |
| `23503` | clé étrangère |
| `23514` | `CHECK` |
| `23502` | `NOT NULL` |

  Ces codes serviront au module 6 : un `23505` deviendra une réponse HTTP « 409 Conflict : cet e-mail est déjà utilisé ».
- **La dernière ligne** reprend un principe du module 1 : **un refus ne laisse aucune trace**.

#### Récapitulatif

| Test | Ce qu'on fait | Ce qu'on vérifie | Le bug qu'il attrape |
|---|---|---|---|
| ranger et retrouver | `save`, puis `findById` | l'id, le titre, le genre | un constructeur qui perd l'id, une colonne mal lue |
| id inconnu | `findById` d'un id au hasard | `isEmpty()` | un `null`, une exception, un `next()` oublié |
| lister | 2 `save` **dans le désordre**, puis `findAll` | les titres, dans l'ordre | un `ORDER BY` oublié, une ligne perdue |
| remplacer | `save`, puis `save` d'un autre objet **avec le même id** | le nouveau titre, et **une seule** ligne | un `save` qui insère au lieu de remplacer |
| contrainte violée | `save`, puis `save` d'un objet **avec un autre id** et la même valeur unique | une `StorageException`, la cause `23505`, et **une seule** ligne | une `SQLException` qui s'échappe, une cause perdue |
