# Cours, module 3, étape 3 : la configuration et la base

> Laisser Spring Boot gérer la connexion à PostgreSQL : l'autoconfiguration, `application.yml`, les profils, le pool de
> connexions, `JdbcClient` à la place du JDBC brut, et une configuration typée pour choisir un comportement sans toucher
> au code.
> TP associé : [tp.md](tp.md) · Sommaire du module : [README.md](../README.md)

Les exemples portent sur la **bibliothèque**. Tout le code et tous les messages cités ont été exécutés avec Spring Boot
4.1.2 et PostgreSQL 18.

## 1. L'autoconfiguration : ce que Spring Boot fait tout seul

🍳 Tu branches un four dans une cuisine clé en main : l'installation **détecte l'appareil**, le raccorde et le règle. Tu
n'indiques que ce qui t'est propre, comme la température.

⚙️ Au démarrage, Spring Boot regarde **ce qui se trouve dans tes dépendances** et **ce que dit ta configuration**, puis
il crée les beans correspondants. Il suffit d'ajouter un starter :

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-jdbc</artifactId>
</dependency>
```

| Ce que tu avais écrit à la main                               | Ce que Spring Boot crée à ta place                        |
|---------------------------------------------------------------|-----------------------------------------------------------|
| `ConnectionFactory` : une nouvelle connexion à chaque requête | une **`DataSource`** : un pool de connexions HikariCP     |
| `JdbcConfig` et ses trois `@Value`                            | la lecture de `spring.datasource.*`                       |
| `try-with-resources`, `PreparedStatement`, `ResultSet`        | un bean **`JdbcClient`**                                  |
| `DataAccessException`, et la traduction des `SQLException`    | la hiérarchie `DataAccessException` de Spring (section 6) |

### Voir ce qui a été configuré, et pourquoi

Ce mécanisme repose sur des **conditions**. Pour les lire, lance l'application avec `--debug` :

```bash
./mvnw spring-boot:run -Dspring-boot.run.arguments=--debug
```

Le rapport `CONDITIONS EVALUATION REPORT` liste ce qui a été activé (*Positive matches*), ce qui ne l'a pas été
(*Negative matches*), et la raison :

```
DataSourceAutoConfiguration matched:
   - @ConditionalOnClass found required classes 'javax.sql.DataSource', …

DataSourceConfiguration.Hikari matched:
   - @ConditionalOnClass found required class 'com.zaxxer.hikari.HikariDataSource'
```

**Spring Boot s'efface devant toi.** La plupart de ces beans portent la condition `@ConditionalOnMissingBean` : si tu
déclares ta propre `DataSource`, il n'en crée pas.

## 2. `application.yml`

### Le format

YAML dit la même chose que le format `.properties`, sans répéter les préfixes :

```properties
# application.properties
spring.datasource.url=jdbc:postgresql://localhost:5432/library
spring.datasource.username=library
```

```yaml
# application.yml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/library
    username: library
```

Les règles sont celles du `compose.yaml` : **l'indentation marque l'imbrication**, avec des **espaces**, jamais de
tabulations. Une valeur qui contient des caractères spéciaux se met entre guillemets.

⚠️ **Garde un seul format.** Si `application.properties` et `application.yml` existent ensemble, Spring Boot lit les
deux, et le `.properties` l'emporte.

### Les références et les valeurs par défaut

```yaml
spring:
  datasource:
    url: jdbc:postgresql://${DB_HOST:localhost}:${DB_PORT:5432}/${DB_NAME}
    username: ${DB_USER}
    password: ${DB_PASSWORD}
