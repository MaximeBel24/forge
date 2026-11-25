# Cours, module 4, étape 1 : Flyway et la première entité JPA

> Versionner le schéma de la base avec Flyway, puis laisser Hibernate écrire le SQL à ta place : ce que sont JPA, Hibernate et Spring Data, comment transformer une classe en entité, et comment obtenir un repository sans écrire son implémentation.
> TP associé : [tp.md](tp.md) · Sommaire du module : [README.md](../README.md)

Les exemples portent sur la **bibliothèque**. Le code et les messages cités ont été exécutés avec Spring Boot 4.1.2, Hibernate et PostgreSQL 18.

## 1. Le problème que JPA résout

Relis ton `JdbcExerciseRepository` : le SQL y est écrit à la main, et `toExercise` recopie **chaque colonne dans chaque attribut**. Avec une table, c'est supportable. Avec trente, c'est des centaines de lignes qui répètent la même chose.

🍳 Ton code parle en **objets**, la base parle en **tables**. Jusqu'ici, tu faisais toi-même l'**interprète** entre les deux. Hibernate est un **interprète professionnel** : tu lui expliques une fois comment une classe correspond à une table, et il traduit tout seul, dans les deux sens.

⚙️ Cette traduction s'appelle le **mapping objet-relationnel** (*ORM*). Trois noms reviennent toujours, et ils ne désignent pas la même chose :

| Nom | Ce que c'est | Son rôle |
|---|---|---|
| **JPA** (*Jakarta Persistence*) | une **spécification** : des annotations et des interfaces (`@Entity`, `@Id`…) | le contrat |
| **Hibernate** | une **implémentation** de JPA | le moteur qui génère et exécute le SQL |
| **Spring Data JPA** | une couche **au-dessus** de JPA | écrit les repositories à ta place |

Tu connais ce principe depuis le début de la formation : **une API d'un côté, une implémentation de l'autre**.

| Où tu l'as vu | L'API | L'implémentation |
|---|---|---|
| Module 0 | `junit-jupiter-api` | `junit-jupiter-engine` |
| Module 1 | `ExerciseRepository` | `InMemoryExerciseRepository` |
| Module 2 | JDBC (`java.sql`) | le driver PostgreSQL |
| **Maintenant** | **JPA** (`jakarta.persistence`) | **Hibernate** |

Ton code n'importe que `jakarta.persistence.*`, jamais une classe d'Hibernate.

**Et le SQL, dans tout ça ?** Il ne disparaît pas : Hibernate en génère, et il faut savoir le lire (section 6). C'est pour ça que tu as appris le SQL et JDBC d'abord.

## 2. Flyway : versionner le schéma

### Le problème

Ton `db/schema.sql` commence par des `DROP TABLE` : le relancer **efface toutes les données**. Et comment ajouter une colonne sur ta base, celle de ton futur serveur AWS, et celle d'un collègue, sans en oublier une ?

### L'idée

🍳 Flyway, c'est le **carnet d'entretien d'une voiture**. Chaque intervention y est numérotée et datée. Le garagiste regarde la dernière ligne du carnet, et ne fait **que les interventions qui manquent**. On n'efface jamais une ligne : une erreur se corrige par une nouvelle intervention.

⚙️ Chaque changement de schéma devient une **migration** : un fichier SQL numéroté, versionné dans Git avec le code.

```
src/main/resources/db/migration/
├── V1__create_schema.sql
├── V2__refuse_blank_book_titles.sql
└── V3__add_book_isbn.sql
```

| Morceau du nom | Sens |
|---|---|
| `V` | une migration versionnée |
| `1` | le numéro de version, dans l'ordre d'exécution |
| `__` | **deux** tirets bas : le séparateur |
| `create_schema` | une description, reprise dans l'historique |

### Ce qui se passe au démarrage

1. Flyway lit la table **`flyway_schema_history`**, son carnet d'entretien (il la crée si elle n'existe pas),
2. il compare ce carnet aux fichiers de `db/migration`,
3. il exécute **uniquement les migrations manquantes**, dans l'ordre,
4. seulement ensuite, Hibernate démarre.

```
Migrating schema "public" to version "1 - create schema"
Migrating schema "public" to version "2 - refuse blank exercise names"
Successfully applied 2 migrations to schema "public", now at version v2
```

**La même application met donc à jour n'importe quelle base** : une base vide reçoit toutes les migrations, une base à jour n'en reçoit aucune.

### Une base qui existe déjà : le *baseline*

