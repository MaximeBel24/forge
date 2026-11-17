# Cours, module 2, étape 6 : un agrégat et ses transactions

> Ranger et relire une séance **avec toutes ses séries**, en une seule opération qui réussit entièrement ou pas du tout. C'est la découverte des **transactions**, l'une des promesses les plus précieuses d'une base de données.
> TP associé : [tp.md](tp.md) · Sommaire du module : [README.md](../README.md)

Tous les exemples de ce cours portent sur une **commande** et ses **lignes de commande**, la même structure qu'une séance et ses séries. Tout le code a été exécuté sur une vraie base PostgreSQL, tests compris, avant d'être écrit ici.

## 1. L'agrégat : une séance et ses séries forment un tout

🍳 Un **carnet de séance** ne se range pas page par page. On le range **en entier**, et on le ressort **en entier**. Une série seule, sortie de son carnet, n'a pas de sens.

⚙️ C'est ce qu'on appelle un **agrégat** :
- **une racine**, l'entité qui a une identité : la séance (ou la commande),
- **les éléments qu'elle contient**, des valeurs sans identité propre : les séries (ou les lignes de commande),
- **une règle** : on range et on relit **toujours l'agrégat complet**, en passant par sa racine.

Tu l'as déjà construit au module 1, sans le nommer : `WorkoutSession` protège sa liste de séries, et c'est elle qui accepte ou refuse une nouvelle série. Côté base, ça se traduit par deux tables (`workout_sessions` et `set_entries`), mais par **un seul** repository, `SessionRepository`. Il n'y a pas de repository de séries.

| L'agrégat | En Java | En base |
|---|---|---|
| La racine | `Order`, une classe avec un `id` | la table `orders` |
| Ses éléments | `OrderLine`, un `record` | la table `order_lines`, avec une clé étrangère vers `orders` et un numéro de ligne |
| Ce qu'ils référencent | `Product`, une autre entité | la table `products` : les lignes ne contiennent que son `id` |

## 2. Reconstituer une entité avec son état

À l'étape 5, reconstituer un exercice demandait seulement de garder son identifiant. Une commande a aussi un **état** (son statut) et un **contenu** (ses lignes). Le constructeur de reconstitution reçoit donc **tout** :

```java
public class Order {

    private final UUID id;
    private final LocalDate date;
    private OrderStatus status;
    private final List<OrderLine> lines;

    public Order(LocalDate date) {                                   // une commande qui NAÎT
        this(UUID.randomUUID(), date, OrderStatus.OPEN, List.of());
    }

    public Order(UUID id, LocalDate date, OrderStatus status, List<OrderLine> lines) {   // une commande qui EXISTE
        this.id = Objects.requireNonNull(id, "id est obligatoire");
        this.date = Objects.requireNonNull(date, "date est obligatoire");
        this.status = Objects.requireNonNull(status, "status est obligatoire");
        this.lines = new ArrayList<>(Objects.requireNonNull(lines, "lines est obligatoire"));   // SA propre copie
    }

    public void addLine(OrderLine line) {
        Objects.requireNonNull(line, "line est obligatoire");
        if (status == OrderStatus.PAID) {
            throw new IllegalStateException("Commande payée : impossible d'ajouter une ligne");
        }
        lines.add(line);
    }
    // pay(), getters, getLines() qui renvoie List.copyOf(lines)…
}
```

### Pourquoi `new ArrayList<>(…)` et pas `this.lines = lines` ?

Deux raisons, et la seconde est un vrai piège :
1. **La commande doit posséder sa propre liste.** Si elle gardait la liste reçue, celui qui l'a fournie pourrait encore la modifier de l'extérieur, et contourner `addLine`. C'est la copie défensive du module 1, appliquée **à l'entrée** cette fois.
2. **`List.of()` est une liste non modifiable.** Le premier constructeur passe `List.of()`. Sans copie, la commande garderait cette liste-là, et le premier `addLine` lèverait une `UnsupportedOperationException`. En la copiant dans une `ArrayList`, on obtient une liste vide **modifiable**, qui appartient à la commande.

