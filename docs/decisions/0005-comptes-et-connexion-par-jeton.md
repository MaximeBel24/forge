# 0005. Des comptes créés par l'admin, et une connexion par jeton JWT

- Statut : Accepté
- Date : 2026-12-08
- Révise : l'hypothèse « un seul utilisateur » des ADR [0001](0001-postgresql-avec-docker-compose.md) et [0003](0003-api-rest-avec-spring-mvc.md)

## Contexte

Forge a été pensé pour un seul utilisateur : son auteur. Les ADR 0001 et 0003 s'appuient sur cette hypothèse. Elle
change : quelques amis veulent aussi suivre leurs séances avec Forge, depuis l'application mobile du module 8.

Trois besoins en découlent :

- **savoir qui appelle l'API**, pour que chacun ne voie que ses propres séances et statistiques,
- **fermer l'API** avant sa mise en ligne sur AWS (module 7) : aujourd'hui, n'importe qui pourrait lire et modifier
  toutes les données,
- **pas d'inscription publique** : c'est l'auteur, l'admin, qui crée les comptes de ses amis.

Les utilisateurs sont une poignée. L'application mobile sera le seul client de l'API, et parle HTTP et JSON (ADR 0003).

## Options envisagées

**1. Une instance de Forge par personne, sans comptes**

- Avantage : aucun code de sécurité à écrire dans l'application.
- Inconvénient : autant de serveurs et de bases que d'amis, à déployer, payer et mettre à jour. Et chaque instance
  reste ouverte à qui connaît son adresse.

**2. Des comptes en base, et une session côté serveur (cookie `JSESSIONID`)**

- Avantage : le fonctionnement par défaut de Spring Security, bien connu.
- Inconvénient : le serveur garde la liste des sessions en mémoire. Un redémarrage, ou une deuxième instance,
  déconnecte tout le monde, sauf à stocker les sessions ailleurs.
- Inconvénient : un cookie impose une protection CSRF, et les cookies se gèrent mal hors d'un navigateur, dans une
  application mobile.

**3. Des comptes en base, et un jeton JWT signé par Forge**

- Avantage : le serveur ne garde rien. Le jeton porte l'identité et le rôle, et sa signature prouve qu'il vient de Forge.
- Avantage : l'application mobile l'envoie dans un en-tête standard, `Authorization: Bearer …`. Spring Security sait
  vérifier ces jetons (`oauth2-resource-server`).
- Inconvénient : un jeton reste valable jusqu'à son expiration. Supprimer un compte ne coupe pas tout de suite un jeton
  déjà délivré.
- Inconvénient : tout repose sur une clé secrète. Qui la connaît peut fabriquer un jeton admin.

**4. Un fournisseur d'identité externe (Keycloak, Auth0, Amazon Cognito)**

- Avantage : la gestion des mots de passe, leur réinitialisation et la double authentification sont déjà faites.
- Inconvénient : un service de plus à installer ou à payer, et un protocole complet (OAuth 2, OpenID Connect) pour une
  poignée d'utilisateurs créés à la main.

## Décision

Option 3.

- **Les comptes** vivent dans une table `accounts` : identifiant, nom d'utilisateur unique, empreinte BCrypt du mot de
  passe, rôle.
- **Pas d'inscription.** Le rôle `ADMIN` crée les comptes, par `POST /api/admin/accounts`. Le premier compte admin est
  créé au démarrage, sur une base sans aucun compte, à partir de la configuration (`FORGE_ADMIN_USERNAME`,
  `FORGE_ADMIN_PASSWORD`).
- **La connexion** : `POST /api/auth/login` échange un nom et un mot de passe contre un jeton JWT signé en HS256 par
  la clé `FORGE_JWT_SECRET`, valable 7 jours. Le jeton contient l'identifiant du compte (`sub`) et son rôle (`roles`).
- **Deux rôles** : `ADMIN` et `USER`. Les routes `/api/admin/**` sont réservées à `ADMIN`. Toutes les autres, sauf la
  connexion, demandent un jeton valide.
- **Les données** (étape 5 du module 6) : chaque séance appartient à un compte, et chacun ne voit que les siennes. Les
  exercices forment un catalogue commun, géré par l'admin, auquel chacun peut ajouter ses exercices personnels.

## Conséquences

**Positif**

- L'API est fermée avant sa mise en ligne : sans jeton, toute requête reçoit un `401`.
- Aucune session à garder : l'API peut redémarrer, ou tourner en plusieurs exemplaires, sans déconnecter personne.
- Les erreurs `401` et `403` gardent le format `ProblemDetail` du reste de l'API.

**Négatif**

- Pas de révocation : un jeton volé reste utilisable jusqu'à sept jours. Une durée plus courte, avec un jeton de
  rafraîchissement, est possible plus tard.
- Si `FORGE_JWT_SECRET` fuit, il faut la changer, ce qui déconnecte tout le monde.
- Le mot de passe et le jeton circulent dans chaque requête. Sans HTTPS, n'importe qui sur le réseau peut les lire.
- Pas encore de changement de mot de passe : l'admin choisit le mot de passe à la création du compte.

**À faire**

- HTTPS, et la clé `FORGE_JWT_SECRET` rangée dans un gestionnaire de secrets : module 7.
- Ranger le jeton dans un stockage chiffré du téléphone : module 8.
- Une route pour changer son mot de passe, quand le besoin se présentera.
