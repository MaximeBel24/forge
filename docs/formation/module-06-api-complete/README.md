# Module 6 : l'API complète

> **Objectif** : faire de Forge une API prête pour la salle. Des tests qui tournent partout, des règles métier plus justes, des statistiques de progression calculées en SQL, et une porte d'entrée fermée à clé, avec un compte pour chaque ami, avant la mise en ligne du module 7.
> **État** : ✅ terminé. Les « casse-le » des étapes 3, 4 et 5, et l'atelier `git bisect` de l'étape 3, restent facultatifs : à faire quand tu veux.

## Objectifs pédagogiques

À la fin de ce module, tu sais :
- lancer tes tests contre un PostgreSQL jetable, identique à celui de la production,
- ajouter une règle métier et une migration sur une base qui contient déjà des données,
- écrire des statistiques en SQL avancé, lire un plan d'exécution et choisir un index,
- retrouver automatiquement le commit qui a introduit un bug, et nettoyer l'historique d'une branche,
- fermer une API avec Spring Security : des mots de passe hachés, une connexion par jeton JWT, des rôles,
- donner à chaque utilisateur ses propres données, à côté d'un catalogue commun,
- générer avec Lombok le code qui ne décide de rien, et savoir où ne pas s'en servir.

## Les étapes

| Étape | Cours | TP | État |
|---|---|---|---|
| 1. Testcontainers : un PostgreSQL jetable pour les tests | [Cours](01-testcontainers/cours.html) | [TP](01-testcontainers/tp.html) | ✅ |
| 2. Les règles métier : une migration sur des données existantes, la liste des séances, corriger une série | [Cours](02-regles-metier/cours.html) | [TP](02-regles-metier/tp.html) | ✅ |
| 3. Les statistiques en SQL avancé : renommer la base, fonctions de fenêtre, index, `EXPLAIN ANALYZE`, et `git bisect` | [Cours](03-statistiques-sql/cours.html) | [TP](03-statistiques-sql/tp.html) | ✅ (atelier `git bisect` et casse-le facultatifs) |
| 4. Se connecter : Spring Security, comptes et mots de passe BCrypt, jetons JWT, rôles, `401` et `403` | [Cours](04-se-connecter/cours.html) | [TP](04-se-connecter/tp.html) | ✅ (casse-le facultatifs) |
| 5. Chacun ses données : Lombok, les séances et les exercices de chaque compte, le catalogue commun, et `git rebase -i` avant la pull request | [Cours](05-chacun-ses-donnees/cours.html) | [TP](05-chacun-ses-donnees/tp.html) | ✅ (casse-le facultatifs) |

Tout le travail se fait sur la branche `module-06-api-complete`, et le module se termine par une pull request. Le choix de Testcontainers est expliqué dans l'[ADR 0004](../../decisions/0004-tests-avec-testcontainers.md). Le passage à plusieurs utilisateurs, avec des comptes créés par l'admin et des jetons JWT, dans l'[ADR 0005](../../decisions/0005-comptes-et-connexion-par-jeton.md).

## Bilan

**Ce que tu as construit :**
- [x] des tests d'intégration contre un vrai PostgreSQL 18, jetable, démarré par Testcontainers : les mêmes résultats sur ta machine et ailleurs
- [x] la règle « une seule séance en cours », tenue par la base avec un index unique partiel, après une migration qui corrige d'abord les données existantes
- [x] la liste des séances page par page (`Slice`), et la correction ou la suppression d'une série (`PUT`, `DELETE`)
- [x] le renommage de `workout_sessions` en `workouts`, colonnes, index et contraintes compris, sans copier une seule ligne
- [x] des statistiques en SQL avancé : le volume par semaine, semaines vides comprises, avec sa moyenne mobile sur quatre semaines, et la progression par exercice ; un index choisi d'après `EXPLAIN ANALYZE`
- [x] des comptes créés par l'admin, des mots de passe hachés en BCrypt, une connexion par jeton JWT, deux rôles, et la différence entre `401` et `403`
- [x] des données par compte : chaque séance a son propriétaire, les exercices se partagent entre un catalogue commun et des exercices perso, et la séance d'un autre répond `404` ; les statistiques ne comptent que les tiennes
- [x] Lombok pour les constructeurs, les getters et les loggers, encadré par un `lombok.config` qui interdit les setters, `@Data`, `@ToString` et `@EqualsAndHashCode`
- [x] une collection Postman versionnée, qui rejoue la connexion et l'isolation des comptes, avec tes tests
- [x] un historique propre avant la pull request : `git rebase -i`, un message corrigé, un `fixup!` fondu, et `git push --force-with-lease`