L'attribut `lines` reste `final`, mais il reçoit sa valeur **dans le constructeur** au lieu de l'avoir à sa déclaration.

### Reconstituer ne veut pas dire « rejouer l'histoire »

Une commande **payée**, avec deux lignes, existe en base. Pour la reconstituer, on ne peut pas créer une commande neuve, appeler deux fois `addLine`, puis `pay()` : si on fixait d'abord le statut à « payée », le premier `addLine` serait refusé.

**Le constructeur de reconstitution ne rejoue pas les actions** qui ont mené à cet état. Il **reçoit l'état final**, tel qu'il a été rangé. On distingue donc deux sortes de règles :

| Règle | Exemple | S'applique à la reconstitution ? |
|---|---|---|
| **Les invariants** : ce qui doit **toujours** être vrai | un id, une date et un statut non `null` | ✅ oui : `requireNonNull` dans le constructeur |
| **Les transitions** : ce qu'on a le droit de **faire** | pas d'ajout de ligne après le paiement | ❌ non : elles ont déjà été vérifiées, au moment où les actions ont eu lieu |

## 3. Les transactions : tout ou rien

### Le problème

Ranger une commande, c'est **plusieurs** instructions SQL : enregistrer la commande, effacer ses anciennes lignes, puis insérer les nouvelles. Que se passe-t-il si la troisième échoue, par exemple parce qu'une ligne cite un produit inexistant ?

Sans précaution, **les deux premières ont déjà été appliquées** : les anciennes lignes sont effacées pour de bon, et les nouvelles n'existent pas. La commande a perdu son contenu.

### L'idée

🍳 Pense à un **virement bancaire** : débiter un compte, puis créditer l'autre. Si la banque plante entre les deux, l'argent ne doit **pas** disparaître. Soit les deux opérations ont lieu, soit **aucune**.

⚙️ Une **transaction** regroupe plusieurs instructions en **un seul bloc indivisible**. À la fin, on **valide** tout (*commit*), ou on **annule** tout (*rollback*). C'est la base qui le garantit : même si le programme plante au milieu, rien n'est appliqué à moitié.

On résume souvent les garanties d'une transaction par **ACID** :

| Lettre | Garantie | En clair |
|---|---|---|
| **A**tomicité | tout ou rien | le virement a lieu entièrement, ou pas du tout |
| **C**ohérence | les contraintes restent respectées | aucune ligne ne cite un produit qui n'existe pas |
| **I**solation | les transactions en cours ne se voient pas entre elles | personne ne voit le compte débité mais pas encore crédité |
| **D**urabilité | ce qui est validé est gardé | même si le serveur redémarre juste après le *commit* |

### En SQL

Tu peux essayer dans psql :

```sql
BEGIN;                                     -- début de la transaction
DELETE FROM order_lines WHERE order_id = '…';
INSERT INTO order_lines …;                 -- imaginons que celle-ci échoue
ROLLBACK;                                  -- tout est annulé : les lignes effacées sont revenues
```

`COMMIT;` à la place de `ROLLBACK;` aurait tout validé.

### En JDBC

**Par défaut, JDBC est en mode *autocommit*** : chaque instruction est sa propre petite transaction, validée immédiatement. C'est pour ça que tes requêtes des étapes précédentes étaient enregistrées sans `commit`.

Pour regrouper plusieurs instructions, on **désactive l'autocommit**, puis on valide ou on annule soi-même :

```java
public void save(Order order) {
    Objects.requireNonNull(order, "order est obligatoire");

    try (Connection connection = connections.open()) {
        connection.setAutoCommit(false);            // 1. début de la transaction
        try {
            upsertOrder(connection, order);         // 2. toutes les instructions…
            replaceLines(connection, order);        //    … sur LA MÊME connexion
            connection.commit();                    // 3. tout s'est bien passé : on valide
        } catch (SQLException e) {
            connection.rollback();                  // 4. un problème : on annule TOUT
            throw e;                                //    puis on relance l'erreur…
        }
    } catch (SQLException e) {                      // … que le catch extérieur traduit, comme d'habitude
        throw new StorageException("Impossible d'enregistrer la commande " + order.getId(), e);
    }
}
```

