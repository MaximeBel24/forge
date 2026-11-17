# Cours, module 1, étape 3 : l'injection de dépendances

> Le couplage, et comment s'en débarrasser : interfaces, injection par constructeur, point d'assemblage et fakes.
> TP associé : [tp.md](tp.md) · Sommaire du module : [README.md](../README.md)

## 1. Le couplage : trois symptômes, une cause

La version naïve de l'étape 2 produit trois symptômes :

| Symptôme | Cause |
|---|---|
| `Main` plante : « Exercice introuvable » | chaque service fabrique **son propre** classeur, donc rien n'est partagé |
| Impossible de tester « pas de notification » | le service fabrique **lui-même** son notifier, donc on ne peut pas le remplacer |
| Changer de stockage oblige à modifier les services | les services sont **soudés** à une classe précise de repository |

**La cause unique : chaque classe fabrique elle-même ce dont elle a besoin.** C'est le **couplage**.

⚠️ La fausse bonne idée : passer la map en `static`. On obtient une seule map pour tout le programme, y compris entre les tests : un test laisse des données qui faussent le suivant, et on ne peut toujours rien remplacer.

## 2. L'idée : recevoir au lieu de fabriquer

🍳 Dans une cuisine où chaque cuisinier construit son propre frigo, ce que l'un range, l'autre ne le trouve pas. La solution tient en trois idées :

1. **On reçoit ses outils au lieu de les fabriquer.** Le gérant dit au cuisinier : « voici **le** frigo de la cuisine ».
2. **On demande « un frigo », pas une marque.** Petit frigo ou chambre froide, on s'en sert pareil. On peut donc changer d'équipement sans toucher aux recettes, ou fournir un **faux frigo** pour une inspection.
3. **Un seul responsable installe tout, le matin** : le **gérant**.

⚙️

| 🍳 Image | ⚙️ Terme |
|---|---|
| Recevoir ses outils | l'**injection de dépendances**, par le constructeur |
| Demander « un frigo », pas une marque | dépendre d'une **interface** |
| Le faux frigo pour l'inspection | un **fake** |
| Le gérant qui installe tout | le **point d'assemblage** (*composition root*) : `Main` |
| Les cuisiniers ne fabriquent plus rien, c'est le gérant qui décide | l'**inversion de contrôle** (*IoC*) |

## 3. Interfaces, injection par constructeur et point d'assemblage

### L'interface : un contrat
Une **interface** liste des méthodes sans les coder : c'est le « quoi », sans le « comment ». Une classe qui la **réalise** (`implements`) fournit le code de chaque méthode.

- **Le nommage** : l'interface prend le nom métier (`BookRepository`), et l'implémentation dit **comment** elle fonctionne (`InMemoryBookRepository`).
- **`@Override`** sur chaque méthode réalisée : si on se trompe de nom ou de paramètres, le compilateur le signale.

```java
public interface BookRepository {
    void save(Book book);
    Optional<Book> findById(UUID id);
    List<Book> findAll();
}
```

```java
public class InMemoryBookRepository implements BookRepository {

    private final Map<UUID, Book> books = new HashMap<>();

    @Override
    public void save(Book book) { books.put(book.getId(), book); }

    @Override
    public Optional<Book> findById(UUID id) { return Optional.ofNullable(books.get(id)); }

    @Override
    public List<Book> findAll() { return new ArrayList<>(books.values()); }
}
```

### L'injection par constructeur

```java
public class LoanService {

    private final BookRepository bookRepository;   // un contrat, pas une classe précise
    private final EmailSender emailSender;

    public LoanService(BookRepository bookRepository, EmailSender emailSender) {   // reçoit, ne fabrique pas
        this.bookRepository = bookRepository;
        this.emailSender = emailSender;
    }

    public void borrow(UUID bookId, String memberEmail) {
        // … strictement identique à la version naïve
    }
}
```

### Le point d'assemblage

```java
public static void main(String[] args) {
    BookRepository bookRepository = new InMemoryBookRepository();   // UN SEUL classeur…
    EmailSender emailSender = new SmtpEmailSender();

    CatalogService catalogService = new CatalogService(bookRepository);        // …partagé
    LoanService loanService = new LoanService(bookRepository, emailSender);   // par tous
}
```

- Les variables sont déclarées avec le type de l'**interface** : **seul le `new` nomme l'implémentation**.
- Pour changer de stockage, on ne modifie **qu'une ligne**, dans `Main`. Les services ne changent pas.

## 4. Tester avec un fake

🍳 Le vrai notifier est un **haut-parleur**. Le fake est un **greffier** : il **note** chaque annonce dans un carnet, et le test **lit le carnet**.

