# Cours, module 4, étape 2 : l'agrégat séance et les transactions

> Ranger une séance **avec ses séries** en base. Au programme : la différence entre une entité et une valeur, le mapping d'une liste ordonnée, ce qu'Hibernate charge (ou pas), quand il écrit, et pourquoi tout ça se passe dans une transaction.
> TP associé : [tp.md](tp.md) · Sommaire du module : [README.md](../README.md)

Les exemples portent sur la **boutique** : une commande (`Order`), ses lignes (`OrderLine`) et les produits qu'elles désignent (`Product`). Le code et les messages cités ont été exécutés avec Spring Boot 4.1.2, Hibernate 7.4.13 et PostgreSQL 18.

## 1. Le problème : une séance, deux tables

En mémoire, une séance est **un objet qui contient une liste** :

```
WorkoutSession (id = aaaa…, 2026-11-23, PUSH, IN_PROGRESS)
└── sets = [ SetEntry(Développé couché, 8 reps, 80.0 kg, RPE 7.0),
             SetEntry(Développé couché, 6 reps, 85.0 kg, RPE 8.0) ]
```

En base, c'est **une ligne dans une table, et N lignes dans une autre** :

`workout_sessions`

| id | session_date | session_type | status |
|---|---|---|---|
| aaaa… | 2026-11-23 | PUSH | IN_PROGRESS |

`set_entries`

| session_id | set_number | exercise_id | reps | weight_kg | rpe |
|---|---|---|---|---|---|
| aaaa… | 1 | 1111… | 8 | 80.00 | 7.0 |
| aaaa… | 2 | 1111… | 6 | 85.00 | 8.0 |

Avec JDBC, il faudrait écrire les deux `INSERT`, numéroter les séries (`set_number` = position + 1), tout faire dans une transaction, puis tout reconstruire à la lecture. Avec JPA, **tu décris la correspondance une fois**, et Hibernate écrit ce code à ta place.

## 2. L'agrégat : un tout qu'on range d'un bloc

🍳 Une **ligne de commande** n'a pas de sens toute seule : « 2 claviers », oui, mais pour quelle commande ? On ne la range jamais à part. Et quand le client ajoute une ligne, c'est **la commande** qui vérifie les règles : on n'ajoute rien à une commande déjà payée.

⚙️ Un groupe d'objets qu'on traite comme un seul s'appelle un **agrégat**. L'objet par lequel on passe toujours s'appelle sa **racine**.

| Règle | Dans la boutique | Dans Forge |
|---|---|---|
| On ne touche aux objets internes **qu'à travers la racine** | `order.addLine(…)` | `session.addSet(…)`, `session.finish()` |
| **Un repository par agrégat**, pour la racine seulement | `OrderRepository`, pas d'`OrderLineRepository` | `SessionRepository`, pas de `SetEntryRepository` |
| L'agrégat est **chargé et enregistré en entier** | `save(order)` range la commande et ses lignes | `save(session)` range la séance et ses séries |
| Entre deux agrégats, on se **référence** | une ligne pointe vers un `Product` | une série pointe vers un `Exercise` |

**Pourquoi `Exercise` est un agrégat à part** : un exercice existe sans aucune séance, il a son propre repository, et le renommer ne touche à aucune séance.

C'est ce que ton code faisait déjà depuis le module 1 : `addSet` refuse une série sur une séance terminée, et `getSets()` renvoie une copie. Cette étape **range cet agrégat tel quel**, sans le casser.

## 3. Entité ou valeur ?

🍳 Deux **billets de 20 €** sont interchangeables : seule leur valeur compte. Ta **carte d'identité**, elle, a un numéro : même si ton adresse change, c'est toujours la même carte.

| | Entité | Valeur |
|---|---|---|
| Identité | un identifiant, qui ne change jamais | aucune : elle est définie par ses valeurs |
| Durée de vie | la sienne | celle de son propriétaire |
| Égalité | même identifiant | mêmes valeurs (exactement ce que fait un `record`) |
| Annotation JPA | `@Entity` | **`@Embeddable`** |
| Boutique | `Product`, `Order` | `OrderLine` |
| Forge | `Exercise`, `WorkoutSession` | `SetEntry` |

**Le schéma le dit déjà** : la clé primaire de `set_entries` est `(session_id, set_number)`. Une série n'a pas d'identifiant à elle : on la désigne par sa séance et sa position. C'est une valeur.

