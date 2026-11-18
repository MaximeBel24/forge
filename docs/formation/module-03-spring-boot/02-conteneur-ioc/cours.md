# Cours, module 3, étape 2 : le conteneur IoC

> Confier tes classes à Spring : le conteneur les crée, les assemble et les partage, exactement comme ton `Main` du module 1, mais automatiquement. Comment déclarer un bean, comment Spring l'injecte, ce qui se passe quand il n'en trouve aucun ou en trouve plusieurs, et comment exécuter du code au démarrage.
> TP associé : [tp.md](tp.md) · Sommaire du module : [README.md](../README.md)

Les exemples portent sur la **bibliothèque** : un `LoanService` qui utilise un `BookRepository` et un `EmailSender`. Tous les messages d'erreur cités ont été obtenus avec Spring Boot 4.1.2.

## 1. Du point d'assemblage au conteneur

🍳 Au module 1, ton `Main` était le **gérant** de la cuisine : chaque matin, il achetait **un** frigo, **un** haut-parleur, puis les confiait aux cuisiniers. Le conteneur Spring, c'est **un gérant automatique** : tu lui remets la liste de ton personnel et de ton matériel, et il installe tout lui-même, dans le bon ordre.

⚙️ Ce que faisait ton `Main`, ce que fait le conteneur :

| Ton `Main` (module 1) | Le conteneur Spring |
|---|---|
| `new InMemoryBookRepository()` | il crée l'objet, parce que la classe porte une annotation (`@Repository`) |
| `new LoanService(bookRepository, emailSender)` | il lit le **constructeur**, et lui passe les objets qu'il demande |
| **une seule** instance de chaque repository, partagée | **une seule** instance de chaque bean, partagée par défaut |
| l'ordre des `new`, écrit à la main | l'ordre est calculé : d'abord les dépendances, ensuite ceux qui les utilisent |
| une dépendance oubliée → `NullPointerException` plus tard | une dépendance introuvable → **l'application refuse de démarrer** |

**Un bean**, c'est tout simplement **un objet géré par le conteneur** : créé par lui, rangé dans le contexte, et injecté là où on en a besoin.

**Une seule instance par défaut.** Le conteneur crée **un seul** objet par bean, et le donne à tous ceux qui le demandent : on dit que la portée (*scope*) par défaut est **singleton**. Le bug de l'expérience 2 du module 1 (deux repositories différents, et un exercice introuvable) ne peut donc plus se produire par accident.

## 2. Déclarer un bean avec une annotation

On pose une annotation sur la classe. Au démarrage, le **scan des composants** (`@ComponentScan`, inclus dans `@SpringBootApplication`) la trouve, et le conteneur la crée.

| Annotation | Pour quoi | Exemple |
|---|---|---|
| `@Component` | un composant quelconque | `ConsoleEmailSender` |
| `@Service` | un service : la logique métier | `LoanService` |
| `@Repository` | un accès aux données | `JdbcBookRepository` |
| `@Controller`, `@RestController` | un point d'entrée web (module 5) | |

