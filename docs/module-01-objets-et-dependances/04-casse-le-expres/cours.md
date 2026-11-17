# Cours, module 1, étape 4 : le bilan, et écrire dans un fichier

> Ce que l'injection de dépendances apporte (et ce qu'elle n'apporte pas), puis le bonus : écrire dans un fichier.
> TP associé : [tp.md](tp.md) · Sommaire du module : [README.md](../README.md)

> À lire **après** avoir fait les expériences de l'étape 4 : la section 1 donne les conclusions.

## 1. Ce que l'injection de dépendances apporte (et ce qu'elle n'apporte pas)

### Elle apporte : changer d'implémentation en une seule ligne

🍳 On remplace le haut-parleur de la cuisine par un autre modèle sans toucher à une seule recette.

⚙️ Ajouter une nouvelle implémentation, c'est **ajouter** une classe et changer **une** ligne dans le point d'assemblage. Le code des services n'est pas modifié. C'est le principe **ouvert/fermé** : un code **ouvert à l'extension** (on ajoute des implémentations), mais **fermé à la modification** (on ne retouche pas ce qui marche). `git diff --stat` le prouve : le service n'apparaît pas dans la liste des fichiers modifiés.

### Elle apporte : des tests qui étaient impossibles

Avec un fake, on peut vérifier ce que le service **annonce**, ce qu'il **n'annonce pas**, et dans **quel ordre** il fait les choses. Par exemple, « une série refusée n'annonce aucun record » protège l'ordre `addSet` puis notification dans `logSet`.

### Elle n'apporte pas : un assemblage correct à coup sûr

🍳 Le gérant peut toujours se tromper et installer deux frigos.

⚙️ L'injection de dépendances **déplace** la responsabilité de l'assemblage vers le point d'assemblage, mais elle ne l'élimine pas. Si `Main` donne deux repositories différents aux deux services, le bug « Exercice introuvable » revient. C'est pour ça qu'on veut **un seul** point d'assemblage, le plus simple possible. Avec Spring, c'est le conteneur qui s'en charge, et il crée **une seule instance** de chaque bean par défaut.

### Les dépendances obligatoires : *fail fast* dans le constructeur

Une dépendance `null` passée au constructeur ne plante pas tout de suite. Elle plante **plus tard**, au premier usage (par exemple au premier record), loin de la cause. On la refuse donc **dès la construction** :

```java
public LoanService(BookRepository bookRepository, EmailSender emailSender) {
    this.bookRepository = Objects.requireNonNull(bookRepository, "bookRepository est obligatoire");
    this.emailSender = Objects.requireNonNull(emailSender, "emailSender est obligatoire");
}
```

`Objects.requireNonNull` **renvoie** la valeur reçue si elle n'est pas `null`. On peut donc vérifier et affecter en une seule ligne.

> 💡 Spring applique le même principe : s'il ne trouve pas une dépendance demandée par un constructeur, **l'application refuse de démarrer**, et le message indique quel type manque. L'erreur apparaît au démarrage, pas en pleine utilisation.

### Et ensuite : le module 2

Aujourd'hui, `InMemoryExerciseRepository` **perd tout** à l'arrêt du programme. Au module 2, on écrira une vraie base de données à la main, en JDBC : ce sera **une nouvelle implémentation** de `ExerciseRepository` et de `SessionRepository`. Grâce à l'étape 3, **les services ne changeront pas d'une ligne**.

## 2. Bonus : écrire dans un fichier

### L'idée

🍳 Un fichier, c'est un **cahier rangé sur une étagère** (le disque). Pour y écrire, il faut :
- connaître son **adresse** : le chemin,
- choisir entre **écrire à la suite** de ce qui existe déjà, ou **arracher toutes les pages** et recommencer,
- prévoir un **plan B**, parce que ça peut rater : étagère verrouillée, cahier introuvable, plus de place.

Contrairement à un `System.out.println`, ce qui est écrit **reste** après l'arrêt du programme. C'est la première trace de Forge qui survit à un redémarrage.

### L'adresse : `Path`

```java
Path file = Path.of("audit.log");                    // chemin relatif
Path other = Path.of("C:/Dev/logs/audit.log");       // chemin absolu
Path inFolder = folder.resolve("audit.log");         // "audit.log" à l'intérieur du dossier folder
```

Un chemin **relatif** part du **dossier depuis lequel le programme est lancé**. Depuis IntelliJ, ou depuis un terminal à la racine du projet, c'est la racine du projet.

### Écrire : `Files.writeString` et ses options