Tes bases `forge` et `forge_test` contiennent déjà des tables, sans carnet d'entretien. Flyway refuse d'y toucher :

```
Found non-empty schema(s) "public" but no schema history table.
Use baseline() or set baselineOnMigrate to true to initialize the schema history table.
```

```yaml
spring:
  flyway:
    baseline-on-migrate: true
```

Flyway note alors dans le carnet : « cette base est déjà au niveau de la **version 1** ». La V1 n'est pas exécutée, et seules les migrations suivantes le sont :

```
 installed_rank | version |         description         |   type
----------------+---------+-----------------------------+----------
              1 | 1       | << Flyway Baseline >>       | BASELINE
              2 | 2       | refuse blank exercise names | SQL
```

Sur une base **vide**, le réglage ne change rien : la V1 s'exécute normalement.

### La règle d'or : on ne modifie jamais une migration déjà appliquée

Flyway garde une **empreinte** (*checksum*) de chaque migration exécutée. Si le fichier change, l'application refuse de démarrer :

```
Migration checksum mismatch for migration version 2
-> Applied to database : 1874610122
-> Resolved locally    : -1660492958
Either revert the changes to the migration, or run repair to update the schema history.
```

**Pour corriger une erreur, on écrit une nouvelle migration** (`V3__…`). Une migration appliquée sur ta machine l'est peut-être aussi en production : la réécrire donnerait deux bases différentes pour un même numéro.

### Les dépendances

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-flyway</artifactId>
</dependency>
<dependency>
    <groupId>org.flywaydb</groupId>
    <artifactId>flyway-database-postgresql</artifactId>
</dependency>
```

Le second module contient le support de PostgreSQL. Sans lui : `Unsupported Database: PostgreSQL 18.6`.

### Qui gère le schéma : `ddl-auto`

Hibernate sait aussi créer les tables lui-même. **Avec Flyway, on le lui interdit** : il n'y a qu'un seul responsable du schéma.

| `spring.jpa.hibernate.ddl-auto` | Effet | Usage |
|---|---|---|
| `validate` ✅ | **vérifie** que les entités correspondent aux tables, sans rien modifier | avec Flyway |
| `none` | ne fait rien | possible, mais sans filet |
| `update` | modifie les tables automatiquement | ❌ à éviter : imprévisible, et sans historique |
| `create`, `create-drop` | **supprime** et recrée les tables | ❌ jamais sur des données réelles |

## 3. L'entité : une classe liée à une table

```java
@Entity                                    // cette classe correspond à une table
@Table(name = "books")                     // son nom, s'il diffère du nom de la classe
public class Book {

    @Id                                    // la clé primaire
    private UUID id;

    private String title;                  // la colonne « title »

    @Enumerated(EnumType.STRING)           // ranger le TEXTE de l'enum
    private Genre genre;

    private LocalDate publicationDate;     // la colonne « publication_date »

    protected Book() {                     // réservé à Hibernate
    }

    public Book(String title, Genre genre, LocalDate publicationDate) {
        this(UUID.randomUUID(), title, genre, publicationDate);
    }

    public Book(UUID id, String title, Genre genre, LocalDate publicationDate) {
        this.id = Objects.requireNonNull(id, "id est obligatoire");
        this.title = Objects.requireNonNull(title, "title est obligatoire");
        this.genre = Objects.requireNonNull(genre, "genre est obligatoire");
        this.publicationDate = Objects.requireNonNull(publicationDate, "publicationDate est obligatoire");
    }

