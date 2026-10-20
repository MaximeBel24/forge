# Cours, module 2, étape 4 : JDBC, se connecter et lire

> Faire parler ton code Java à PostgreSQL : ouvrir une connexion, envoyer une requête avec des paramètres, et lire les lignes du résultat. C'est le moment où ton code et ta base se rejoignent.
> TP associé : [tp.md](tp.md) · Sommaire du module : [README.md](../README.md)

## 1. JDBC : une prise standard, et un adaptateur par base

🍳 Java et PostgreSQL ne parlent pas la même langue. Java a donc défini une **prise standard**, la même pour toutes les bases de données : c'est **JDBC**. Chaque éditeur de base fournit l'**adaptateur** qui se branche sur cette prise : c'est le **driver**. Ton code ne parle qu'à la prise. Pour changer de base, on change d'adaptateur, pas de code.

⚙️ Tu connais déjà ce principe : **une API d'un côté, une implémentation de l'autre**.

| Où tu l'as vu | L'API (ce que ton code utilise) | L'implémentation (ce qui fait le travail) |
|---|---|---|
| Module 0 | `junit-jupiter-api` | `junit-jupiter-engine` |
| Module 1 | l'interface `ExerciseRepository` | `InMemoryExerciseRepository` |
| **Maintenant** | **JDBC** : `java.sql.Connection`, `PreparedStatement`, `ResultSet`… | **le driver PostgreSQL** : `org.postgresql:postgresql` |
| Module 5 | JPA | Hibernate |

Les classes de JDBC sont dans le package **`java.sql`**, fourni avec le JDK : rien à installer. Le driver, lui, est une dépendance Maven.

**Comment Java trouve-t-il le driver ?** Au moment de la connexion, `DriverManager` passe en revue les drivers présents sur le classpath, et choisit celui qui reconnaît l'adresse de la base. Dans les vieux tutos, tu verras une ligne `Class.forName("org.postgresql.Driver")` : elle est inutile depuis longtemps.

## 2. Ajouter le driver : le scope `runtime`

Exemple sur une autre base, MySQL :

```xml
<dependency>
    <groupId>com.mysql</groupId>
    <artifactId>mysql-connector-j</artifactId>
    <version>9.1.0</version>
    <scope>runtime</scope>
</dependency>
```

**Pourquoi `runtime` ?** Ton code n'importe **que** des classes de `java.sql`, jamais une classe du driver. Il n'a donc **pas besoin du driver pour compiler**, seulement **pour s'exécuter**. C'est exactement l'exemple donné dans le tableau des scopes du module 0 : « `runtime` : un driver JDBC ».

C'est aussi une protection : avec ce scope, le compilateur t'empêche d'utiliser par erreur une classe propre à PostgreSQL. Ton code reste branché sur la prise standard.

## 3. L'adresse de la base : l'URL JDBC

```
jdbc:postgresql://localhost:5432/forge
```

| Morceau | Sens |
|---|---|
| `jdbc:` | « une adresse de base de données, pour Java » |
| `postgresql:` | le type de base : c'est ce qui permet à `DriverManager` de choisir le driver |
| `localhost:5432` | la machine et le port. C'est le **port publié** par ton `compose.yaml` |
| `/forge` | le nom de la base |

Le nom d'utilisateur et le mot de passe ne font **pas** partie de l'URL : on les donne à part.

## 4. Les secrets dans le code : les variables d'environnement

🍳 Le mot de passe n'est pas écrit sur la fiche de mise en place (le module 2, étape 2). Il n'est pas écrit non plus dans les recettes (le code Java).

⚙️ Un programme lit une **variable d'environnement** avec `System.getenv("NOM")`. Si elle n'existe pas, la méthode renvoie `null`. Applique le *fail fast* du module 1 : refuse tout de suite, avec un message clair, plutôt que de laisser un `null` faire planter le programme plus loin.

```java
private static String requiredEnv(String name) {
    String value = System.getenv(name);
    if (value == null || value.isBlank()) {
        throw new IllegalStateException("Variable d'environnement manquante : " + name);
    }
    return value;
}
```

