# Module 1 : objets et dépendances

> **Objectif** : modéliser le cœur de Forge (exercices, séries, séances), faire travailler ces objets ensemble, puis découvrir par la pratique **pourquoi** on injecte les dépendances. C'est la base de tout Spring.
> **État** : ✅ terminé

## Objectifs pédagogiques

À la fin de ce module, tu sais :
- concevoir des objets qui protègent leurs propres règles (encapsulation),
- choisir entre une classe (une entité) et un `record` (une valeur),
- tester des règles métier : les refus, les bornes, les états,
- organiser le code en repositories, services et notifiers,
- expliquer, code à l'appui, le problème du couplage et sa solution : l'injection de dépendances.

## Les étapes

| Étape | Cours | TP | État |
|---|---|---|---|
| 1. Le modèle | [Cours](01-modele/cours.html) | [TP](01-modele/tp.html) | ✅ |
| 2. Les services, version naïve | [Cours](02-services/cours.html) | [TP](02-services/tp.html) | ✅ |
| 3. L'injection de dépendances | [Cours](03-injection-de-dependances/cours.html) | [TP](03-injection-de-dependances/tp.html) | ✅ |
| 4. Casse-le exprès : ce que l'injection de dépendances a changé | [Cours](04-casse-le-expres/cours.html) | [TP](04-casse-le-expres/tp.html) | ✅ |

Tout le code va dans le package `com.maxime.forge`.

## Bilan

**Ce que tu sais faire maintenant :**
- [x] concevoir des objets qui protègent leurs règles : attributs `private` et `final`, méthodes métier, copies défensives, *fail fast*
- [x] choisir entre une entité (une classe avec un `id`) et une valeur (un `record`)
- [x] tester les refus, les bornes et les états : `assertThrows`, `assertDoesNotThrow`, `assertAll`, une seule valeur invalide par test
- [x] organiser le code en repositories, services et notifiers, et savoir où placer une règle
- [x] lire une stack trace, de bas en haut
- [x] expliquer le couplage, et le corriger par l'injection de dépendances : interfaces, constructeurs, point d'assemblage
- [x] tester avec un fake écrit à la main, `@BeforeEach` et `@TempDir`
- [x] écrire dans un fichier et gérer une exception vérifiée

**Le code à la fin du module** : 21 tests au vert, un `Main` qui assemble tout, et trois notifiers interchangeables en une ligne.

**Et pour le module 2** : `InMemoryExerciseRepository` perd tout à l'arrêt du programme. On va écrire une implémentation PostgreSQL de chaque repository, et **les services ne changeront pas d'une ligne**.

## Annexe : les valeurs de référence

| Série | 1RM estimé (Epley) | Volume (reps × charge) |
|---|---|---|
| 80 kg × 8 | 101,33 kg | 640 kg |
| 85 kg × 6 | 102,00 kg | 510 kg |
| 90 kg × 3 | 99,00 kg | 270 kg |
| 80 kg × 5 | 93,33 kg | 400 kg |
| 100 kg × 5 | 116,67 kg | 500 kg |
| 60 kg × 5 | 70,00 kg | 300 kg |

La formule d'Epley : `charge × (1 + reps / 30)`. Pour 1 seule répétition, on renvoie la charge telle quelle.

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
| Principe ouvert/fermé | ajouter un comportement en ajoutant du code, sans modifier celui qui existe |
| Exception vérifiée (*checked*) | une exception que Java oblige à attraper ou à déclarer (`IOException`, `SQLException`) |
