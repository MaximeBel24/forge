# Cours, module 1 : objets et dépendances

> Comment modéliser un domaine avec des objets qui protègent leurs règles, comment les faire travailler ensemble, et pourquoi on finit par **injecter** leurs dépendances. C'est la base de tout Spring.
> Pour chaque notion, 🍳 **l'image** d'abord, puis ⚙️ **la technique**.
> TP associé : [tp-01-objets-et-dependances.md](../tp/tp-01-objets-et-dependances.md)

## Sommaire

- **Partie A : le modèle** (étape 1)
  1. [Classe et objet](#1-classe-et-objet)
  2. [L'encapsulation](#2-lencapsulation)
  3. [Identité ou valeur : classe ou record](#3-identité-ou-valeur--classe-ou-record)
  4. [Les enums](#4-les-enums)
  5. [Exemple complet : un compte bancaire](#5-exemple-complet--un-compte-bancaire)
  6. [Tester les règles d'un objet](#6-tester-les-règles-dun-objet)
- **Partie B : les services** (étape 2)
  7. [Qui fait quoi : service, repository, notifier](#7-qui-fait-quoi--service-repository-notifier)
  8. [HashMap et Optional](#8-hashmap-et-optional)
  9. [Exemple : une bibliothèque (version naïve)](#9-exemple--une-bibliothèque-version-naïve)
  10. [Bonnes pratiques rencontrées en route](#10-bonnes-pratiques-rencontrées-en-route)
- **Partie C : l'injection de dépendances** (étape 3)
  11. [Le couplage : trois symptômes, une cause](#11-le-couplage--trois-symptômes-une-cause)
  12. [L'idée : recevoir au lieu de fabriquer](#12-lidée--recevoir-au-lieu-de-fabriquer)
  13. [Interfaces, injection par constructeur et point d'assemblage](#13-interfaces-injection-par-constructeur-et-point-dassemblage)
  14. [Tester avec un fake](#14-tester-avec-un-fake)
  15. [Le lien avec Spring](#15-le-lien-avec-spring)
- [Lexique](#lexique)

---

# Partie A : le modèle

## 1. Classe et objet

🍳 Une **classe**, c'est un **moule à gâteau**. Un **objet**, c'est un gâteau sorti du moule. Un seul moule permet de faire autant de gâteaux que l'on veut : même forme, mais chacun a sa propre garniture.

⚙️ La classe décrit des **attributs** (ce que l'objet *contient*) et des **méthodes** (ce que l'objet *sait faire*). Chaque `new` fabrique un **nouvel** objet, avec ses propres valeurs.

## 2. L'encapsulation

🍳 Un **distributeur de boissons** : on appuie sur des boutons, mais on n'ouvre pas la machine. Et c'est **la machine elle-même** qui fait respecter ses règles : pas de boisson sans paiement. Un bon objet **protège ses propres règles**, ce n'est pas au reste du programme de penser à vérifier.

⚙️

| Règle | Pourquoi |
|---|---|
| Attributs **`private`** | Personne ne les modifie de l'extérieur. |
| **Pas de setters** par défaut | Un `setStatus(...)` permettrait de rouvrir une séance terminée. On expose plutôt des **méthodes métier** (`finish()`, `addSet(...)`) qui vérifient avant d'agir. |
| **`final`** sur ce qui ne change jamais | Le compilateur interdit la modification, **et oblige** à donner une valeur dans le constructeur. Un oubli devient une erreur de compilation. |
| **Copie défensive** des listes | Si `getSets()` renvoie la vraie liste, n'importe qui peut faire `.add(...)` et contourner `addSet`. On renvoie `List.copyOf(sets)`, une copie non modifiable. |
| **`final` sur une liste** | Interdit de **remplacer** la liste par une autre, mais pas d'en **modifier le contenu**. |

**Quelle exception lever quand une règle est violée ?**
- `IllegalArgumentException` : la **valeur** reçue est invalide (0 répétition).
- `IllegalStateException` : la valeur est correcte, mais l'objet **n'est pas dans le bon état** (la séance est terminée).
- `NullPointerException`, via `Objects.requireNonNull(x, "message")` : une valeur obligatoire est absente.

**Le principe *fail fast*** : on refuse une valeur invalide **au moment où elle entre**, pas plus tard. Sinon, l'erreur éclate loin de sa cause. Par exemple, `List.copyOf` refuse les `null` : une série `null` acceptée par `addSet` ferait planter `getSets()` bien plus tard.

## 3. Identité ou valeur : classe ou record

🍳
- Un **billet de 10 €** n'est défini que par sa **valeur** : deux billets se valent, et un billet ne change jamais.
- **Toi**, tu as une **identité** : tu restes toi, même si tu changes de coupe de cheveux.

⚙️

| | Identité (une *entité*) | Valeur |
|---|---|---|
| Dans Forge | `Exercise`, `WorkoutSession` | `SetEntry` |
| En Java | une **classe**, avec un `id` | un **`record`** |
| Modifiable ? | oui, mais seulement via ses méthodes métier | **jamais** : tout est `final` |
| `equals` | vrai seulement si c'est **le même objet** | vrai si les **valeurs** sont égales |

**Le `record`** : en une ligne, Java génère :
- le constructeur,
- les accesseurs, qui s'appellent **`reps()`** et pas `getReps()`,
- `equals`, `hashCode` et `toString`.

Pour valider les valeurs, on utilise un **constructeur compact** : un bloc sans parenthèses, exécuté avant l'enregistrement des valeurs.

```java
public record Transaction(double amount, String label) {

    public Transaction {
        if (amount <= 0) {
            throw new IllegalArgumentException("Le montant doit être positif : " + amount);
        }
        Objects.requireNonNull(label, "label est obligatoire");
    }
}
```

⚠️ Un record compare ses éléments avec leur propre `equals`. Si un record contient une entité, deux records ne seront égaux que s'ils pointent vers **le même** objet entité.

## 4. Les enums

Une **liste fermée** de valeurs possibles. Le compilateur refuse toute autre valeur.

```java
public enum AccountStatus { OPEN, CLOSED }
```

## 5. Exemple complet : un compte bancaire

```java
public class BankAccount {

    private final UUID id;                         // identité : ne change jamais
    private final String owner;
    private AccountStatus status;                  // change, mais seulement via close()
    private final List<Transaction> deposits = new ArrayList<>();

    public BankAccount(String owner) {
        this.id = UUID.randomUUID();               // identifiant unique au monde
        this.owner = owner;
        this.status = AccountStatus.OPEN;
    }

    public void deposit(Transaction transaction) {
        Objects.requireNonNull(transaction, "la transaction est obligatoire");   // fail fast
        if (status == AccountStatus.CLOSED) {
            throw new IllegalStateException("Compte fermé : dépôt impossible");
        }
        deposits.add(transaction);
    }

    public void close() {
        if (status == AccountStatus.CLOSED) {
            throw new IllegalStateException("Compte déjà fermé");
        }
        status = AccountStatus.CLOSED;
    }

    public double balance() {
        double total = 0;
        for (Transaction t : deposits) {
            total += t.amount();
        }
        return total;
        // Équivalent en stream : deposits.stream().mapToDouble(Transaction::amount).sum();
    }

    public UUID getId() { return id; }
    public String getOwner() { return owner; }
    public AccountStatus getStatus() { return status; }

    public List<Transaction> getDeposits() {
        return List.copyOf(deposits);              // copie non modifiable
    }
}
```

## 6. Tester les règles d'un objet

### Tester qu'une exception est levée : `assertThrows`

```java
@Test
void refusesDepositOnClosedAccount() {
    BankAccount account = new BankAccount("Alice");
    account.close();                                              // préparer : mettre dans le bon état

    assertThrows(IllegalStateException.class,
            () -> account.deposit(new Transaction(50, "Salaire")));   // agir + vérifier
    assertTrue(account.getDeposits().isEmpty());                  // le refus n'a laissé aucune trace
}
```

- **`() -> ...` est une lambda** : du code confié à JUnit sans l'exécuter soi-même. JUnit l'exécute, attrape l'exception et vérifie son type. Si on appelait la méthode directement, l'exception ferait planter le test avant d'être attrapée.
- **Dans la lambda, uniquement l'appel qui doit échouer.** La mise en place (`close()`) se fait avant. Sinon, si la mise en place plantait avec la même exception, le test passerait à tort.
- **`assertThrows` renvoie l'exception attrapée.** On peut donc vérifier son message :

  ```java
  IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
          () -> new Transaction(-5, "Remboursement"));
  assertTrue(e.getMessage().contains("positif"));
  ```

- **La référence de méthode** : `account::close` est un raccourci pour `() -> account.close()`. On ne peut l'utiliser que si la lambda ne fait **qu'appeler une seule méthode, sans argument**.

### Tester qu'une valeur est acceptée : `assertDoesNotThrow`

`assertDoesNotThrow` vérifie qu'**aucune** exception n'est levée. Il ne prend donc **pas** de type d'exception, seulement la lambda.

```java
Transaction t = assertDoesNotThrow(() -> new Transaction(0.01, "Arrondi"));
assertEquals(0.01, t.amount(), 0.001);
```

Si la lambda renvoie une valeur, `assertDoesNotThrow` te la rend.

### Regrouper des vérifications : `assertAll`

`assertAll` exécute **toutes** les vérifications, même si l'une échoue, et les signale toutes en même temps.

```java
assertAll(
        () -> assertEquals(AccountStatus.OPEN, account.getStatus()),
        () -> assertEquals(0, account.balance(), 0.001)
);
```

- ✅ À utiliser pour plusieurs vérifications **indépendantes** sur un **même état**.
- ❌ À éviter pour une **suite d'étapes** (« tenter, puis vérifier que rien n'a changé ») : on écrit alors les lignes l'une après l'autre.

### Les bonnes pratiques de test

- **Une seule valeur invalide par test de refus.** Toutes les autres doivent être valides, pour que l'exception ne puisse venir que de la règle testée.
- **Tester au plus près des bornes.** Pour « RPE entre 1 et 10 », on teste que 10 est **accepté** et que 10,5 est **refusé**. L'erreur la plus classique en programmation est le décalage aux bornes : `<=` au lieu de `<`.
- **Un refus ne doit laisser aucune trace.** Après un refus, on vérifie que l'état n'a pas changé.
- **JUnit crée une nouvelle instance de la classe de test pour chaque méthode `@Test`.** Les attributs de la classe de test sont donc neufs pour chaque test : on peut y déclarer les objets communs sans risque qu'un test pollue le suivant.

---

# Partie B : les services

## 7. Qui fait quoi : service, repository, notifier

🍳 Les objets du modèle sont des **ingrédients** qui connaissent leurs règles. Mais il faut quelqu'un pour **coordonner** le travail. Pour enregistrer une série, il faut aller chercher la séance aux archives, lui demander d'ajouter la série, la ranger, puis annoncer un éventuel record. Ce coordinateur, c'est le **service**.

⚙️

| Rôle | 🍳 Image | ⚙️ Ce qu'il fait |
|---|---|---|
| **Repository** | le classeur d'archives | range et retrouve les objets par leur `id` (aujourd'hui une `HashMap`, demain une base de données) |
| **Notifier** | le haut-parleur | annonce un événement (aujourd'hui la console, plus tard une notification sur le téléphone) |
| **Service** | le coordinateur | enchaîne les étapes : récupérer, faire agir les objets, ranger, prévenir |

**Où placer une règle ?**
- Une règle qui ne concerne **qu'un objet et ses propres données** va **dans l'objet**. Exemple : une séance terminée refuse une série.
- Une règle qui a besoin de **plusieurs objets ou du monde extérieur** va **dans le service**. Exemple : un record se détecte en comparant avec **toutes** les séances.

## 8. HashMap et Optional

**Une `HashMap`**, c'est un dictionnaire : à une **clé** correspond une **valeur**.

```java
Map<UUID, Book> books = new HashMap<>();
books.put(book.getId(), book);   // range, ou remplace si la clé existe déjà
books.get(id);                   // retrouve, ou renvoie null si la clé est absente
books.values();                  // tous les objets rangés
```

**`Optional` : ne jamais renvoyer `null`.** Un `null` finit tôt ou tard en `NullPointerException`, souvent loin de la cause. `Optional` est une **boîte qui peut être vide** : elle oblige l'appelant à traiter le cas « absent ».

```java
public Optional<Book> findById(UUID id) {
    return Optional.ofNullable(books.get(id));      // boîte vide si absent
}

Book book = repository.findById(id)
        .orElseThrow(() -> new IllegalArgumentException("Livre introuvable : " + id));
```

`orElseThrow` ouvre la boîte. Si elle est vide, il exécute la lambda et lève l'exception qu'elle crée. C'est exactement ce que renvoie `findById` dans **Spring Data**.

## 9. Exemple : une bibliothèque (version naïve)

```java
public class BookRepository {

    private final Map<UUID, Book> books = new HashMap<>();

    public void save(Book book) { books.put(book.getId(), book); }

    public Optional<Book> findById(UUID id) { return Optional.ofNullable(books.get(id)); }

    public List<Book> findAll() { return new ArrayList<>(books.values()); }   // une copie
}
```

```java
public class LoanService {

    // ⚠️ Version NAÏVE : le service fabrique lui-même ce dont il a besoin
    private final BookRepository bookRepository = new BookRepository();
    private final EmailSender emailSender = new EmailSender();

    public void borrow(UUID bookId, String memberEmail) {
        Book book = bookRepository.findById(bookId)                                       // 1. récupérer
                .orElseThrow(() -> new IllegalArgumentException("Livre introuvable : " + bookId));
        book.borrow();                                                                    // 2. faire agir l'objet
        bookRepository.save(book);                                                        // 3. ranger
        emailSender.send(memberEmail, "Vous avez emprunté " + book.getTitle());           // 4. prévenir
    }
}
```

Avec une base de données, l'étape 3 (« ranger ») sera **obligatoire**, même si en mémoire c'est le même objet.

## 10. Bonnes pratiques rencontrées en route

### `equals` et `==`
- `==` vérifie que c'est **le même objet en mémoire**.
- `.equals(...)` compare **le contenu**.

Pour des objets, comme un `UUID` ou une `String`, on utilise **toujours `.equals`**.

### Comparer les entités par leur `id`
Avec une base de données, le même exercice peut être chargé sous la forme de **deux objets Java différents**. Seul l'`id` est fiable : `set.exercise().getId().equals(exerciseId)`.

### Un commentaire qui explique un bloc, c'est un nom de méthode qui s'ignore
Si un bloc a besoin d'un commentaire du type `// Calcule le meilleur 1RM…`, extrais-le dans une méthode `private` qui porte ce nom (`findBestOneRepMax`). La méthode principale se lit alors comme une suite d'étapes. Même logique pour du code dupliqué : `findSessionOrThrow`.

### Le motif « chercher le maximum »
Une variable déclarée **avant** les boucles retient « le meilleur vu jusqu'ici ». Elle est mise à jour **dans** les boucles chaque fois qu'on trouve mieux. Pour parcourir des listes de listes (séances → séries), on imbrique deux boucles.

### Lire une stack trace
```
Exception in thread "main" java.lang.IllegalArgumentException: Exercice introuvable : e5fc…
	at com.maxime.forge.WorkoutService.lambda$logSet$0(WorkoutService.java:23)
	at java.base/java.util.Optional.orElseThrow(Optional.java:403)
	at com.maxime.forge.WorkoutService.logSet(WorkoutService.java:23)
	at com.maxime.forge.Main.main(Main.java:19)
```
- **La 1re ligne dit quoi** : le type d'exception et son message.
- **Les lignes `at …` disent où**, du plus récent (en haut) au plus ancien (en bas). On les lit **de bas en haut** pour reconstituer l'histoire.
- On saute les lignes `java.base/…` (le code de Java lui-même) pour se concentrer sur **ses propres classes**.

### Le `catch`
- **Attrape l'exception que tu attends** (`IllegalStateException`), pas `Exception`, qui masquerait un bug imprévu.
- Pour afficher un message à l'utilisateur, utilise `e.getMessage()`. `printStackTrace()` sert au débogage.

### Lancer un programme depuis le terminal
```bash
mvn -q compile
```
```bash
java -cp target/classes com.maxime.forge.Main
```
`-cp` (*classpath*) indique à la JVM où trouver les `.class`.

---

# Partie C : l'injection de dépendances

## 11. Le couplage : trois symptômes, une cause

La version naïve de l'étape 2 produit trois symptômes :

| Symptôme | Cause |
|---|---|
| `Main` plante : « Exercice introuvable » | chaque service fabrique **son propre** classeur, donc rien n'est partagé |
| Impossible de tester « pas de notification » | le service fabrique **lui-même** son notifier, donc on ne peut pas le remplacer |
| Changer de stockage oblige à modifier les services | les services sont **soudés** à une classe précise de repository |

**La cause unique : chaque classe fabrique elle-même ce dont elle a besoin.** C'est le **couplage**.

⚠️ La fausse bonne idée : passer la map en `static`. On obtient une seule map pour tout le programme, y compris entre les tests : un test laisse des données qui faussent le suivant, et on ne peut toujours rien remplacer.

## 12. L'idée : recevoir au lieu de fabriquer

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

## 13. Interfaces, injection par constructeur et point d'assemblage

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

## 14. Tester avec un fake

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

## 15. Le lien avec Spring

Le **conteneur IoC** de Spring, c'est **un `Main` automatique**. Tu annotes tes classes (`@Service`, `@Repository`…), et au démarrage, Spring les fabrique **une seule fois**, dans le bon ordre, puis donne à chaque constructeur ce qu'il demande.
- C'est pour ça qu'on n'écrit jamais de `new` pour un service Spring.
- C'est pour ça que les repositories Spring Data sont des **interfaces** : tu écris le contrat, Spring fournit l'implémentation.

---

## Lexique

| Terme | Définition courte |
|---|---|
| Classe / objet | le moule / un gâteau sorti du moule |
| Encapsulation | un objet protège ses propres règles et données |
| Méthode métier | une méthode qui exprime une action du domaine et vérifie ses règles (`finish()`) |
| Copie défensive | renvoyer une copie, pour qu'on ne puisse pas modifier l'original de l'extérieur |
| Fail fast | refuser une valeur invalide dès son entrée |
| Entité | un objet avec une identité (`id`), qui évolue dans le temps |
| Valeur (`record`) | un objet défini uniquement par ses valeurs, immuable |
| Constructeur compact | le bloc de validation d'un record |
| Lambda | du code passé comme une valeur : `() -> ...` |
| Référence de méthode | un raccourci de lambda : `objet::methode` |
| Repository | ce qui range et retrouve les objets |
| Service | ce qui coordonne les objets et le monde extérieur |
| `Optional` | une boîte qui peut être vide, à la place de `null` |
| Stack trace | la pile des appels au moment d'une exception |
| Couplage | une classe soudée aux classes précises qu'elle fabrique elle-même |
| Interface | un contrat : des méthodes sans implémentation |
| Injection de dépendances | recevoir ses dépendances (par le constructeur) au lieu de les fabriquer |
| Point d'assemblage | le seul endroit qui fabrique et branche les objets (`Main`) |
| Inversion de contrôle (IoC) | ce n'est plus la classe qui décide de ses dépendances, c'est l'extérieur |
| Fake | une fausse implémentation, écrite pour les tests |
| `@BeforeEach` / `@Disabled` | préparer avant chaque test / désactiver un test en le signalant |