**Le code à la fin du module** : 172 tests (66 à la fin du module 5), 7 migrations Flyway, 18 endpoints derrière Spring Security. Chaque ami a son compte, créé par l'admin, et ne voit que ses séances et ses exercices.

**Et pour le module 7** : la mise en production. Une image Docker, une CI/CD avec GitHub Actions, et AWS avec CloudFormation, jusqu'au jalon 1 (`v0.1.0`) : l'API tourne sur AWS, et tu saisis tes séances pour de vrai.

## Lexique

| Terme | Définition courte |
|---|---|
| Testcontainers | la bibliothèque qui démarre de vrais conteneurs Docker pendant les tests, et les supprime à la fin |
| `@ServiceConnection` | l'annotation qui branche Spring Boot sur un conteneur : adresse, utilisateur, mot de passe |
| `@TestConfiguration` | une configuration réservée aux tests, à importer explicitement |
| Annotation composée | une annotation qui en regroupe plusieurs (`@IntegrationTest`) |
| Ryuk | le petit conteneur de Testcontainers qui supprime les autres, même si les tests s'arrêtent brutalement |
| Contexte Spring (en test) | l'application démarrée pour des tests, gardée en cache pour ceux qui ont la même configuration |
| Situation de concurrence | deux requêtes simultanées qui passent toutes deux une vérification, parce qu'aucune ne voit encore l'autre |
| Index unique partiel | un index unique limité aux lignes qui respectent une condition (`WHERE status = 'IN_PROGRESS'`) |
| Migration de données | une migration qui corrige les lignes existantes, avant d'ajouter une contrainte |
| `pg_dump` | la commande PostgreSQL qui sauvegarde une base dans un fichier SQL |
| `PUT` | le verbe HTTP qui remplace une ressource par celle du corps |
| `Pageable` / `Slice` | la page demandée / la page obtenue, qui sait s'il y a une suite |
| `SELECT new …` | une requête JPQL qui construit directement un `record` |
| `ALTER TABLE … RENAME` | renommer une table, une colonne, un index ou une contrainte, sans copier aucune donnée |
| `ddl-auto: validate` | Hibernate compare les entités au schéma au démarrage, et refuse de démarrer s'il manque une table ou une colonne |
| `date_trunc` | ramène une date au début de sa semaine, de son mois… ; renvoie un horodatage, d'où le `::date` |
| `generate_series` | fabrique une suite de valeurs, par exemple tous les lundis d'une période |
| CTE (`WITH`) | un résultat intermédiaire nommé, utilisable ensuite comme une table |
| Fonction de fenêtre (`OVER`) | calcule une valeur pour chaque ligne à partir de lignes voisines, sans les fusionner |
| Cadre (`ROWS BETWEEN`) | les lignes de la fenêtre prises en compte autour de la ligne courante ; par défaut, du début jusqu'à elle |
| Moyenne mobile | la moyenne des dernières valeurs, ici des quatre dernières semaines |
| `lag` / `lead` | la valeur de la ligne précédente / suivante dans la fenêtre |
| `EXPLAIN ANALYZE` | exécute vraiment la requête, et affiche son plan avec les vrais temps |
| Plan d'exécution | la façon dont PostgreSQL a choisi d'exécuter une requête : un arbre de nœuds |
| `Seq Scan` | lire toute la table, ligne par ligne |
| `Index Scan` / `Bitmap Index Scan` | passer par un index pour n'aller qu'aux lignes voulues |
| Index B-tree | une structure triée par valeur, qui donne l'adresse des lignes ; PostgreSQL n'en crée pas pour les clés étrangères |
| Sélectivité | la part des lignes qu'une condition garde ; un index aide quand elle est faible |
| `ANALYZE` | met à jour les statistiques dont le planificateur se sert pour choisir un plan |
| `git bisect` | la recherche dichotomique du commit qui a introduit un bug |
| `git bisect run` | la même recherche, automatique : un script juge chaque commit (0 bon, 1 mauvais, 125 sauté) |
| `git revert` | crée un nouveau commit qui défait un commit précédent, sans réécrire l'histoire |
| Spring Security | le module de Spring qui contrôle qui entre dans l'application (authentification) et ce qu'il peut y faire (autorisation) |
| Authentification / autorisation | « qui es-tu ? » / « as-tu le droit ? » ; un échec de la première donne `401`, de la seconde `403` |
| Hachage | transformer un mot de passe en empreinte, sans retour possible ; on compare les empreintes, jamais les mots de passe |
| Sel | des octets tirés au hasard, ajoutés au mot de passe avant le hachage : deux mêmes mots de passe donnent deux empreintes différentes |
| BCrypt, coût | un hachage lent exprès ; chaque point de coût double le temps (coût 10 : environ 50 ms). Il ne lit que les 72 premiers octets |
| `DelegatingPasswordEncoder` | l'aiguilleur de Spring : hache en BCrypt, note `{bcrypt}` devant l'empreinte, et choisit l'algorithme d'après ce préfixe pour vérifier |
| `UserDetailsService` | le bean qui charge un compte par son nom, sous la forme que Spring Security comprend (`UserDetails`) |
| `AuthenticationManager` | vérifie un nom et un mot de passe, et lève `BadCredentialsException` s'ils sont faux, sans dire lequel |
| JWT | un JSON signé, en trois morceaux base64url séparés par des points : en-tête, contenu, signature |
| Claim | un champ du contenu d'un JWT : `sub` (le compte), `roles`, `iat` (émis le), `exp` (expire le) |
| HS256 | une signature HMAC-SHA256, avec la même clé secrète pour signer et pour vérifier ; clé de 256 bits au moins |
| Base64url | un encodage, pas un chiffrement : n'importe qui lit le contenu d'un JWT |
| Jeton Bearer | le jeton envoyé dans l'en-tête `Authorization: Bearer …` ; « bearer » : qui le porte est considéré comme son propriétaire |
| Stateless | le serveur ne garde aucune session : chaque requête apporte de quoi l'identifier |
| CSRF | une attaque qui fait envoyer au navigateur une requête munie du cookie de session ; sans cookie, rien à protéger |
| `SecurityFilterChain` | la suite de filtres qui voient chaque requête avant les controllers, et ses règles d'accès : la première règle qui correspond décide |
| Rôle, autorité | une autorité est une chaîne (`SCOPE_read`) ; un rôle, une autorité qui commence par `ROLE_`. `hasRole("ADMIN")` cherche `ROLE_ADMIN` |
| `AuthenticationEntryPoint` / `AccessDeniedHandler` | ce qui répond à un refus `401` / `403` dans les filtres, avant que le `@RestControllerAdvice` ne puisse le voir |
| `@AuthenticationPrincipal` | donne au controller le jeton vérifié (`Jwt`) de la requête |
| `ApplicationRunner` | un bean exécuté une fois, juste après le démarrage : ici, il crée le premier compte admin |
| Lombok | un processeur d'annotations : pendant la compilation, il ajoute au `.class` les constructeurs, getters et loggers demandés par des annotations |
| Processeur d'annotations | un programme que `javac` lance pendant la compilation ; depuis le JDK 23, il faut le désigner (`annotationProcessorPaths`) |
| `@RequiredArgsConstructor` | un constructeur avec un paramètre par champ `final`, dans l'ordre des champs : l'injection par constructeur, sans la taper |
| `@Getter` / `@NoArgsConstructor` | un getter par champ (sauf ceux déjà écrits) / le constructeur vide ; `access = AccessLevel.PROTECTED` pour celui qu'exige JPA |
| `@Slf4j` | le champ `log` d'une classe, sans `LoggerFactory` |
| `lombok.config` | la configuration de Lombok pour le projet ; dans Forge, `@Data`, `@Setter`, `@ToString` et `@EqualsAndHashCode` y sont interdits |
| IDOR | lire ou modifier un objet en devinant son identifiant, parce que l'API ne vérifie pas à qui il est |
| Propriétaire (colonne) | `account_id`, `owner_id` : à qui est la ligne ; chaque requête filtre dessus |
| `DO $$ … $$` / `RAISE EXCEPTION` | un petit programme PL/pgSQL exécuté sur place / l'arrêt d'une migration, avec ton message |
| `NULLS NOT DISTINCT` | une contrainte `UNIQUE` pour laquelle deux `NULL` sont égaux (PostgreSQL 15 et plus) |
| `LOCATE` | la position d'un texte dans un autre, en JPQL ; contrairement à `LIKE`, sans jokers |
| Méta-annotation | une annotation posée sur une autre : `@CurrentAccountId` porte `@AuthenticationPrincipal(expression = …)` |
| SpEL | le langage d'expressions de Spring : `T(java.util.UUID).fromString(subject)` |
| `ON` ou `WHERE` (dans un `LEFT JOIN`) | le `ON` choisit les lignes qui s'attachent ; le `WHERE` filtre après, et jette les lignes vides |
| `git rebase -i` | rejouer les commits d'une branche, en choisissant pour chacun : `pick`, `reword`, `fixup`, `squash`, `drop`… |
| `fixup!`, `--autosquash` | un commit de correction, nommé d'après celui qu'il corrige / l'option qui le range à sa place dans la liste |
| `ORIG_HEAD` | le sommet de la branche avant le rebase : `git diff ORIG_HEAD` doit être vide |
| `--force-with-lease` | pousser une histoire réécrite, seulement si la branche distante n'a pas bougé depuis ta dernière lecture |