⚠️ **Le fichier `.env` est lu par Docker Compose, pas par Java.** Il faut donc fournir ces variables à ton programme :
- **depuis IntelliJ** : dans la configuration de lancement (**Run → Edit Configurations…**), le champ **Environment variables**. Ce réglage est rangé dans `.idea/`, ignoré par Git : le mot de passe ne part pas sur GitHub.
- **depuis Git Bash** : `set -a; source .env; set +a` charge toutes les variables du `.env` dans le terminal. Les commandes lancées ensuite (`mvn`, `java`…) en héritent.

**Pourquoi psql ne t'a jamais demandé de mot de passe ?** Parce que tu le lançais **à l'intérieur** du conteneur, où l'image fait confiance aux connexions locales. Depuis ton PC, à travers le port publié, le mot de passe est obligatoire.

## 5. Les trois objets de JDBC

🍳 Interroger la base, c'est **téléphoner à l'archiviste** :

| 🍳 Au téléphone | ⚙️ JDBC | Comment on l'obtient |
|---|---|---|
| Composer le numéro : la **ligne ouverte** | `Connection` | `DriverManager.getConnection(url, user, password)` |
| Le **formulaire de demande**, avec des cases à remplir | `PreparedStatement` | `connection.prepareStatement("SELECT … WHERE id = ?")` |
| La **pile de fiches** qu'il te renvoie, à lire une par une | `ResultSet` | `statement.executeQuery()` |

Pour un `INSERT`, un `UPDATE` ou un `DELETE`, on appelle `executeUpdate()` à la place : il renvoie le **nombre de lignes** touchées. On l'utilisera à l'étape 5.

## 6. Raccrocher : le `try-with-resources`

🍳 Une ligne ouverte, ça se raccroche. Sinon, l'archiviste reste au téléphone pour rien, et il a un nombre de lignes limité.

⚙️ Chaque `Connection` occupe un processus sur le serveur PostgreSQL, qui en accepte 100 par défaut. Chaque `ResultSet` garde un curseur ouvert. Il faut donc **tout fermer**, **même si une exception survient**.

Le **`try-with-resources`** s'en charge : tout objet déclaré entre les parenthèses du `try` est **fermé automatiquement** à la sortie du bloc, dans l'ordre inverse de son ouverture, qu'il y ait eu une exception ou non.

```java
try (Connection connection = DriverManager.getConnection(url, user, password);
     PreparedStatement statement = connection.prepareStatement(sql)) {
    // … utiliser connection et statement
}   // ← ici : statement est fermé, puis connection, quoi qu'il arrive
```

Ça fonctionne avec tout objet qui implémente l'interface `AutoCloseable`, comme les trois objets de JDBC.

## 7. Les paramètres `?` : ne jamais coller une valeur dans le texte SQL

Dans une requête, une valeur qui change (l'identifiant d'une séance, un prix minimum…) s'écrit **`?`**. On la fournit ensuite, **par sa position** :

```java
PreparedStatement statement = connection.prepareStatement(
        "SELECT title FROM books WHERE genre = ? AND price <= ?");
statement.setString(1, "NOVEL");                          // 1er ? (on compte à partir de 1)
statement.setBigDecimal(2, new BigDecimal("10.00"));      // 2e ?
```

| Pour une valeur de type | Méthode |
|---|---|
| `String` | `setString(position, valeur)` |
| `int` | `setInt(position, valeur)` |
| `BigDecimal` | `setBigDecimal(position, valeur)` |
| `UUID`, `LocalDate` | `setObject(position, valeur)` |

⚠️ **La règle absolue : ne jamais construire une requête en collant des valeurs dans le texte**, comme `"… WHERE id = '" + id + "'"`. Avec `?`, le driver envoie la requête et les valeurs **séparément** : une valeur ne peut jamais changer le **sens** de la requête. Coller des valeurs, c'est la porte ouverte à l'**injection SQL**, que tu provoqueras toi-même à l'étape 7.