**Les points à retenir :**
- **Toutes les instructions d'une transaction passent par la même connexion.** C'est pour ça que `upsertOrder` et `replaceLines` **reçoivent la connexion** en paramètre, au lieu d'en ouvrir une. Une méthode qui ouvrirait sa propre connexion travaillerait **en dehors** de la transaction.
- **Le `catch` intérieur annule, puis relance** l'exception avec `throw e`. Le `catch` extérieur la traduit ensuite en exception maison, avec sa cause. Ce sont deux rôles différents : l'un protège les données, l'autre parle au reste du programme.
- **Une connexion fermée sans `commit` est annulée.** Si une autre exception survient (une `NullPointerException`, par exemple), elle traverse le `catch` intérieur, qui n'attrape que les `SQLException`. Le `try-with-resources` ferme alors la connexion, et PostgreSQL annule la transaction restée ouverte. Rien n'est jamais validé par accident.
- **Oublier le `commit`**, c'est donc perdre **tout** ce qu'on a écrit, sans aucune erreur.

## 4. Ranger l'agrégat : la racine, puis on remplace le contenu

### La stratégie

1. **La racine** : un *upsert*, comme à l'étape 5.
2. **Le contenu** : on **efface toutes les anciennes lignes**, puis on **insère toutes les lignes actuelles**.

Effacer puis réinsérer peut sembler brutal, mais c'est la bonne approche pour un agrégat dont les éléments sont des **valeurs** : elles n'ont pas d'identité propre, il n'y a donc rien à « mettre à jour ». Et grâce à la transaction, personne ne verra jamais la commande dans son état intermédiaire, vidée de ses lignes.

### La position dans la liste devient le numéro de ligne

En Java, l'ordre des lignes est **leur place dans la liste**. En base, une table n'a pas d'ordre : on le range dans une colonne, `line_number`. Les positions d'une liste commencent à 0, alors qu'un numéro de ligne commence à 1 : d'où le `i + 1`.

| Liste Java | Position | `line_number` en base |
|---|---|---|
| 1re ligne | `0` | `1` |
| 2e ligne | `1` | `2` |
| 3e ligne | `2` | `3` |

À la lecture, `ORDER BY line_number` reconstitue la liste dans le bon ordre.

### Le *batch* : préparer une fois, envoyer tout d'un coup

Pour insérer plusieurs lignes, on prépare **une seule** requête, qu'on remplit **plusieurs fois**. C'est ce que tu avais découvert à l'étape 4 en réutilisant un `PreparedStatement`. Avec `addBatch()`, on **empile** chaque jeu de valeurs, puis `executeBatch()` les envoie **en un seul aller-retour** avec la base.

```java
private void replaceLines(Connection connection, Order order) throws SQLException {
    try (PreparedStatement delete = connection.prepareStatement("DELETE FROM order_lines WHERE order_id = ?")) {
        delete.setObject(1, order.getId());
        delete.executeUpdate();                                    // 1. effacer les anciennes lignes
    }

    String sql = """
            INSERT INTO order_lines (order_id, line_number, product_id, quantity, unit_price)
            VALUES (?, ?, ?, ?, ?)
            """;
    try (PreparedStatement insert = connection.prepareStatement(sql)) {
        List<OrderLine> lines = order.getLines();
        for (int i = 0; i < lines.size(); i++) {
            OrderLine line = lines.get(i);
            insert.setObject(1, order.getId());
            insert.setInt(2, i + 1);                               // la position → le numéro de ligne
            insert.setObject(3, line.product().getId());           // seul l'id du produit est rangé
            insert.setInt(4, line.quantity());
            insert.setDouble(5, line.unitPrice());
            insert.addBatch();                                     // 2. empiler cette ligne…
        }
        insert.executeBatch();                                     // 3. … et tout envoyer d'un coup
    }
}
```

Avec une commande vide, la boucle ne tourne pas, et `executeBatch()` n'envoie rien.

## 5. Relire l'agrégat : deux requêtes, sur la même connexion