```

| Écriture               | Sens                                                                         |
|------------------------|------------------------------------------------------------------------------|
| `${DB_NAME}`           | la valeur de `DB_NAME`. **Si elle n'existe nulle part, le démarrage échoue** |
| `${DB_HOST:localhost}` | la valeur de `DB_HOST`, ou `localhost` si elle n'existe pas                  |

C'est ce qui prépare la production : en local, la machine vaut `localhost` par défaut. Sur AWS (module 7), il suffira de
définir la variable `DB_HOST`.

### Les noms souples (*relaxed binding*)

Spring Boot reconnaît la même propriété sous plusieurs formes :

| Où                               | Écriture                   |
|----------------------------------|----------------------------|
| Fichier YAML (forme recommandée) | `library.mail.sender-name` |
| Attribut Java                    | `senderName`               |
| Variable d'environnement         | `LIBRARY_MAIL_SENDER_NAME` |

## 3. Les profils dans la configuration

À l'étape 2, un profil activait **un bean**. Il peut aussi activer **un fichier de configuration** :
`application-<profil>.yml`.

```
src/main/resources/
├── application.yml            ← toujours lu : les valeurs communes
└── application-demo.yml       ← lu EN PLUS, si le profil « demo » est actif
src/test/resources/
└── application-test.yml       ← lu en plus, si le profil « test » est actif
```

**Les fichiers se complètent.** Le fichier du profil ne remplace pas `application.yml` : seules les clés qu'il contient
prennent le dessus.

```yaml
# application.yml
library:
  mail:
    sender: console
    sender-name: Bibliothèque
```

```yaml
# application-test.yml
library:
  mail:
    sender: file        # remplace « console » ; sender-name reste « Bibliothèque »
```

⚠️ **Ne crée pas de `src/test/resources/application.yml`.** Il porte le même nom que celui de `src/main`, et il le
**masquerait entièrement** pendant les tests. Un fichier `application-test.yml`, lui, s'ajoute sans rien masquer.

### Qui l'emporte ? L'ordre complet

| Priorité | Source                                                               |
|----------|----------------------------------------------------------------------|
| 1        | les arguments de la ligne de commande : `--library.mail.sender=file` |
| 2        | les variables d'environnement : `LIBRARY_MAIL_SENDER=file`           |
| 3        | le fichier du profil actif : `application-demo.yml`                  |
| 4        | le fichier importé : `.env`                                          |
| 5        | `application.yml`                                                    |

Pour un essai ponctuel avec Maven :

```bash
./mvnw spring-boot:run -Dspring-boot.run.arguments=--library.mail.sender=file
```

## 4. La `DataSource` et le pool de connexions

### Le problème de `ConnectionFactory`

Ouvrir une connexion à PostgreSQL coûte cher : réseau, authentification, création d'un processus sur le serveur. Ta
`ConnectionFactory` en ouvrait **une par requête**, puis la refermait.

### L'idée

🍳 Plutôt que d'embaucher un serveur pour chaque client, puis de le licencier à la fin du repas, le restaurant garde
**une équipe permanente**. Un client arrive : un serveur libre s'en occupe. Il repart : le serveur redevient disponible.

⚙️ Un **pool de connexions** garde quelques connexions ouvertes, et les **prête** à la demande. **HikariCP** est le pool
utilisé par défaut, et **`DataSource`** est l'interface standard de Java pour obtenir une connexion.

|                       | `ConnectionFactory`   | `DataSource` HikariCP         |
|-----------------------|-----------------------|-------------------------------|
| Obtenir une connexion | en ouvre une nouvelle | en emprunte une, déjà ouverte |
| `connection.close()`  | ferme la connexion    | **la rend au pool**           |
| Nombre de connexions  | sans limite           | 10 au maximum, par défaut     |

Le pool démarre à la **première utilisation**, et le journal l'indique :

```
HikariPool-1 - Starting...
HikariPool-1 - Added connection org.postgresql.jdbc.PgConnection@7a7cc52c
HikariPool-1 - Start completed.
```

La taille se règle dans la configuration, si un jour c'est nécessaire :

```yaml
spring:
  datasource:
    hikari:
      maximum-pool-size: 5