**Un `record` peut être `@Embeddable`.** Une entité ne peut pas être un `record` (étape 1, section 3), mais une valeur, oui : Hibernate appelle le constructeur canonique à la lecture. Conséquence directe : **les validations de ton constructeur compact s'exécutent aussi quand Hibernate relit une série**.

## 4. Mapper la liste : `@ElementCollection`

Le schéma de la boutique :

```sql
CREATE TABLE orders (
    id         uuid PRIMARY KEY,
    order_date date NOT NULL,
    status     text NOT NULL CHECK (status IN ('OPEN', 'PAID'))
);

CREATE TABLE order_lines (
    order_id         uuid    NOT NULL REFERENCES orders (id) ON DELETE CASCADE,
    line_number      integer NOT NULL CHECK (line_number >= 1),
    product_id       uuid    NOT NULL REFERENCES products (id),
    quantity         integer NOT NULL CHECK (quantity >= 1),
    discount_percent numeric(5,2) NOT NULL,
    PRIMARY KEY (order_id, line_number)
);
```

### La valeur : `OrderLine`

```java
@Embeddable                                         // une valeur, rangée dans la table de son propriétaire
public record OrderLine(
        @ManyToOne                                  // plusieurs lignes → un même produit
        @JoinColumn(name = "product_id")            // la colonne de clé étrangère
        Product product,
        int quantity,
        @Column(columnDefinition = "numeric(5,2)")  // le vrai type de la colonne (voir plus bas)
        double discountPercent
) {

    public OrderLine {                              // les validations ne changent pas
        if (product == null) {
            throw new IllegalArgumentException("le produit est obligatoire");
        }
        if (quantity < 1) {
            throw new IllegalArgumentException("la quantité doit être supérieure ou égale à 1 : " + quantity);
        }
    }
}
```

### La racine : `Order`

```java
@Entity
@Table(name = "orders")                             // ORDER est un mot réservé du SQL : la table s'appelle orders
public class Order {

    @Id
    private UUID id;

    @Column(name = "order_date")                    // le nom de la colonne diffère : @Column est obligatoire
    private LocalDate date;

    @Enumerated(EnumType.STRING)
    private OrderStatus status;

    @ElementCollection                              // une collection de VALEURS
    @CollectionTable(name = "order_lines",          // leur table…
            joinColumns = @JoinColumn(name = "order_id"))   // … et la colonne qui pointe vers la commande
    @OrderColumn(name = "line_number")              // la position dans la liste est rangée dans cette colonne
    @ListIndexBase(1)                               // … en commençant à 1, pas à 0
    private List<OrderLine> lines = new ArrayList<>();

    protected Order() {                             // réservé à Hibernate (étape 1)
    }

    public Order(LocalDate date) {
        this.id = UUID.randomUUID();
        this.date = date;
        this.status = OrderStatus.OPEN;
    }

    public void addLine(OrderLine line) {
        if (status == OrderStatus.PAID) {
            throw new IllegalStateException("La commande est payée, impossible d'ajouter une ligne");
        }
        lines.add(line);
    }

    public List<OrderLine> getLines() {
        return List.copyOf(lines);                  // l'extérieur ne peut pas contourner addLine
    }
}
```

| Annotation | Ce qu'elle dit à Hibernate |
|---|---|
| `@ElementCollection` | cet attribut est une collection de valeurs (`@Embeddable`), pas d'entités |
| `@CollectionTable(name, joinColumns)` | la table des valeurs, et la colonne qui pointe vers le propriétaire |
| `@OrderColumn(name)` | une `List` garde son ordre : la position de chaque élément est rangée dans cette colonne |
| `@ListIndexBase(1)` | la première position vaut 1 en base. C'est une annotation **d'Hibernate** (`org.hibernate.annotations`), le seul import hors de JPA |

### De la liste aux lignes

| En Java : `lines.get(i)` | `i` | En base : `line_number` |
|---|---|---|
| 2 × Clavier | 0 | 1 |
| 1 × Souris | 1 | 2 |

**Sans `@ListIndexBase(1)`**, Hibernate range la position Java telle quelle, à partir de 0. Ton `CHECK (set_number >= 1)` refuse la première série :

```
ERROR: new row for relation "set_entries" violates check constraint "set_entries_set_number_check"
Détail : Failing row contains (3bcd63e4-…, 0, d8746462-…, 8, 90.00, 6.0).
```

Le `0`, en deuxième position, est le `set_number`. Ton schéma t'a protégé.