1. **La racine** : un `SELECT` sur `orders`.
2. **Son contenu** : un `SELECT` sur `order_lines`, avec un **`JOIN`** sur `products`. Une ligne de commande contient un `Product` complet en Java, alors que la base ne range que son `id` : la jointure ramène son nom, et permet de **reconstituer le produit** dans la même requête.

```java
private Order toOrder(Connection connection, ResultSet rows) throws SQLException {
    UUID id = rows.getObject("id", UUID.class);
    LocalDate date = rows.getObject("order_date", LocalDate.class);
    OrderStatus status = OrderStatus.valueOf(rows.getString("status"));
    List<OrderLine> lines = findLines(connection, id);             // la 2e requête, sur la même connexion
    return new Order(id, date, status, lines);                     // le constructeur de reconstitution
}

private List<OrderLine> findLines(Connection connection, UUID orderId) throws SQLException {
    String sql = """
            SELECT p.id AS product_id, p.name AS product_name, l.quantity, l.unit_price
            FROM order_lines l
            JOIN products p ON p.id = l.product_id
            WHERE l.order_id = ?
            ORDER BY l.line_number
            """;
    try (PreparedStatement statement = connection.prepareStatement(sql)) {
        statement.setObject(1, orderId);
        try (ResultSet rows = statement.executeQuery()) {
            List<OrderLine> lines = new ArrayList<>();
            while (rows.next()) {
                Product product = new Product(rows.getObject("product_id", UUID.class), rows.getString("product_name"));
                lines.add(new OrderLine(product, rows.getInt("quantity"), rows.getDouble("unit_price")));
            }
            return lines;
        }
    }
}
```

**`AS product_id`, `AS product_name`** : deux tables ont une colonne `id`, et on pourrait aussi en avoir deux qui s'appellent `name`. Un alias donne à chaque colonne du résultat un nom **unique et explicite**, qu'on lit ensuite avec `rows.getString("product_name")`.

**On ne relit pas le produit avec `JdbcProductRepository.findById`.** Ce serait une requête de plus **par ligne de commande**. La jointure ramène tout en une seule requête.

### Une liste d'objets lue en base : toujours le même motif

En base, une colonne ne contient qu'**une** valeur, jamais une liste. Une liste d'objets vient donc toujours de **plusieurs lignes** d'un résultat, et se reconstitue toujours de la même façon :

```java
List<OrderLine> lines = new ArrayList<>();      // 1. une liste vide
while (rows.next()) {                           // 2. une itération par ligne du résultat
    lines.add(/* l'objet construit à partir de cette ligne */);
}
return lines;                                   // 3. vide s'il n'y avait aucune ligne
```

C'est exactement le `findAll` de l'étape 5. La seule différence est **la requête** qui fournit les lignes :

| Méthode | Les lignes qu'elle lit | Ce qu'elle renvoie |
|---|---|---|
| `findAll` (étape 5) | toutes les lignes de `exercises` | `List<Exercise>` |
| `findLines(connection, orderId)` | les lignes de `order_lines` **d'une commande**, avec leur produit | `List<OrderLine>` |
| `findSets(connection, sessionId)` (Forge) | les lignes de `set_entries` **d'une séance**, avec leur exercice | `List<SetEntry>` |

Et voici comment les morceaux s'emboîtent pour relire **un** agrégat :

```
findById(id)
  └─ 1re requête : la ligne de la commande (orders)
       └─ toOrder(connection, rows)
            ├─ lit l'id, la date et le statut
            ├─ findLines(connection, id)            ← 2e requête : ses lignes
            │    └─ while (rows.next()) → une OrderLine par ligne → List<OrderLine>
            └─ new Order(id, date, status, lines)    ← le constructeur de reconstitution
```

Quand un élément de la liste contient lui-même un objet (une `OrderLine` contient un `Product`), on reconstitue d'abord cet objet **à partir des colonnes de la jointure**, puis l'élément qui le contient.

## 6. `findAll` et le problème N+1