```

## 5. `JdbcClient` : le même SQL, sans la plomberie

`JdbcClient` garde ce qui compte, **ta requête SQL**, et prend en charge tout le reste : emprunter une connexion,
préparer la requête, remplir les paramètres, lire les lignes, tout refermer, et traduire les erreurs.

### Avant et après

```java
// Avant : JDBC brut
public Optional<Book> findById(UUID id) {
    String sql = "SELECT id, title, genre FROM books WHERE id = ?";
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
```

```java
// Après : JdbcClient
public Optional<Book> findById(UUID id) {
    return jdbcClient.sql("SELECT id, title, genre FROM books WHERE id = :id")
            .param("id", id)
            .query(this::toBook)
            .optional();
}
```

### Le repository complet

```java
@Repository
public class JdbcBookRepository implements BookRepository {

    private final JdbcClient jdbcClient;

    public JdbcBookRepository(JdbcClient jdbcClient) {           // le bean créé par Spring Boot
        this.jdbcClient = Objects.requireNonNull(jdbcClient, "jdbcClient est obligatoire");
    }

    @Override
    public void save(Book book) {
        Objects.requireNonNull(book, "book est obligatoire");
        jdbcClient.sql("""
                        INSERT INTO books (id, title, genre)
                        VALUES (:id, :title, :genre)
                        ON CONFLICT (id) DO UPDATE
                        SET title = EXCLUDED.title,
                            genre = EXCLUDED.genre
                        """)
                .param("id", book.getId())
                .param("title", book.getTitle())
                .param("genre", book.getGenre().name())
                .update();                                       // écrire
    }

    @Override
    public Optional<Book> findById(UUID id) {
        return jdbcClient.sql("""
                        SELECT id, title, genre
                        FROM books
                        WHERE id = :id
                        """)
                .param("id", id)
                .query(this::toBook)                             // une ligne → un objet
                .optional();                                     // 0 ou 1 résultat
    }

    @Override
    public List<Book> findAll() {
        return jdbcClient.sql("""
                        SELECT id, title, genre
                        FROM books
                        ORDER BY title
                        """)
                .query(this::toBook)
                .list();                                         // tous les résultats
    }

    private Book toBook(ResultSet rows, int rowNumber) throws SQLException {
        UUID id = rows.getObject("id", UUID.class);
        String title = rows.getString("title");
        Genre genre = Genre.valueOf(rows.getString("genre"));
        return new Book(id, title, genre);
    }
}
```

### Les pièces, une par une

| Élément                | Rôle                                                                                                        |
|------------------------|-------------------------------------------------------------------------------------------------------------|
| `.sql("…")`            | la requête                                                                                                  |
| `:id`                  | un **paramètre nommé**. Plus lisible qu'un `?` numéroté, et protégé de la même façon contre l'injection SQL |
| `.param("id", valeur)` | la valeur de ce paramètre. Un `UUID` ou un `LocalDate` passent directement                                  |
| `.update()`            | exécute un `INSERT`, un `UPDATE` ou un `DELETE`, et renvoie le nombre de lignes touchées                    |
| `.query(this::toBook)` | indique comment transformer **chaque ligne** en objet                                                       |
| `.query(String.class)` | pour une requête qui renvoie **une seule colonne** : un texte, un nombre…                                   |

**`toBook` a gagné un paramètre**, `int rowNumber`, le numéro de la ligne. C'est la forme imposée par l'interface
`RowMapper` de Spring, même si on ne s'en sert pas. Et `this::toBook` est une **référence de méthode** : `JdbcClient`
appelle `toBook` pour chaque ligne. **C'est lui qui fait le `rows.next()`**.

### Comment récupérer le résultat

| Méthode       | Résultat      | Si aucune ligne | Si plusieurs lignes |
|---------------|---------------|-----------------|---------------------|
| `.list()`     | une `List`    | une liste vide  | toutes les lignes   |
| `.optional()` | un `Optional` | une boîte vide  | ❌ exception        |
| `.single()`   | l'objet       | ❌ exception    | ❌ exception        |

## 6. Les exceptions de Spring

**Plus aucun `try / catch` dans le repository.** `JdbcClient` traduit chaque `SQLException` en une exception de la
famille **`DataAccessException`** de Spring. C'est exactement ce que faisait ta propre exception, avec une hiérarchie
précise et indépendante de la base :

| Exception                            | Quand                                                            | Code PostgreSQL           |
|--------------------------------------|------------------------------------------------------------------|---------------------------|
| `DuplicateKeyException`              | une contrainte `UNIQUE` ou une clé primaire violée               | `23505`                   |
| `DataIntegrityViolationException`    | une autre contrainte violée : clé étrangère, `CHECK`, `NOT NULL` | `23503`, `23514`, `23502` |
| `EmptyResultDataAccessException`     | `.single()` sans résultat                                        |                           |
| `BadSqlGrammarException`             | une requête invalide                                             | `42601`, `42P01`…         |
| `DataAccessResourceFailureException` | la base est injoignable                                          |                           |

Elles sont **non vérifiées**, et **gardent leur cause** : `e.getCause()` renvoie toujours la `SQLException` d'origine,
avec son `getSQLState()`. Au module 5, une `DuplicateKeyException` deviendra une réponse HTTP « 409 Conflict ».

## 7. Une configuration typée : `@ConfigurationProperties`

`@Value` lit **une** valeur. Dès qu'un sujet a plusieurs réglages, on les regroupe dans un **record** :

```yaml
library:
  mail:
    sender: console
    archive-file: emails.log
```

```java
@ConfigurationProperties("library.mail")
public record MailProperties(Path archiveFile) {
}
```

Spring remplit le record à partir des clés qui commencent par `library.mail`. `archive-file` devient `archiveFile`, et
le texte est converti en `Path`. Pour l'activer, on le déclare sur une classe de configuration :

```java
@Configuration
@EnableConfigurationProperties(MailProperties.class)
public class MailConfig { … }
```

Le record devient alors un **bean**, injectable comme n'importe quel autre.

|              | `@Value("${…}")`                     | `@ConfigurationProperties`   |
|--------------|--------------------------------------|------------------------------|
| Pour         | une valeur isolée                    | un groupe de réglages        |
| Type         | converti, mais dispersé dans le code | un record, à un seul endroit |
| Noms souples | partiels                             | complets                     |

## 8. Choisir un bean par la configuration : `@ConditionalOnProperty`

Un bean peut n'exister **que si une propriété a une certaine valeur**. C'est la même mécanique que l'autoconfiguration
de Spring Boot :

```java
@Configuration
@EnableConfigurationProperties(MailProperties.class)
public class MailConfig {

    @Bean
    @ConditionalOnProperty(name = "library.mail.sender", havingValue = "console", matchIfMissing = true)
    public ConsoleEmailSender consoleEmailSender() {
        return new ConsoleEmailSender();
    }

    @Bean
    @ConditionalOnProperty(name = "library.mail.sender", havingValue = "file")
    public FileEmailSender fileEmailSender(MailProperties properties) {
        return new FileEmailSender(properties.archiveFile());
    }
}
```

- **`havingValue`** : la valeur attendue.
- **`matchIfMissing = true`** : le bean est aussi créé si la propriété n'est pas définie. C'est le choix par défaut.

Comme **un seul** bean existe à la fois, il n'y a plus d'ambiguïté : `@Primary` devient inutile. Tu changes
d'implémentation **sans recompiler**, par un fichier, une variable d'environnement ou un argument.

| Besoin                                          | Outil                    |
|-------------------------------------------------|--------------------------|
| Un choix par défaut, fixé dans le code          | `@Primary`               |
| Un consommateur veut une implémentation précise | `@Qualifier`             |
| Un bean qui n'existe que dans un environnement  | `@Profile`               |
| Le choix dépend d'une valeur de configuration   | `@ConditionalOnProperty` |

## 9. Tester avec un profil

```java
@SpringBootTest
@ActiveProfiles("test")                  // active application-test.yml
class JdbcBookRepositoryTest {

    @Autowired
    private JdbcClient jdbcClient;

    @Autowired
    private BookRepository repository;   // le vrai bean, assemblé par Spring

    @BeforeEach
    void cleanDatabase() {
        String database = jdbcClient.sql("SELECT current_database()").query(String.class).single();
        assertEquals("library_test", database);          // le garde-fou

        jdbcClient.sql("TRUNCATE loans, books, members").update();
    }
}
```

**Le garde-fou est indispensable.** Le `TRUNCATE` vide des tables. Si le profil `test` était oublié, le test viserait
**la base de développement**. La vérification s'exécute **avant** : si la base n'est pas la bonne, le test échoue, et
rien n'est effacé :

```
org.opentest4j.AssertionFailedError: expected: <library_test> but was: <library>
```

**Remplacer une valeur pour un seul test :**

```java
@SpringBootTest(properties = "library.mail.sender=file")
@ActiveProfiles("test")
class MailSelectionTests { … }
```

**Le cache des contextes.** Démarrer le conteneur prend du temps : Spring **réutilise** le même contexte entre les
classes de test qui ont la même configuration. Une classe avec des `properties` différentes en démarre un nouveau. Garde
donc ces variantes pour les cas qui le justifient.