```java
// Dans src/test/java : jamais livré avec l'application
class FakeEmailSender implements EmailSender {

    final List<String> sentTo = new ArrayList<>();      // le carnet

    @Override
    public void send(String to, String content) {
        sentTo.add(to);                                 // on note au lieu d'envoyer
    }
}
```

```java
class LoanServiceTest {

    private final BookRepository bookRepository = new InMemoryBookRepository();
    private final FakeEmailSender emailSender = new FakeEmailSender();   // type du FAKE, pour lire le carnet
    private final LoanService loanService = new LoanService(bookRepository, emailSender);
    private final Book book = new Book("Dune");

    @BeforeEach
    void setUp() {
        bookRepository.save(book);       // exécuté avant CHAQUE test
    }

    @Test
    void sendsConfirmationEmailWhenBookIsBorrowed() {
        loanService.borrow(book.getId(), "alice@exemple.com");

        assertEquals(List.of("alice@exemple.com"), emailSender.sentTo);
    }
}
```

### La structure d'une classe de test

🍳 Chaque test est une **scène de théâtre**. Avant chaque scène, l'équipe technique **repart d'un plateau vide**, sort les accessoires (les attributs), puis fait la **mise en place** (`@BeforeEach`). Ensuite seulement, la scène est jouée (`@Test`).

⚙️ Voici ce que fait JUnit, **pour chaque test** :

| Ordre | Ce qui se passe | Dans le code |
|---|---|---|
| 1 | JUnit crée une **nouvelle instance** de la classe de test | tous les attributs sont initialisés : repositories vides, fake vide… |
| 2 | JUnit exécute la méthode **`@BeforeEach`** | la mise en place commune : créer les données, démarrer ce qu'il faut |
| 3 | JUnit exécute **la** méthode `@Test` | le scénario propre à ce test |

On sépare donc la classe en deux zones :

```java
class LoanServiceTest {

    // 1. Les outils : créés à la déclaration, donc final
    private final BookRepository bookRepository = new InMemoryBookRepository();
    private final FakeEmailSender emailSender = new FakeEmailSender();
    private final CatalogService catalogService = new CatalogService(bookRepository);
    private final LoanService loanService = new LoanService(bookRepository, emailSender);

    // 2. Ce que produit la mise en place : rempli dans setUp(), donc PAS final
    private Book dune;
    private Book foundation;

    @BeforeEach
    void setUp() {
        dune = catalogService.addBook("Dune");
        foundation = catalogService.addBook("Fondation");
    }

    @Test
    void sendsConfirmationEmailWhenBookIsBorrowed() {
        loanService.borrow(dune.getId(), "alice@exemple.com");

        assertEquals(1, emailSender.sentTo.size());
    }
}
```

- Un attribut `final` doit recevoir sa valeur **à sa déclaration** (ou dans le constructeur). Les attributs remplis dans `setUp()` ne peuvent donc pas être `final` : c'est l'exception à la règle.
- Techniquement, un attribut peut aussi appeler une méthode qui **renvoie** une valeur. Mais on réserve les attributs aux **outils**, et on regroupe la **mise en scène** dans `@BeforeEach`. C'est la partie « préparer » commune à tous les tests, et elle se lit d'un seul coup d'œil.

**À retenir** :
- **On ne remplace que ce qui sort du programme** (email, console, réseau) ou qu'on ne peut pas observer. Le repository en mémoire est rapide et sans effet extérieur : on l'utilise tel quel.
- **`@BeforeEach`** : la mise en place exécutée avant **chaque** test, après la création des attributs.
- **`@Disabled("raison")`** : désactive un test en le signalant comme `Skipped`. C'est plus honnête qu'un test vide, qui passerait.
- **L'autoboxing** : une `List<Double>` ne contient que des objets. Java emballe automatiquement chaque `double` dans un `Double`.
- ⚠️ **Les `double` dans une liste** : `assertEquals(List.of(101.33), liste)` compare sans marge. On compte avec `.size()`, et on compare une valeur avec `assertEquals(101.33, liste.get(0), 0.01)`.
- 💡 **Ce fake écrit à la main, c'est ce que Mockito génère automatiquement.**

## 5. Le lien avec Spring

Le **conteneur IoC** de Spring, c'est **un `Main` automatique**. Tu annotes tes classes (`@Service`, `@Repository`…), et au démarrage, Spring les fabrique **une seule fois**, dans le bon ordre, puis donne à chaque constructeur ce qu'il demande.
- C'est pour ça qu'on n'écrit jamais de `new` pour un service Spring.
- C'est pour ça que les repositories Spring Data sont des **interfaces** : tu écris le contrat, Spring fournit l'implémentation.
