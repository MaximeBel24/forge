# Cours, module 1, étape 2 : les services

> Faire travailler les objets ensemble : services, repositories et notifiers, `HashMap` et `Optional`.
> TP associé : [tp.md](tp.md) · Sommaire du module : [README.md](../README.md)

## 1. Qui fait quoi : service, repository, notifier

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

## 2. HashMap et Optional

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

## 3. Exemple : une bibliothèque (version naïve)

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

## 4. Bonnes pratiques rencontrées en route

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