```java
public List<Order> findAll() {
    String sql = """
            SELECT id, order_date, status
            FROM orders
            ORDER BY order_date DESC, id
            """;
    try (Connection connection = connections.open();
         PreparedStatement statement = connection.prepareStatement(sql);
         ResultSet rows = statement.executeQuery()) {
        List<Order> orders = new ArrayList<>();
        while (rows.next()) {
            orders.add(toOrder(connection, rows));                 // ⚠️ une requête de plus par commande
        }
        return orders;
    } catch (SQLException e) {
        throw new StorageException("Impossible de lire les commandes", e);
    }
}
```

- **`ORDER BY order_date DESC, id`** : la plus récente en premier. Le second critère, `id`, départage deux commandes du même jour : sans lui, leur ordre ne serait pas garanti.
- **Combien de requêtes ?** Une pour la liste des commandes, puis **une par commande** pour ses lignes. Pour N commandes : **N + 1 requêtes**. C'est le fameux **problème N+1**. Avec 3 commandes, c'est invisible. Avec 10 000, l'application s'écroule.
- **Pourquoi l'accepter pour l'instant ?** Parce que c'est la version la plus simple à écrire et à comprendre, et que Forge n'a qu'une poignée de séances. Le module 7 lui est consacré : le mesurer, puis le corriger, par exemple en chargeant **toutes** les lignes en une seule requête, puis en les répartissant par commande en Java.

## 7. `double` en Java, `numeric` en base

Dans le modèle, les prix (et, dans Forge, les charges et les RPE) sont des `double`. En base, ce sont des `numeric` exacts. On les écrit avec `setDouble` et on les relit avec `getDouble`.

⚠️ **La base arrondit, sans prévenir.** Une colonne `numeric(8,2)` ne garde que 2 décimales : un prix de `1.555` est rangé, puis relu, en `1.56`. Le modèle Java accepte donc plus de précision que la base n'en conserve. Pour Forge, c'est sans conséquence (personne ne charge 80,125 kg). Mais retiens-le : le jour où la précision compte, comme pour de l'argent, on passe le modèle en `BigDecimal`.

## 8. Tester un agrégat et sa transaction

Les tests suivent les mêmes principes qu'à l'étape 5. Deux points sont propres à un agrégat :

**1. Ranger d'abord ce qui est référencé.** Une ligne de commande cite un produit par sa clé étrangère : le produit doit **exister en base** avant la commande. Le `@BeforeEach` vide les tables, **puis** range les produits dont les tests ont besoin, avec `JdbcProductRepository`.

**2. Prouver le « tout ou rien ».** Le test le plus important d'une transaction provoque un échec **au milieu** de l'enregistrement, puis vérifie que **rien n'a changé** :

```java
@Test
void rollsBackWholeSaveWhenALineFails() {
    Order order = new Order(LocalDate.now());
    order.addLine(new OrderLine(pen, 1, 1.50));
    repository.save(order);                                        // version 1 : 1 ligne, bien enregistrée

    order.addLine(new OrderLine(new Product("Gomme jamais rangée"), 1, 0.80));   // un produit absent de la base
    assertThrows(StorageException.class, () -> repository.save(order));         // la clé étrangère refuse

    assertEquals(1, repository.findById(order.getId()).orElseThrow().getLines().size());   // toujours la version 1
}
```

Le second `save` a **effacé** l'ancienne ligne, puis échoué en insérant la nouvelle. Grâce au *rollback*, l'effacement est annulé : la commande a toujours sa ligne d'origine. **Sans transaction, ce test échoue** avec `expected: <1> but was: <0>` : la ligne d'origine a été effacée pour de bon.

## 9. Ce que ça annonce : Spring et JPA

Tu viens d'écrire à la main ce que Spring fera pour toi aux modules 4 et 5 :
- **`@Transactional`**, une simple annotation sur une méthode, remplace tout le motif `setAutoCommit(false)` / `commit()` / `rollback()`,
- **JPA** range et relit un agrégat entier, avec ses éléments, à partir de quelques annotations,
- **et le problème N+1** est le piège le plus célèbre de JPA. Tu sauras le reconnaître, puisque tu l'auras écrit toi-même.
