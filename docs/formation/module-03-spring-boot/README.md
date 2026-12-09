# Module 3 : Spring Boot

> **Objectif** : transformer Forge en application Spring Boot, et comprendre ce que Spring fait à ta place, en s'appuyant sur ce que tu as construit à la main : ton point d'assemblage du module 1 devient le conteneur IoC, et ta `ConnectionFactory` du module 2 devient une `DataSource` configurée par Spring Boot.
> **État** : ✅ terminé

## Objectifs pédagogiques

À la fin de ce module, tu sais :
- créer un projet Spring Boot avec Spring Initializr, et expliquer chaque partie de son `pom.xml`,
- expliquer ce qui se passe au démarrage d'une application Spring Boot,
- organiser le code par fonctionnalité, et gérer la visibilité entre packages,
- confier tes classes au conteneur IoC, et choisir entre plusieurs implémentations d'une même interface,
- configurer une application avec `application.yml`, des profils et des variables d'environnement,
- connecter Forge à PostgreSQL avec la configuration de Spring Boot.

## Les étapes

| Étape | Cours | TP | État |
|---|---|---|---|
| 1. Le projet Spring Boot : Initializr, `pom.xml`, démarrage, organisation par fonctionnalité | [Cours](01-projet-spring-boot/cours.html) | [TP](01-projet-spring-boot/tp.html) | ✅ |
| 2. Le conteneur IoC : les beans, l'injection par constructeur, plusieurs implémentations, le scénario au démarrage | [Cours](02-conteneur-ioc/cours.html) | [TP](02-conteneur-ioc/tp.html) | ✅ |
| 3. La configuration et la base : `application.yml`, les profils, la `DataSource`, `JdbcClient` | [Cours](03-configuration-et-base/cours.html) | [TP](03-configuration-et-base/tp.html) | ✅ |


## Bilan

**Ce que tu sais faire maintenant :**
- [x] créer un projet Spring Boot, et expliquer son `pom.xml` : le parent, les starters, le plugin et le Maven Wrapper
- [x] organiser le code par fonctionnalité, et lire un rapport `APPLICATION FAILED TO START`
- [x] confier tes classes au conteneur IoC : annotations, méthodes `@Bean`, injection par constructeur
- [x] choisir entre plusieurs implémentations : `@Primary`, `@Qualifier`, `@Profile`, `@ConditionalOnProperty`
- [x] configurer une application : `application.yml`, profils, `.env`, `@ConfigurationProperties`
- [x] accéder à PostgreSQL avec la `DataSource` de Spring Boot et `JdbcClient`
- [x] protéger tes données dans les tests : un profil dédié, et un garde-fou avant de vider les tables

**Le code à la fin du module** : une application Spring Boot de 29 tests, dont l'assemblage est entièrement géré par le conteneur. Les exercices sont en base, mais les séances sont encore en mémoire.

**Et pour le module 4** : JPA et Hibernate remplacent le SQL écrit à la main, Flyway versionne le schéma, et les séances passent enfin en base, avec leurs transactions.

## Lexique

| Terme | Définition courte |
|---|---|
| Spring Framework | un ensemble de modules autour d'un conteneur IoC : accès aux données, web, transactions… |
| Spring Boot | la surcouche qui assemble et configure Spring : starters, autoconfiguration, versions accordées, serveur intégré |
| Spring Initializr | le générateur de projets Spring Boot (start.spring.io) |
| Starter | une dépendance qui tire un ensemble cohérent de bibliothèques (`spring-boot-starter-test`…) |
| BOM / gestion des dépendances | la liste des versions choisies par le pom parent : on n'écrit plus de `<version>` |
| Maven Wrapper (`mvnw`) | un script qui télécharge et utilise une version fixée de Maven |
| Jar exécutable (*fat jar*) | un jar qui contient le code **et** toutes ses dépendances, lancé avec `java -jar` |
| `@SpringBootApplication` | l'annotation de la classe principale : configuration, autoconfiguration et recherche des composants |
| Contexte d'application | le conteneur IoC de Spring, créé par `SpringApplication.run` |
| `@SpringBootTest` | un test qui démarre tout le conteneur Spring |
| Organisation par fonctionnalité | des packages par sujet métier (`exercise`, `workout`…), plutôt que par couche technique |
| Package-private | la visibilité par défaut, sans mot-clé : visible uniquement dans le même package |
| Bean | un objet créé, rangé et injecté par le conteneur Spring |
| Scan des composants | la recherche des classes annotées, à partir du package de la classe principale |
| `@Component` / `@Service` / `@Repository` | les annotations qui déclarent une classe comme bean, selon son rôle |
| `@Configuration` / `@Bean` | une classe qui déclare des beans / une méthode dont le résultat devient un bean |
| Injection par constructeur | le conteneur passe à chaque constructeur les beans qu'il demande |
| Singleton | la portée par défaut d'un bean : une seule instance, partagée |
| `@Primary` / `@Qualifier` | le bean choisi par défaut / le choix d'un bean précis par son nom |
| `CommandLineRunner` | un bean dont la méthode `run` est appelée une fois, au démarrage |
| Profil | une étiquette d'environnement (`demo`, `test`, `prod`…), qui active ou non certains beans |
| `spring.config.import` | la propriété qui charge un fichier de configuration supplémentaire, comme le `.env` |
| `@Value("${NOM}")` | l'injection d'une valeur de configuration dans un paramètre ou un attribut |
| Autoconfiguration | les beans créés par Spring Boot d'après les dépendances présentes et la configuration |
| `application.yml` | le fichier de configuration principal de l'application |
| `DataSource` | l'interface standard de Java pour obtenir une connexion à une base |
| Pool de connexions (HikariCP) | un réservoir de connexions ouvertes, prêtées à la demande |
| `JdbcClient` | l'API de Spring pour exécuter du SQL sans gérer connexions, curseurs ni fermetures |
| Paramètre nommé | un paramètre écrit `:nom` dans une requête, à la place d'un `?` numéroté |
| `DataAccessException` (Spring) | la famille d'exceptions non vérifiées qui traduit les erreurs de la base |
| `@ConfigurationProperties` | la liaison d'un groupe de réglages à un record typé |
| `@ConditionalOnProperty` | un bean créé seulement si une propriété a une certaine valeur |
| `@ActiveProfiles` | le profil activé pour une classe de test |