`Files.writeString(chemin, texte, options...)` écrit du texte en **UTF-8**, ce qui conserve les accents. Ce sont les **options** qui décident de ce qui arrive au contenu déjà présent :

| Options | 🍳 Image | Effet |
|---|---|---|
| *(aucune)* | arracher toutes les pages | crée le fichier ou **écrase tout son contenu**. ⚠️ C'est le piège classique : chaque écriture efface la précédente. |
| `CREATE, APPEND` | écrire à la suite | crée le fichier s'il n'existe pas, puis **ajoute à la fin** |
| `CREATE_NEW` | exiger un cahier neuf | échoue si le fichier existe déjà |

**Le retour à la ligne** n'est pas le même selon le système : `\r\n` sous Windows, `\n` ailleurs. `System.lineSeparator()` donne celui du système en cours.

### Le plan B obligatoire : les exceptions vérifiées

🍳 Certaines erreurs sont tellement prévisibles (disque plein, droits insuffisants, réseau coupé) que Java **oblige** à prévoir un plan B.

⚙️ Java distingue deux familles d'exceptions :

| Famille | Exemples | Obligation |
|---|---|---|
| **Non vérifiées** (*unchecked*, héritent de `RuntimeException`) | `IllegalArgumentException`, `IllegalStateException`, `NullPointerException` | aucune |
| **Vérifiées** (*checked*) | `IOException`, `SQLException` | les **attraper** (`try / catch`) ou les **déclarer** (`throws`), sinon le code ne compile pas |

⚠️ **Une implémentation ne peut pas déclarer plus d'exceptions vérifiées que son interface.** Si la méthode de l'interface ne déclare pas `throws IOException`, l'implémentation ne le peut pas non plus. On **emballe** alors l'exception vérifiée dans une exception non vérifiée, `UncheckedIOException`, **en gardant la cause** (`e`). La stack trace affichera ainsi la vraie raison de l'échec, dans une section `Caused by:`.

### L'exemple complet

```java
public class FileAuditLogger implements AuditLogger {

    private final Path file;

    public FileAuditLogger(Path file) {                  // le chemin est injecté (voir plus bas)
        this.file = Objects.requireNonNull(file, "file est obligatoire");
    }

    @Override
    public void log(String event) {
        String line = LocalDateTime.now() + " ; " + event + System.lineSeparator();
        try {
            Files.writeString(file, line, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            throw new UncheckedIOException("Écriture impossible dans " + file, e);   // on garde la cause
        }
    }
}
```

```java
// Dans Main, le point d'assemblage
AuditLogger auditLogger = new FileAuditLogger(Path.of("audit.log"));
```

Les imports viennent de `java.nio.file` (`Path`, `Files`, `StandardOpenOption`) et de `java.io` (`IOException`, `UncheckedIOException`).

### Pourquoi injecter le chemin ?

C'est **l'injection de dépendances, encore une fois**. Si le chemin était écrit en dur dans la classe, les tests écriraient dans le vrai fichier du projet. En le recevant par le constructeur, `Main` choisit le vrai fichier, et un test choisit un fichier **temporaire**.

### Tester l'écriture : `@TempDir`

```java
class FileAuditLoggerTest {

    @TempDir                       // import org.junit.jupiter.api.io.TempDir
    private Path tempDir;          // JUnit crée un dossier vide avant chaque test, puis le supprime

    @Test
    void appendsOneLinePerEvent() throws IOException {
        Path file = tempDir.resolve("audit.log");
        FileAuditLogger logger = new FileAuditLogger(file);

        logger.log("connexion");
        logger.log("déconnexion");

        List<String> lines = Files.readAllLines(file);
        assertEquals(2, lines.size());
        assertTrue(lines.get(1).endsWith("déconnexion"));
    }
}
```

- **Une méthode de test peut déclarer `throws IOException`.** Si l'exception survient, le test échoue avec son message, ce qui est exactement ce qu'on veut.
- **`Files.readAllLines`** relit le fichier, ligne par ligne.

### Pour aller plus loin : faut-il faire planter le programme si l'écriture échoue ?

Dans Forge, la série est **déjà enregistrée** quand le notifier est appelé. Si l'écriture du fichier échoue et que l'exception remonte, l'appelant croira que **toute** l'opération a échoué, alors que la série a bien été enregistrée. Pour un effet secondaire comme une annonce, on préfère parfois **attraper l'erreur, la signaler** (avec `System.err.println`, en attendant un vrai système de logs) **et continuer**. C'est un choix de conception : on y reviendra avec les logs, au module 15.

On retrouvera `SQLException`, une autre exception vérifiée, dès le module 2.
