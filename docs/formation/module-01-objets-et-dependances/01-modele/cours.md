# Cours, module 1, étape 1 : le modèle

> Des objets qui protègent leurs propres règles : encapsulation, entités et valeurs, et comment tester ces règles.
> TP associé : [tp.md](tp.md) · Sommaire du module : [README.md](../README.md)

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
