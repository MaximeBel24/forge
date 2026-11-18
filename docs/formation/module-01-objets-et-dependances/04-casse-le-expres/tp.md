# TP, module 1, étape 4 : casse-le exprès, ce que l'injection de dépendances a changé

> Cours associé : [cours.md](cours.md), **à lire après les expériences**. Sa section 2 accompagne le bonus.
> Sommaire du module : [README.md](../README.md)
> État : ✅ terminé

**Le principe** : quatre expériences pour voir, sur ton propre code, ce que l'étape 3 t'a apporté, et ce qu'elle ne fait **pas** à ta place. Certaines expériences se défont à la fin, d'autres améliorent durablement le code : c'est indiqué pour chacune.

## Expérience 1 : changer de notifier en une ligne (on garde)

1. Crée **`CelebrationRecordNotifier`**, une deuxième implémentation de `RecordNotifier`, avec un affichage différent, au format de ton choix. Par exemple : `*** RECORD *** Développé couché : 102,0 kg`.
2. Dans `Main`, branche-la **en modifiant une seule ligne**, puis lance le programme.
3. Lance `git diff --stat`.

**À observer** : quels fichiers ont été modifiés ? `WorkoutService` en fait-il partie ?

Pour finir, laisse dans `Main` le notifier que tu préfères.

## Expérience 2 : casser le partage (on défait)

1. Dans `Main`, donne à `WorkoutService` **un autre** `new InMemoryExerciseRepository()` que celui d'`ExerciseService`.
2. Lance le programme.

**À observer** : quel bug revient ? Quelle classe est responsable de l'éviter maintenant ?

Remets **un seul** repository partagé.

## Expérience 3 : une dépendance oubliée (on garde la correction)

1. Dans `Main`, passe `null` à la place du notifier, puis lance le programme.
   **À observer** : **quand** et **où** le programme plante-t-il ? Est-ce près de la cause ?
2. Dans les constructeurs d'`ExerciseService` et de `WorkoutService`, refuse chaque dépendance `null` avec `Objects.requireNonNull(dependance, "… est obligatoire")`.
3. Relance avec le `null`.
   **À observer** : le plantage arrive-t-il plus tôt ? Le message est-il plus clair ?
4. Remets le vrai notifier dans `Main`. **Garde** les `requireNonNull`.

## Expérience 4 : un test impossible avant l'étape 3 (on garde)

1. Dans `WorkoutServiceTest`, ajoute **`refusedSetDoesNotAnnounceRecord`** :
   - termine la séance **via le service**,
   - tente un `logSet` : il doit lever une `IllegalStateException`,
   - vérifie que le carnet du fake est **vide**.
2. 🔨 Dans `logSet`, déplace le bloc de notification **avant** `session.addSet(set)`, puis lance `mvn test`.
   **À observer** : quel test échoue ? Les autres détectent-ils le problème ?
3. Remets le bloc à sa place.

## Bonus (facultatif) : un notifier qui écrit dans un fichier

> Cours : [cours.md](cours.md), section 2 « Écrire dans un fichier »

1. Crée **`FileRecordNotifier`**, une implémentation de `RecordNotifier` qui **reçoit le chemin du fichier (`Path`) par son constructeur**, avec un `requireNonNull`.
2. Dans `notifyRecord`, **ajoute** une ligne par record avec `Files.writeString`, les options `CREATE` et `APPEND`, et `System.lineSeparator()`. Le format est libre. Suggestion : `date ; exercice ; 1RM estimé`.
3. `IOException` est une exception **vérifiée**, et l'interface ne la déclare pas. Emballe-la dans une `UncheckedIOException`, en gardant la cause.
4. Ajoute `records.log` au `.gitignore`.
5. Dans `Main`, branche-le avec `Path.of("records.log")`. Lance le programme **deux fois**, puis ouvre le fichier : il doit contenir **4 lignes**.
6. **Test** : `FileRecordNotifierTest`, avec `@TempDir`. Deux annonces doivent donner deux lignes dans le fichier, et la 2e ligne doit contenir le bon exercice.

🔨 **Casse-le exprès** : retire les options `CREATE` et `APPEND`, puis lance deux fois. Combien de lignes reste-t-il ? Ton test le détecte-t-il ?

## Critères de validation
- [x] `CelebrationRecordNotifier` existe, se branche en modifiant une seule ligne de `Main`, et `WorkoutService` n'apparaît pas dans `git diff --stat`
- [x] `Main` utilise un seul repository de chaque sorte et affiche bien les 3 résultats attendus (record à 101,3 kg, record à 102,0 kg, refus), dans le format du notifier choisi
- [x] Les constructeurs des deux services refusent une dépendance `null`, avec un message clair
- [x] `refusedSetDoesNotAnnounceRecord` passe, et **échoue** si la notification est déplacée avant `addSet`
- [x] `mvn test` affiche **`Tests run: 20`**, `BUILD SUCCESS`

## Commits proposés (un par sujet)
- `Ajoute un second notifier : CelebrationRecordNotifier`
- `Rend les dépendances des services obligatoires`
- `Teste qu'une série refusée n'annonce aucun record`
- (bonus) `Ajoute un notifier qui écrit les records dans un fichier`