**Sans `@OrderColumn`**, mais avec `@ListIndexBase`, Hibernate invente une colonne de position, et `validate` la cherche en vain :

```
Schema validation: missing column [sets_order] in table [set_entries]
```

### L'attribut de la liste

- **Initialisé avec `new ArrayList<>()`** : pour les objets créés par ton code.
- **Pas `final`** : à la lecture, Hibernate y place **sa propre liste** (une `PersistentList`, section 5).
  - ⚠️ **Avec `final`, ça marche quand même sur Java 25**, et c'est un piège : Hibernate force l'attribut par réflexion, en ignorant le `final`.
  - La spécification JPA l'interdit pourtant : aucun attribut persistant d'une entité ne doit être `final`.
  - Et Java est en train de fermer cette porte. Depuis Java 26 ([JEP 500](https://openjdk.org/jeps/500)), modifier un `final` par réflexion affiche un avertissement, et une version future lèvera une exception.
- **Déclaré `List`, jamais `ArrayList`** : sinon, Hibernate ne pourrait pas y mettre la sienne.
- **`getLines()` renvoie une copie** : l'encapsulation reste entière.

### Les noms de colonnes

Spring traduit `date` en `date`, pas en `session_date`. Sans `@Column`, `validate` bloque le démarrage :

```
Schema validation: missing column [date] in table [workout_sessions]
```

### Les types de colonnes : `double` et `numeric`

Pour un `double`, Hibernate attend une colonne `float(53)`, un nombre à virgule **approché**. Ta colonne `numeric(6,2)` est un décimal **exact**. Sans précision, `validate` refuse :

```
Schema validation: wrong column type encountered in column [weight_kg] in table [set_entries];
found [numeric (Types#NUMERIC)], but expecting [float(53) (Types#FLOAT)]
```

| Solution | Quand l'utiliser |
|---|---|
| `@Column(columnDefinition = "numeric(5,2)")` sur un `double` : tu donnes à Hibernate le vrai type de la colonne | des mesures arrondies à quelques décimales : une remise, une charge, un RPE |
| `BigDecimal`, avec `@Column(precision = 8, scale = 2)` | **l'argent** : jamais de `double` pour des euros, car `0.1 + 0.2` y vaut `0.30000000000000004` |

### `@ManyToOne` dans une valeur

- La ligne pointe vers une **entité qui existe déjà** : le produit a son propre repository, comme `Exercise`.
- **Pas de cascade** : enregistrer une commande ne crée jamais de produit.
- Par défaut, la colonne s'appellerait déjà `product_id` (le nom de l'attribut, `_`, puis la clé primaire de `Product`). `@JoinColumn` le rend explicite.
- Un `@ManyToOne` est chargé **tout de suite** (section 5). Dans le SQL, tu verras donc un `left join exercises` à chaque lecture des séries.

**Sans `@Embeddable`**, Hibernate ne sait pas ranger un `SetEntry` dans une colonne, et l'application ne démarre pas :

```
org.hibernate.type.descriptor.java.spi.JdbcTypeRecommendationException:
Could not determine recommended JdbcType for Java type 'com.maxime.forge.workout.SetEntry'
```

### `@ElementCollection` ou `@OneToMany` ?

| | `@ElementCollection` | `@OneToMany` |
|---|---|---|
| Les enfants sont | des **valeurs** (`@Embeddable`) | des **entités** (`@Entity`, avec leur `@Id`) |
| Leur clé primaire | (id du parent, position) | leur propre identifiant |
| On peut les désigner d'ailleurs | non | oui |
| Exemple | les lignes d'une commande, les séries d'une séance | les avis d'un produit : chacun a un auteur, une date, et peut être modéré à part |

Pour une liste qu'on remplit par la fin, comme les séries d'une séance, `@ElementCollection` est idéal : ajouter une série coûte **un seul `INSERT`**. Retirer un élément au milieu oblige en revanche Hibernate à renuméroter tous les suivants.

## 5. Le chargement paresseux (*lazy loading*)

🍳 Hibernate te livre la séance, mais **les séries arrivent dans un carton fermé**. Il ne l'ouvre que si tu y touches, et **seulement tant que le livreur est là**. Si tu ouvres le carton après son départ, c'est l'exception.

⚙️ Le livreur, c'est la **session Hibernate**. Le carton, c'est la `PersistentList` : une liste qui fait un `SELECT` au premier accès.

| Relation | Par défaut |
|---|---|
| `@ManyToOne`, `@OneToOne` | **chargée tout de suite** (*EAGER*) |
| `@OneToMany`, `@ManyToMany`, `@ElementCollection` | **chargée au premier accès** (*LAZY*) |

Dans le SQL, `findById` ne lit que `workout_sessions`. Les séries viennent plus tard, par une seconde requête, au premier appel de `getSets()`.

**Sans transaction autour**, chaque appel au repository ouvre une session, puis la referme aussitôt. `findById` renvoie donc une séance **détachée**, et le premier `getSets()` échoue :

```
org.hibernate.LazyInitializationException: Cannot lazily initialize collection of role
'com.maxime.forge.workout.WorkoutSession.sets' with key '683b2ff9-…' (no session)
    at org.hibernate.collection.spi.PersistentList.isEmpty(PersistentList.java:155)
    at java.base/java.util.List.copyOf(List.java:1191)
    at com.maxime.forge.workout.WorkoutSession.getSets(WorkoutSession.java:81)
    at com.maxime.forge.workout.WorkoutService.findBestOneRepMax(WorkoutService.java:77)
    at com.maxime.forge.workout.WorkoutService.logSet(WorkoutService.java:46)
```

| Morceau du message | Sens |
|---|---|
| `collection of role '…WorkoutSession.sets'` | quel carton : l'attribut `sets` de `WorkoutSession` |
| `with key '683b2ff9-…'` | de quelle séance |
| `(no session)` | le livreur est parti |
| `List.copyOf` ← `getSets` | la ligne de ton code qui a ouvert le carton |

**Les fausses solutions, à ne pas utiliser :**

| Fausse solution | Le problème |
|---|---|
| `@ElementCollection(fetch = FetchType.EAGER)` | charge toutes les séries à chaque lecture d'une séance, même quand tu n'en as pas besoin |
| `hibernate.enable_lazy_load_no_trans=true` | ouvre une nouvelle connexion à chaque carton : lent, et hors de toute transaction |

**La vraie solution** : faire tout le travail dans une transaction (section 7). Pour charger à l'avance ce dont on a besoin, il existe des requêtes dédiées : ce sera l'étape 3.

## 6. Le contexte de persistance

🍳 Quand Hibernate te confie un objet, **il le prend en photo**. À la fin du travail, il compare chaque objet à sa photo, et **n'écrit en base que ce qui a changé**. Tu n'as rien à lui signaler.

⚙️ Le **contexte de persistance** est l'ensemble des entités suivies par la session Hibernate en cours. Avec Spring, il y en a **un par transaction**. Il joue trois rôles :

| Rôle | Ce qu'il fait | Où tu le vois dans Forge |
|---|---|---|
| **Cache de premier niveau** | un même identifiant donne le même objet, avec un seul `SELECT` par transaction | relire une séance déjà chargée ne coûte rien |
| **Détection des modifications** (*dirty checking*) | compare chaque entité à sa photo, et génère les `UPDATE` et `INSERT` nécessaires | `finishSession` : `session.finish()` suffit à produire l'`UPDATE` |
| **Écriture différée** (*flush*) | le SQL ne part qu'au *flush* : avant le `COMMIT`, avant une requête qui en dépend, ou sur `entityManager.flush()` | dans le test de rollback, l'`INSERT` n'a même jamais été envoyé |

### Les trois états d'une entité

| État | Sens | Exemple |
|---|---|---|
| **Nouvelle** (*transient*) | créée avec `new`, inconnue d'Hibernate | `new WorkoutSession(date, type)` |
| **Gérée** (*managed*) | suivie par le contexte : chaque modification sera écrite | ce que renvoient `findById` et `save`, **dans une transaction** |
| **Détachée** (*detached*) | le contexte est fermé, plus rien n'est suivi | la séance une fois la transaction terminée |

### Et `save`, alors ?

Sur une entité **déjà gérée**, `save` (donc `merge`) ne fait rien : l'objet est déjà suivi, et ses modifications partiront au `COMMIT`. Dans `logSet`, `sessionRepository.save(session)` ne génère **aucun SQL**.

**On le garde quand même** :
- **le contrat de `SessionRepository` ne promet pas le dirty checking.** Un repository JDBC, comme celui du parcours approfondi, a besoin de cet appel,
- **ton service ne dépend pas d'un détail d'Hibernate**, et il se lit sans connaître JPA : « j'ajoute une série, j'enregistre la séance ».

Note aussi qu'Hibernate met à jour **toutes les colonnes**, pas seulement celle qui a changé :

```
update workout_sessions set session_date=?,status=?,session_type=? where id=?
```

## 7. Les transactions et `@Transactional`

🍳 Un **virement bancaire** : débiter le compte A, puis créditer le compte B. Si une panne survient entre les deux, l'argent ne doit pas disparaître. **Soit les deux, soit aucun.**

⚙️ En SQL, une transaction s'écrit ainsi :

```sql
BEGIN;
INSERT INTO orders (id, order_date, status) VALUES ('7a1c…', '2026-11-23', 'OPEN');
INSERT INTO order_lines (order_id, line_number, product_id, quantity, discount_percent)
VALUES ('7a1c…', 1, '3f9e…', 2, 0);
COMMIT;          -- tout est validé d'un coup
-- ou ROLLBACK;  -- tout est annulé
```

Sans transaction explicite, PostgreSQL valide **chaque requête seule** (*autocommit*).

### `@Transactional`

```java
import org.springframework.transaction.annotation.Transactional;   // ⚠️ celui de Spring

@Service
@Transactional                                      // chaque méthode publique devient une transaction
public class OrderService {

    public void addLine(UUID orderId, UUID productId, int quantity) {
        Order order = orderRepository.findById(orderId)                // BEGIN, puis SELECT
                .orElseThrow(() -> new IllegalArgumentException("Commande introuvable : " + orderId));
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException("Produit introuvable : " + productId));

        order.addLine(new OrderLine(product, quantity, 0));            // en mémoire seulement
        orderRepository.save(order);

        confirmationMailer.lineAdded(order);        // une RuntimeException ici → ROLLBACK : la ligne n'existe pas
    }                                               // sinon : flush (INSERT), puis COMMIT
}
```

### Comment ça marche : le proxy

🍳 Tu appelles le service, mais c'est un **standardiste** qui décroche. Il ouvre la transaction, te passe le vrai service, puis, quand tu raccroches, il valide ou il annule.

⚙️ Au démarrage, Spring enveloppe le bean dans un **proxy** : un objet qui a les mêmes méthodes, et qui ajoute la transaction autour de chaque appel. C'est le proxy qui est injecté partout.

```
DemoScenario ──► [ proxy de WorkoutService ] ──► WorkoutService.logSet(…)
                   BEGIN                            findById, addSet, save…
                   COMMIT ou ROLLBACK  ◄─────────── retour normal, ou exception
```

### Les règles du COMMIT et du ROLLBACK

| Ce qui se passe | Résultat |
|---|---|
| La méthode se termine normalement | **COMMIT** |
| Elle lève une `RuntimeException` (`IllegalArgumentException`, `IllegalStateException`…) | **ROLLBACK** |
| Elle lève une exception vérifiée (`IOException`…) | ⚠️ **COMMIT**, sauf avec `@Transactional(rollbackFor = Exception.class)` |
| L'exception est attrapée **dans** la méthode | **COMMIT** : le proxy ne l'a jamais vue |

### Les pièges

| Piège | Ce qui se passe |
|---|---|
| **L'appel interne** : une méthode appelle `this.autreMethode()` | l'appel ne passe pas par le proxy, et le `@Transactional` de `autreMethode` est ignoré |
| Une méthode **`private`** | le proxy ne peut pas l'intercepter |
| **Le mauvais import** : `jakarta.transaction.Transactional` | Spring l'accepte, mais sans options comme `readOnly`. IntelliJ propose les deux : prends `org.springframework.transaction.annotation` |
| **Un test `@Transactional`** | la session reste ouverte pendant tout le test, et cache l'oubli dans le service (section 9) |

**`@Transactional(readOnly = true)`**, sur une méthode de lecture : Hibernate ne prend pas de photos, donc ne cherche pas de modifications. C'est plus rapide, et l'intention est claire. L'annotation d'une méthode remplace celle de la classe.

### Où la placer

**Sur le service** : une méthode du service, c'est un cas d'utilisation, donc une unité de travail. « Noter une série » doit réussir ou échouer en entier.

- **Pas sur le repository** : les méthodes de Spring Data sont **déjà** transactionnelles, chacune dans sa propre transaction. C'est pour ça que l'étape 1 fonctionnait sans `@Transactional`. Mais `logSet` appelle le repository quatre fois : sans transaction autour, cela ferait quatre transactions séparées, et un carton ouvert trop tard.
- **`ExerciseService` peut s'en passer pour l'instant** : chacune de ses méthodes ne fait qu'un seul appel au repository.
- **Au module 5**, avec une API web, Spring Boot garde la session ouverte pendant toute la requête HTTP (`spring.jpa.open-in-view`, activé par défaut, avec un avertissement au démarrage). Comme un test `@Transactional`, cela cache les erreurs de chargement : on le désactivera.

## 8. Ce qu'Hibernate envoie maintenant

Un appel à `logSet`, avec deux séances en base (sortie réelle de la démo, avec le profil `demo`) :

```
select … from workout_sessions ws1_0 where ws1_0.id=?                ← findById(sessionId)
select … from exercises e1_0 where e1_0.id=?                          ← findById(exerciseId)
select … from workout_sessions ws1_0                                  ← findAll() : toutes les séances
select s1_0.session_id,s1_0.set_number,e1_0.id,e1_0.muscle_group,e1_0.name,s1_0.reps,s1_0.weight_kg,s1_0.rpe
  from set_entries s1_0 left join exercises e1_0 on e1_0.id=s1_0.exercise_id
  where s1_0.session_id=?                                             ← les séries de la séance 1 (carton ouvert)
select … (la même) where s1_0.session_id=?                            ← les séries de la séance 2
insert into set_entries (session_id,set_number,exercise_id,reps,weight_kg,rpe) values (?,?,?,?,?,?)   ← au COMMIT
```

| Méthode | Le SQL envoyé |
|---|---|
| `startSession` | un `select` (le `merge` vérifie que la séance n'existe pas), puis `insert into workout_sessions` |
| `logSet` | les lectures ci-dessus, puis **un seul** `insert into set_entries` |
| `finishSession` | un `select`, puis `update workout_sessions …`, produit par le dirty checking |

**Le problème N+1.** Pour trouver le meilleur 1RM, `findBestOneRepMax` lit **une** fois les séances, puis fait **une requête par séance** pour leurs séries : 1 + N requêtes. Au deuxième lancement de la démo, avec trois séances, cela fait déjà 12 lectures de séries pour 4 appels. Après un an d'entraînement, chaque série notée relirait plus de 150 séances. L'étape 3 calcule ce record directement en SQL.

## 9. Lire les tests de cette étape

Les tests sont écrits pour toi. Voici les techniques qu'ils utilisent, pour que tu puisses les lire.

| Classe | `@Transactional` ? | Pourquoi |
|---|---|---|
| `SessionRepositoryTest` | **oui** | chaque test s'exécute dans une transaction **annulée à la fin** : la base reste propre |
| `WorkoutServiceIntegrationTest` | **non** | chaque appel au service doit ouvrir **et valider** sa propre transaction, comme dans l'application |
| `WorkoutServiceRollbackTest` | **non** | idem, pour prouver que le service annule bien son travail |

### `flushAndClear()`

```java
private void flushAndClear() {
    entityManager.flush();     // envoie maintenant le SQL en attente
    entityManager.clear();     // vide le contexte de persistance
}
```

**Sans `clear()`, le test ne prouverait rien** : `findById` renverrait le même objet, sorti du cache de premier niveau, sans aucun `SELECT`. Le test passerait même avec un mapping faux.

### Pourquoi les tests du service ne sont pas `@Transactional`

Expérience faite : sans `@Transactional` sur `WorkoutService`, mais avec `@Transactional` sur le test, **aucune `LazyInitializationException`** n'apparaît, puisque la transaction du test garde la session ouverte. L'oubli passe inaperçu. Les tests échouent pour une autre raison, bien plus déroutante :

```
expected: <[8, 6]> but was: <[8]>
```

Le dernier `INSERT` attendait toujours son *flush*, et `JdbcClient` lit la base, pas la mémoire d'Hibernate.

### `@TestBean`

```java
@TestBean
private RecordNotifier recordNotifier;            // remplace le bean de l'application…

static RecordNotifier recordNotifier() {          // … par celui que renvoie la méthode statique du même nom
    return (exercise, estimatedOneRepMax) -> {
        throw new IllegalStateException("panne de notification");
    };
}
```

`RecordNotifier` n'a qu'une méthode, donc une lambda suffit à l'implémenter. Le test note une série, la notification du record échoue **après** l'ajout, et la base ne contient aucune série : `@Transactional` a tout annulé.