    // les getters, mais toujours pas de setters
}
```

### Les règles d'une entité

| Règle | Pourquoi |
|---|---|
| **`@Entity`** sur la classe, **`@Id`** sur la clé primaire | c'est le minimum obligatoire |
| **Un constructeur sans paramètre**, `protected` | Hibernate crée d'abord un objet vide, puis remplit ses attributs |
| **Pas d'attribut `final`** | Hibernate doit pouvoir les remplir après la construction |
| **Une classe, pas un `record`** | un `record` n'a pas de constructeur vide, et ses attributs sont `final` |

Sans le constructeur vide, l'application démarre, puis la première lecture échoue :

```
org.hibernate.InstantiationException: No default constructor for entity 'com.maxime.forge.exercise.Exercise'
```

**`protected` plutôt que `public`** : Hibernate y accède quand même, mais ton code ne pourra pas créer un objet vide par erreur. Tes règles restent protégées : le seul moyen public de créer un livre passe toujours par les `requireNonNull`.

**Le compromis.** Perdre les `final` est le prix à payer pour JPA. L'encapsulation, elle, reste entière : les attributs sont `private`, sans setter.

### Les noms de colonnes

Spring Boot traduit automatiquement `camelCase` en `snake_case` : `publicationDate` correspond à la colonne `publication_date`. `@Column(name = "…")` ne sert que si les noms diffèrent vraiment.

### Les enums : toujours `EnumType.STRING`

**Sans `@Enumerated(EnumType.STRING)`, JPA range la position de la constante** (`ordinal()`, cf. module 2, étape 5). Avec `ddl-auto: validate`, ton erreur est détectée dès le démarrage :

```
Schema validation: wrong column type encountered in column [muscle_group] in table [exercises];
found [text (Types#VARCHAR)], but expecting [smallint (Types#TINYINT)]
```

## 4. Spring Data : le repository que tu n'écris pas

Au module 1, le cours annonçait : « tu écris le contrat, Spring fournit l'implémentation ». Nous y sommes.

```java
import org.springframework.data.repository.Repository;     // ⚠️ pas l'annotation @Repository

public interface BookRepository extends Repository<Book, UUID> {   // <l'entité, le type de son id>

    Book save(Book book);

    Optional<Book> findById(UUID id);

    Optional<Book> findByTitle(String title);

    List<Book> findAllByOrderByTitleAsc();
}
```

**Aucune classe à écrire.** Au démarrage, Spring Data crée un bean qui implémente cette interface. Tu l'injectes comme n'importe quel bean.

### Les requêtes dérivées du nom de la méthode

Spring Data **lit le nom de la méthode** et en déduit la requête :

| Méthode | Requête générée |
|---|---|
| `findByTitle(String title)` | `WHERE title = ?` |
| `findByGenre(Genre genre)` | `WHERE genre = ?` |
| `findByGenreAndPublicationDateAfter(Genre g, LocalDate d)` | `WHERE genre = ? AND publication_date > ?` |
| `findByTitleContainingIgnoreCase(String part)` | une recherche sans tenir compte de la casse |
| `findByGenreOrderByTitleAsc(Genre genre)` | `WHERE genre = ? ORDER BY title ASC` |
| `findAllByOrderByTitleAsc()` | `ORDER BY title ASC` |
| `existsByTitle(String title)` | renvoie un `boolean` |
| `countByGenre(Genre genre)` | renvoie un `long` |

**Le nom est vérifié au démarrage.** `findByNom`, sur une entité sans attribut `nom`, empêche l'application de démarrer : l'erreur ne peut pas attendre la production.

### `Repository` ou `JpaRepository` ?

| | `extends Repository<…>` ✅ | `extends JpaRepository<…>` |
|---|---|---|
| Méthodes disponibles | **seulement celles que tu déclares** | une vingtaine, dont `deleteAll()` |
| Écrire un fake pour les tests | quelques méthodes | il faudrait toutes les implémenter |
| Ce qu'on voit dans le code | le contrat réel de l'application | tout ce que Spring Data sait faire |

Tu verras `JpaRepository` dans la plupart des projets : c'est plus rapide à écrire. Dans Forge, `Repository` garde ton interface petite, et **ton `InMemoryExerciseRepository` continue de servir aux tests unitaires**. C'est le bénéfice direct du module 1.

## 5. Ce que fait `save`

`save` **enregistre ou remplace**, comme ton *upsert* :

- ton identifiant est **déjà rempli** à la création de l'objet, donc Spring Data ne peut pas savoir si la ligne existe,
- il appelle `merge` : un **`SELECT`** pour vérifier, puis un **`INSERT`** ou un **`UPDATE`**.

⚠️ **Utilise ce que renvoie `save`.** `merge` renvoie un objet **géré par Hibernate**, qui peut être différent de celui que tu as passé :

```java
public Book addBook(String title, Genre genre, LocalDate date) {
    return bookRepository.save(new Book(title, genre, date));   // ✅ l'objet renvoyé par save
}
```

## 6. Voir le SQL généré

Ne laisse jamais Hibernate travailler sans savoir ce qu'il envoie à la base :

```yaml
logging:
  level:
    org.hibernate.SQL: debug
```

```
select e1_0.id,e1_0.muscle_group,e1_0.name from exercises e1_0 order by e1_0.name
select e1_0.id,e1_0.muscle_group,e1_0.name from exercises e1_0 where e1_0.name=?
```

Ce sont tes requêtes de l'étape 3 du module 2, écrites par Hibernate. `e1_0` est un alias qu'il génère, et `?` un paramètre : **l'injection SQL reste impossible**.

Tu verras aussi `spring.jpa.show-sql: true` dans les tutos. Préfère le niveau de log : il passe par le système de logs, et se règle par profil.

## 7. Les erreurs de la base

Comme avec `JdbcClient`, les erreurs sont traduites en exceptions Spring. Une contrainte violée donne une **`DataIntegrityViolationException`**. Mais il y a maintenant **une couche de plus** entre toi et PostgreSQL :

```
DataIntegrityViolationException             ← Spring
└── ConstraintViolationException            ← Hibernate
    └── PSQLException (SQLState 23505)      ← le driver PostgreSQL
```

`getCause()` ne renvoie donc plus l'erreur de PostgreSQL, mais celle d'Hibernate. **`getMostSpecificCause()`** descend jusqu'au bout de la chaîne :

```java
DataIntegrityViolationException e = assertThrows(DataIntegrityViolationException.class,
        () -> repository.save(new Book("Dune", Genre.NOVEL, date)));

SQLException cause = assertInstanceOf(SQLException.class, e.getMostSpecificCause());
assertEquals("23505", cause.getSQLState());
```

## 8. Tester un repository Spring Data

Les tests d'intégration suivent le schéma de l'étape 5 du module 2 : **préparer**, **agir**, **vérifier**. Voici trois tests de la bibliothèque, à transposer.

### Une requête dérivée : `findByTitle`

**Ce qu'on prouve** : la requête trouve ce qui existe, **et** ne trouve pas ce qui n'existe pas.

```java
@Test
void findsByTitle() {
    repository.save(new Book("Dune", Genre.NOVEL, LocalDate.of(1965, 8, 1)));   // préparer : un seul livre

    Book found = repository.findByTitle("Dune").orElseThrow();                   // agir : le chercher

    assertEquals(Genre.NOVEL, found.getGenre());                                 // vérifier : c'est le bon
    assertTrue(repository.findByTitle("Inconnu").isEmpty());                     // et un titre absent → boîte vide
}
```

- **`orElseThrow()`** ouvre la boîte : si elle est vide, le test échoue tout de suite, avec `NoSuchElementException: No value present`.
- **La seconde vérification** attrape une requête qui renverrait n'importe quel livre, au lieu de celui demandé.

### Une contrainte ajoutée par une migration : `refusesBlankTitle`

**Ce qu'on prouve** : la règle ajoutée par la V2 est bien active dans la base.

```java
@Test
void refusesBlankTitle() {
    DataIntegrityViolationException e = assertThrows(DataIntegrityViolationException.class,
            () -> repository.save(new Book("   ", Genre.NOVEL, LocalDate.of(1965, 8, 1))));   // un titre fait d'espaces

    SQLException cause = assertInstanceOf(SQLException.class, e.getMostSpecificCause());
    assertEquals("23514", cause.getSQLState());                  // 23514 : une contrainte CHECK refusée
}
```

Il n'y a **rien à préparer** : la base est vide, et un seul enregistrement suffit à déclencher le refus. C'est la seule différence avec le test du doublon, qui doit d'abord ranger un premier livre, et qui attend `23505` (une contrainte `UNIQUE`).

### Les migrations appliquées : `appliesAllMigrations`

**Ce qu'on prouve** : Flyway a bien appliqué la dernière migration sur la base de test.

Flyway note chaque migration dans la table `flyway_schema_history`. Deux colonnes nous intéressent :

| Colonne | Type | Contenu |
|---|---|---|
| `version` | **texte** | `'1'`, `'2'`… : d'où les guillemets simples dans la requête |
| `success` | booléen | `true` si la migration s'est bien passée |

```java
@Test
void appliesAllMigrations() {
    Integer applied = jdbcClient.sql("SELECT count(*) FROM flyway_schema_history WHERE version = '3' AND success")
            .query(Integer.class)                // une seule colonne : un nombre
            .single();                           // une seule ligne

    assertEquals(1, applied);
}
```

- **`WHERE … AND success`** : en SQL, une colonne booléenne peut s'écrire seule dans une condition. C'est l'équivalent de `success = true`.
- **On utilise `JdbcClient`, pas le repository** : `flyway_schema_history` n'est pas une entité, et n'a pas à en devenir une. `JdbcClient` reste disponible avec Spring Data JPA.
- **Sur une base qui existait avant Flyway**, la ligne de la version 1 est de type `BASELINE` : la V1 n'a pas été exécutée. C'est pour ça qu'on vérifie la **dernière** migration, pas la première.