## 8. Lire un `ResultSet`

🍳 La pile de fiches se lit avec un **doigt posé sur la fiche courante**, le **curseur**. Au départ, il est **avant** la première fiche. `next()` l'avance d'une fiche, et renvoie `false` quand il n'y en a plus.

```java
while (rows.next()) {                                     // tant qu'il reste une ligne
    UUID id = rows.getObject("id", UUID.class);
    String title = rows.getString("title");
}
```

On lit chaque colonne **par son nom**, avec la méthode qui correspond à son type :

| Type SQL | Lecture en Java |
|---|---|
| `uuid` | `rows.getObject("id", UUID.class)` |
| `text` | `rows.getString("name")` |
| `integer` | `rows.getInt("reps")` |
| `numeric` | `rows.getBigDecimal("price")` : un décimal **exact**, comme en base |
| `date` | `rows.getObject("session_date", LocalDate.class)` |

Pour une requête qui renvoie **au plus une ligne**, on remplace le `while` par un `if (rows.next())`. C'est là qu'un `Optional` prend tout son sens : une ligne trouvée, ou une boîte vide.

⚠️ Lire une colonne **avant** le premier `next()` est une erreur : le curseur n'est encore sur aucune ligne.

## 9. `SQLException` : une exception vérifiée

Presque toutes les méthodes de JDBC peuvent lever une **`SQLException`** : base injoignable, requête invalide, contrainte violée… C'est une exception **vérifiée** (module 1, étape 4) : il faut l'attraper ou la déclarer.

- **Dans un `main` de démonstration**, on peut simplement la déclarer : `public static void main(String[] args) throws SQLException`.
- **Dans un repository** (étape 5), on ne le pourra pas, puisque l'interface ne la déclare pas. On l'emballera, comme l'`IOException` de ton `FileRecordNotifier`.

## 10. L'exemple complet, sur la bibliothèque

```java
public class LibraryDemo {

    public static void main(String[] args) throws SQLException {
        String url = "jdbc:postgresql://localhost:5432/" + requiredEnv("LIBRARY_DB_NAME");
        String user = requiredEnv("LIBRARY_DB_USER");
        String password = requiredEnv("LIBRARY_DB_PASSWORD");

        try (Connection connection = DriverManager.getConnection(url, user, password)) {
            System.out.println("Connecté à PostgreSQL " + connection.getMetaData().getDatabaseProductVersion());

            String sql = """
                    SELECT id, title, price
                    FROM books
                    WHERE price >= ?
                    ORDER BY title
                    """;

            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setBigDecimal(1, new BigDecimal("5.00"));

                try (ResultSet rows = statement.executeQuery()) {
                    while (rows.next()) {
                        UUID id = rows.getObject("id", UUID.class);
                        String title = rows.getString("title");
                        BigDecimal price = rows.getBigDecimal("price");
                        System.out.println(title + " : " + price + " € (" + id + ")");
                    }
                }
            }
        }
    }

    private static String requiredEnv(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Variable d'environnement manquante : " + name);
        }
        return value;
    }
}
```

**`"""` : un bloc de texte** (Java 15 et plus). Il permet d'écrire une chaîne sur plusieurs lignes, sans `+` ni `\n`. C'est idéal pour du SQL, qui reste lisible exactement comme dans psql. L'indentation commune à toutes les lignes est retirée automatiquement.

## 11. Ce que ça annonce : JPA

Compte les lignes : pour lire **trois colonnes**, il faut ouvrir une connexion, préparer une requête, fournir le paramètre, avancer le curseur, et recopier **chaque colonne une par une** dans une variable. Et tout ça pour une seule requête.

Imagine maintenant une application avec cinquante tables. C'est exactement ce travail répétitif qu'**Hibernate** fera à ta place au module 5 : transformer les lignes en objets, et les objets en lignes. Le jour où tu l'utiliseras, tu sauras ce qu'il fait en coulisses, puisque tu l'auras fait toi-même.