`@Service` et `@Repository` sont des **variantes de `@Component`** : techniquement, elles font la même chose. Elles servent surtout à **dire le rôle** de la classe. `@Repository` ajoute une seule chose : Spring traduit les exceptions techniques de la base en exceptions Spring (on s'en servira au module 4).

```java
@Service
public class LoanService {

    private final BookRepository bookRepository;
    private final EmailSender emailSender;

    public LoanService(BookRepository bookRepository, EmailSender emailSender) {
        this.bookRepository = Objects.requireNonNull(bookRepository, "bookRepository est obligatoire");
        this.emailSender = Objects.requireNonNull(emailSender, "emailSender est obligatoire");
    }
    // …
}
```

**Le nom d'un bean** est, par défaut, le nom de sa classe **avec une minuscule** au début : `loanService`, `consoleEmailSender`. Il servira au choix entre plusieurs implémentations (section 6).

**Le scan part du package de la classe principale**, et descend dans tous ses sous-packages. Une classe rangée **ailleurs** (au-dessus, ou dans un autre package racine) n'est pas trouvée, et **aucune erreur ne le signale**. C'est pour ça que `ForgeApplication` est dans le package de base.

## 3. L'injection par constructeur

Le conteneur regarde le **constructeur** de la classe, et lui fournit un bean pour chaque paramètre, d'après son **type**. Ici, il cherche un bean de type `BookRepository` et un bean de type `EmailSender`.

- **Avec un seul constructeur, aucune annotation n'est nécessaire.** Dans les vieux projets, tu verras `@Autowired` au-dessus du constructeur : c'est devenu facultatif.
- **Les paramètres sont des interfaces.** Spring cherche **un bean qui implémente** l'interface. Le service ne sait toujours pas quelle implémentation il reçoit : c'est le principe du module 1, appliqué automatiquement.
- **Tes tests unitaires ne changent pas.** Une classe annotée `@Service` reste une classe Java ordinaire. Dans un test, tu la crées toujours avec `new`, en lui passant tes fakes. C'est le grand avantage de l'injection par constructeur.

### Les autres façons d'injecter, et pourquoi on les évite

```java
@Service
public class LoanService {

    @Autowired                                      // ⚠️ injection par attribut
    private BookRepository bookRepository;
}
```

| | Par constructeur ✅ | Par attribut (`@Autowired` sur l'attribut) |
|---|---|---|
| Attributs `final` | ✅ possible | ❌ impossible : Spring les remplit après la construction |
| Dépendances visibles | ✅ dans la signature du constructeur | ❌ cachées dans les attributs |
| Test unitaire avec `new` | ✅ on passe les fakes au constructeur | ❌ les attributs restent `null` sans Spring |
| Dépendance manquante | ✅ refus au démarrage | ✅ refus au démarrage |

**La règle** : par constructeur dans le code de l'application. L'injection par attribut n'est acceptable que dans les **classes de test** Spring (section 8), où il n'y a pas de constructeur à écrire.

## 4. Déclarer un bean avec `@Bean`

Une annotation sur la classe ne suffit pas toujours :
- **le constructeur demande une valeur qui n'est pas un bean**, comme un chemin de fichier (`Path`) ou une URL,
- **la création demande un peu de logique**, comme lire des variables d'environnement,
- **la classe ne t'appartient pas** : une bibliothèque, que tu ne peux pas annoter.

On écrit alors une **classe de configuration**, avec une méthode par bean :

```java
@Configuration
public class EmailConfig {

    @Bean
    public FileEmailSender fileEmailSender() {
        return new FileEmailSender(Path.of("emails.log"));    // la valeur que Spring ne pouvait pas deviner
    }
}
```

- **`@Configuration`** : une classe qui déclare des beans. Elle est elle-même trouvée par le scan.
- **`@Bean`** : ce que la méthode **renvoie** devient un bean. Son nom est celui de la méthode : `fileEmailSender`.
- **Une méthode `@Bean` peut avoir des paramètres** : Spring lui passe les beans demandés, comme pour un constructeur.

| | Annotation sur la classe (`@Component`…) | Méthode `@Bean` |
|---|---|---|
| Quand | la classe est à toi, et son constructeur ne demande que des beans | valeurs à fournir, logique de création, classe d'une bibliothèque |
| Où | sur la classe elle-même | dans une classe `@Configuration` |
| Nom du bean | le nom de la classe, avec une minuscule | le nom de la méthode |

⚠️ **Jamais les deux à la fois** sur la même classe : tu obtiendrais deux beans du même type.

## 5. Quand Spring ne trouve pas de bean

Si un constructeur demande un type pour lequel **aucun bean n'existe**, l'application **refuse de démarrer**, et Spring Boot affiche un rapport :

```
***************************
APPLICATION FAILED TO START
***************************

Description:

Parameter 0 of constructor in com.maxime.forge.exercise.ExerciseService required a bean of type
'com.maxime.forge.exercise.ExerciseRepository' that could not be found.

Action:

Consider defining a bean of type 'com.maxime.forge.exercise.ExerciseRepository' in your configuration.
```

**Comment le lire** : *qui* demande (`Parameter 0 of constructor in …ExerciseService`), *quoi* (`a bean of type …ExerciseRepository`), et *ce qui manque* (`could not be found`). Les causes habituelles :

| Cause | Correction |
|---|---|
| l'implémentation n'a pas d'annotation | ajouter `@Repository`, `@Component`… |
| elle est rangée en dehors du package de la classe principale | la déplacer sous le package de base |
| il n'existe aucune implémentation dans `src/main` | en écrire une, ou en déclarer une avec `@Bean` |

C'est le *fail fast* du module 1, appliqué à tout le programme : l'erreur apparaît **au démarrage**, avant la moindre requête, et le message dit exactement quoi corriger.

## 6. Plusieurs implémentations d'une même interface

Si **plusieurs** beans implémentent l'interface demandée, Spring ne sait pas lequel choisir :

```
Description:

Parameter 2 of constructor in com.maxime.forge.workout.WorkoutService required a single bean, but 3 were found:
	- celebrationRecordNotifier: defined in file [.../CelebrationRecordNotifier.class]
	- consoleRecordNotifier: defined in file [.../ConsoleRecordNotifier.class]
	- fileRecordNotifier: defined by method 'fileRecordNotifier' in class path resource [.../NotificationConfig.class]

Action:

Consider marking one of the beans as @Primary, updating the consumer to accept multiple beans, or using @Qualifier
to identify the bean that should be consumed
```

Le message liste les candidats, **avec leur nom de bean**, et propose trois solutions :

### `@Primary` : le choix par défaut

```java
@Component
@Primary                                         // choisi quand on demande « un EmailSender » sans préciser
public class ConsoleEmailSender implements EmailSender { … }
```

### `@Qualifier` : un choix précis, à l'endroit de l'injection

```java
public LoanService(BookRepository bookRepository,
                   @Qualifier("fileEmailSender") EmailSender emailSender) {    // le nom du bean voulu
```

`@Qualifier` l'emporte sur `@Primary`. On l'utilise quand **un** consommateur a besoin d'une implémentation différente de celle par défaut.

### Une liste : tous les beans d'un coup

```java
public BroadcastEmailSender(List<EmailSender> senders) {    // tous les beans EmailSender, dans une liste
```

Utile pour **prévenir tout le monde** : on parcourt la liste, et on appelle chaque implémentation.

| Situation | Solution |
|---|---|
| Une implémentation est la bonne dans la plupart des cas | `@Primary` sur elle |
| Un consommateur veut une implémentation précise | `@Qualifier("nomDuBean")` sur son paramètre |
| On veut toutes les implémentations | un paramètre `List<…>` |
| L'implémentation dépend de l'environnement (développement, production…) | un **profil** (section 7, et étape 3) |

Le message mentionne aussi *missing parameter name information*. Si le **nom du paramètre** correspond au nom d'un bean (`consoleRecordNotifier`), Spring le choisit. Ce mécanisme existe, mais il est fragile : un simple renommage de paramètre change le comportement. Préfère `@Primary` ou `@Qualifier`, qui disent clairement l'intention.

## 7. Exécuter du code au démarrage : `CommandLineRunner`

Un bean qui implémente **`CommandLineRunner`** voit sa méthode `run` appelée **une fois**, juste après le démarrage du conteneur. Ses dépendances sont injectées comme pour n'importe quel bean : c'est le remplaçant naturel du scénario de ton ancien `Main`.

```java
@Component
@Profile("demo")                                          // seulement si le profil « demo » est actif
public class DemoLoans implements CommandLineRunner {

    private final LoanService loanService;

    public DemoLoans(LoanService loanService) {
        this.loanService = Objects.requireNonNull(loanService, "loanService est obligatoire");
    }

    @Override
    public void run(String... args) {
        // … le scénario de démonstration
    }
}
```

### Écrire la méthode `run`

`run` est une méthode ordinaire : elle **appelle les services**, l'un après l'autre, comme le faisait le `main` d'un programme classique. Elle ne contient **aucune règle métier** : le scénario se contente de raconter une histoire, et ce sont les services qui travaillent.

Voici le scénario de la bibliothèque : retrouver un livre déjà rangé en base, ouvrir un emprunt, y ajouter le livre, clôturer l'emprunt, puis vérifier qu'un ajout est refusé.

```java
@Override
public void run(String... args) {
    // 1. Lire ce qui existe déjà en base, et l'afficher
    List<Book> books = catalogService.listBooks();
    System.out.println("Livres en base : " + books.stream().map(Book::getTitle).toList());

    // 2. Retrouver UN livre précis dans cette liste, et garder son identifiant
    UUID duneId = books.stream()
            .filter(book -> book.getTitle().equals("Dune"))
            .findFirst()
            .orElseThrow(() -> new IllegalStateException("Livre introuvable en base : Dune"))
            .getId();

    // 3. Démarrer : le service crée l'emprunt et le renvoie
    UUID loanId = loanService.openLoan(LocalDate.now()).getId();

    // 4. Agir : les services travaillent avec des identifiants
    loanService.addBook(loanId, duneId);

    // 5. Terminer, puis provoquer le refus, sans arrêter le programme
    loanService.closeLoan(loanId);
    try {
        loanService.addBook(loanId, duneId);
    } catch (IllegalStateException e) {
        System.out.println(e.getMessage());
    }
}
```

**Retrouver un élément dans une liste**, ligne par ligne :

| Ligne | Ce qu'elle fait | Ce qu'on obtient |
|---|---|---|
| `books.stream()` | parcourir les livres, un par un | un flux de `Book` |
| `.filter(book -> book.getTitle().equals("Dune"))` | ne garder que ceux pour lesquels la condition est vraie | un flux réduit aux livres « Dune » |
| `.findFirst()` | prendre le premier, s'il y en a un | un `Optional<Book>` : une boîte, peut-être vide |
| `.orElseThrow(() -> new IllegalStateException(…))` | ouvrir la boîte, ou lever une exception si elle est vide | un `Book` |
| `.getId()` | garder son identifiant | un `UUID` |

**Pourquoi un `try / catch` à la fin ?** Le refus est **attendu** : c'est justement ce que le scénario veut montrer. Sans le `catch`, l'exception sortirait de `run`, et Spring Boot arrêterait l'application avec une erreur.

⚠️ **Une exception qui sort de `run` fait échouer le démarrage.** C'est le bon comportement pour une vraie erreur, comme un livre absent de la base : le message s'affiche, et l'application s'arrête.

### Les profils, en bref

Un **profil** est une étiquette d'environnement : `demo`, `dev`, `test`, `prod`… Un bean marqué `@Profile("demo")` **n'existe que si ce profil est actif**. Sans profil actif, Spring Boot utilise le profil `default`, comme l'affiche le démarrage :

```
No active profile set, falling back to 1 default profile: "default"
```

| Pour lancer avec un profil | Commande |
|---|---|
| avec Maven | `./mvnw spring-boot:run -Dspring-boot.run.profiles=demo` |
| avec le jar | `java -jar target/forge-0.1.0-SNAPSHOT.jar --spring.profiles.active=demo` |
| depuis IntelliJ | dans la configuration de lancement, **Program arguments** : `--spring.profiles.active=demo` |

Le démarrage affiche alors `The following 1 profile is active: "demo"`.

**Pourquoi un profil pour le scénario ?** Sans lui, le scénario s'exécuterait à **chaque** démarrage, y compris dans les tests `@SpringBootTest`, qui démarrent eux aussi tout le conteneur. Les profils sont détaillés à l'étape 3.

## 8. Tester avec Spring

```java
@SpringBootTest
class LibraryApplicationTests {

    @Autowired                                          // en test, l'injection par attribut est acceptable
    private EmailSender emailSender;

    @Test
    void usesConsoleSenderByDefault() {
        assertInstanceOf(ConsoleEmailSender.class, emailSender);
    }
}
```

- **Ce qu'on teste ainsi** : **l'assemblage**. Le bon bean est-il injecté ? Le contexte démarre-t-il ?
- **Ce qu'on continue de tester sans Spring** : les **règles**. Tes tests de `WorkoutSession` et de `WorkoutService` créent leurs objets avec `new` : ils restent rapides, et n'ont aucune raison de changer.
- **`@SpringBootTest` cherche la classe principale en remontant les packages** à partir du package du test. Si elle est rangée plus bas, dans un sous-package, il ne la trouve pas :

```
java.lang.IllegalStateException: Unable to find a @SpringBootConfiguration by searching packages upwards from the test.
```

## 9. Les identifiants de la base : `.env` et `@Value`

### Le problème

`System.getenv` ne voit que les variables **du processus qui lance le programme**. Or le fichier `.env` n'est lu **que par Docker Compose** : ni Java ni IntelliJ ne le connaissent. Il fallait donc recopier les identifiants à chaque endroit : dans le terminal, dans chaque configuration de lancement d'IntelliJ, dans le modèle JUnit… Un oubli, et l'application s'arrête :

```
Variable d'environnement manquante : POSTGRES_DB
```

### La solution : Spring lit le `.env` lui-même

🍳 Au lieu de photocopier le code du coffre pour chaque employé, on affiche **un seul exemplaire** dans le bureau du gérant, et lui seul le consulte.

⚙️ Une ligne dans `application.properties` :

```properties
spring.config.import=optional:file:.env[.properties]
```

| Morceau | Sens |
|---|---|
| `spring.config.import` | charger un fichier de configuration supplémentaire |
| `optional:` | ne pas échouer si le fichier n'existe pas. En production, il n'y aura pas de `.env` |
| `file:.env` | le fichier `.env`, dans le dossier depuis lequel l'application est lancée : la racine du projet |
| `[.properties]` | le lire au format `clé=valeur`. Spring ne reconnaît pas l'extension `.env`, on lui indique donc le format |

### Lire une valeur : `@Value`

`@Value("${NOM}")` injecte une valeur de configuration, comme un bean, dans un paramètre ou un attribut :

```java
@Configuration
public class StorageConfig {

    @Bean
    public ConnectionFactory connectionFactory(
            @Value("${LIBRARY_DB_NAME}") String database,
            @Value("${LIBRARY_DB_USER}") String user,
            @Value("${LIBRARY_DB_PASSWORD}") String password) {
        return new ConnectionFactory("jdbc:postgresql://localhost:5432/" + database, user, password);
    }
}
```

**Si la valeur n'existe nulle part**, l'application refuse de démarrer, avec un message qui nomme la clé :

```
Could not resolve placeholder 'POSTGRES_DB' in value "${POSTGRES_DB}"
```

### D'où vient une valeur ? L'ordre de priorité

Spring réunit plusieurs **sources de configuration**. Quand une clé existe à plusieurs endroits, la source la plus prioritaire gagne :

| Priorité | Source | Usage |
|---|---|---|
| 1 | les arguments de la ligne de commande (`--cle=valeur`) | un essai ponctuel |
| 2 | les **variables d'environnement** | **la production** (module 7) |
| 3 | les fichiers importés, comme `.env` | **le développement** |
| 4 | `application.properties` | les valeurs communes à tous les environnements |

C'est ce qui rend la solution **définitive** : en développement, Spring lit le `.env`. En production, il n'y a pas de `.env`, et les vraies variables d'environnement prennent le relais, **sans changer une ligne de code**.

⚠️ **Le revers de cette priorité** : une variable restée dans ton terminal, ou dans une configuration de lancement d'IntelliJ, **l'emporte sur le `.env`**. Si une valeur semble ignorée, c'est la première chose à vérifier.

⚠️ **Le `.env` reste hors de Git.** C'est toujours le `.gitignore` qui le protège.

À l'étape 3, ces identifiants passeront dans la configuration standard de Spring Boot (`spring.datasource.*`), qui remplacera `ConnectionFactory`.

## 10. Ce qui se passe au démarrage, en résumé

1. Le **scan** parcourt le package de la classe principale et ses sous-packages, et note chaque classe annotée.
2. Les classes `@Configuration` sont lues, et chaque méthode `@Bean` est notée.
3. Le conteneur calcule **l'ordre de création** : un bean est créé après ceux dont son constructeur a besoin.
4. Chaque bean est créé **une seule fois**, puis injecté partout où il est demandé.
5. S'il manque un bean, s'il y en a plusieurs sans choix clair, ou si deux beans dépendent l'un de l'autre (une **dépendance circulaire**), le démarrage **échoue**, avec un rapport.
6. Les `CommandLineRunner` sont exécutés.
7. L'application est prête : `Started ForgeApplication in … seconds`.
