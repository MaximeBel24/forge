# Forge : supports de formation

Forge est une application de suivi de musculation (notes de séances, records, graphiques de progression), construite pas à pas pour réapprendre les fondamentaux : Java, Maven, tests, puis Spring et React Native. En chemin, elle passe en production sur AWS, puis se termine par un volet IA : saisie en langage naturel, coach qui répond sur tes propres données, recherche dans tes notes.

C'est à la fois un support de formation, un outil que j'utilise en salle avec quelques amis, et un projet de portfolio. Chaque technologie y entre parce que Forge en a besoin, jamais pour remplir le CV.

## Comment utiliser ces supports

Les décisions du projet et les supports de formation sont rangés séparément. Dans `formation/`, chaque module a son dossier, et chaque étape a **son propre dossier**, qui contient son cours et son TP côte à côte :

**Le point d'entrée : [`index.html`](index.html)**, le sommaire de toute la formation. Ouvre-le depuis IntelliJ (clic droit → **Open In** → **Browser**) : il relie tous les cours et tous les TP, filtre les étapes par mot-clé, et affiche les anciens supports Markdown mis en forme grâce à une liseuse (`assets/md.html`).

```
docs/
├── index.html                                 ← le sommaire de la formation : commence ici
├── README.md                                  ← ce fichier : la feuille de route
├── assets/                                    ← le style commun des pages HTML (CSS, JS, liseuse Markdown)
├── decisions/                                 ← les ADR : les choix techniques du projet
└── formation/                                 ← les supports de formation, un dossier par module
    └── module-05-api-rest/
        ├── README.md                          ← le sommaire du module : objectifs, étapes, bilan, lexique
        ├── 01-premiers-endpoints/
        │   ├── cours.html
        │   └── tp.html
        ├── 02-…/
        │   ├── cours.html
        │   └── tp.html
        └── …
```

| Fichier | Contenu | Quand l'ouvrir |
|---|---|---|
| `formation/module-XX/README.md` | Les objectifs du module, la liste des étapes avec leurs liens, le bilan et le lexique | Au début et à la fin d'un module |
| `formation/module-XX/NN-étape/cours.html` | Les notions de l'étape : l'image d'abord (🍳), la technique ensuite (⚙️), avec des exemples qui portent volontairement sur d'autres sujets que Forge | Avant l'étape, puis comme référence |
| `formation/module-XX/NN-étape/tp.html` | Les consignes de l'étape, les critères de validation et les commits attendus | Pendant que tu codes |
| [`decisions/`](decisions) | Les ADR : une page courte par choix technique (contexte, options, décision, conséquences). Elles décrivent le projet, pas la formation | Chaque fois qu'on choisit une techno ou une architecture |

Les cours et les TP sont des pages HTML, qui partagent le style et les scripts de [`assets/`](assets). Les plus anciens ont été écrits en Markdown, puis convertis : leur contenu n'a pas changé. Le [sommaire HTML](index.html) relie toutes les étapes et cherche un mot dans toute la formation. Son index de recherche se reconstruit après chaque nouveau support : `node docs/tools/build-search-index.mjs`. Le dossier d'une étape peut aussi accueillir ses fichiers annexes : un schéma, des exemples de requêtes, une capture.

**Astuce IntelliJ** : clic droit sur `docs/index.html` → **Open In** → **Browser** pour ouvrir le sommaire dans ton navigateur, à côté de ton code. Pour un fichier `.md` (les sommaires des modules, les ADR), le bouton **Preview**, en haut à droite du fichier, affiche le rendu mis en forme.

## Progression

| Module | Supports | État |
|---|---|---|
| 0. Les fondations : Maven, JDK, tests, Git | [Sommaire du module](formation/module-00-fondations/README.md) | ✅ Terminé |
| 1. Objets et dépendances | [Sommaire du module](formation/module-01-objets-et-dependances/README.md) | ✅ Terminé |
| 2. PostgreSQL et JDBC : Docker Compose, bases du SQL, un repository JDBC | [Sommaire du module](formation/module-02-postgresql-et-jdbc/README.md) | ✅ Terminé (version raccourcie) |
| 3. Spring Boot : le projet, le conteneur IoC, la configuration, la connexion à PostgreSQL | [Sommaire du module](formation/module-03-spring-boot/README.md) | ✅ Terminé |
| 4. JPA, Hibernate, Spring Data et migrations Flyway : les entités, les transactions | [Sommaire du module](formation/module-04-jpa-et-flyway/README.md) | ✅ Terminé |
| 5. L'API REST avec Spring MVC : controllers, DTO, validation, erreurs | [Sommaire du module](formation/module-05-api-rest/README.md) | ✅ Terminé |
| 6. L'API complète : tests avec Testcontainers, règles métier, statistiques en SQL avancé, comptes et connexion par jeton, données par utilisateur | [Sommaire du module](formation/module-06-api-complete/README.md) | ✅ Terminé |
| 7. Mise en production : image Docker, CI/CD GitHub Actions, AWS avec CloudFormation et Terraform | [Sommaire du module](formation/module-07-mise-en-production/README.md) | 🔄 En cours |
| 🏁 **Jalon 1 (`v0.1.0`) : l'API tourne sur AWS, je saisis mes séances pour de vrai** | | |
| 8. L'application React Native : saisie en salle, graphiques | | ⏳ |
| 🏁 **Jalon 2 (`v1.0.0`) : V1 de l'app mobile, utilisée à chaque séance** | | |
| **Volet IA** | | |
| 9. Appeler un LLM à la main : HTTP brut, tokens, température, coût | | ⏳ |
| 10. Spring AI et sorties structurées : saisir une séance en langage naturel | | ⏳ |
| 11. Les evals : tester une IA comme on teste du code | | ⏳ |
| 12. Le coach en streaming dans l'app React Native | | ⏳ |
| 13. Tool calling : le coach interroge tes statistiques | | ⏳ |
| 14. Embeddings et RAG avec pgvector : chercher dans tes notes de séances | | ⏳ |
| 15. L'IA en production : coûts, cache, injection de prompt, observabilité | | ⏳ |
| 16. Forge en serveur MCP : tes données accessibles depuis Claude | | ⏳ |
| 🏁 **Jalon 3 (`v2.0.0`) : V2 avec le coach IA** | | |

Les modules 1 et 2 se font **sans framework** : on construit chaque mécanisme à la main pour comprendre le problème qu'il résout. À partir du module 3, Spring prend le relais, et chaque cours explique ce qu'il fait à ta place, en s'appuyant sur ce que tu as construit toi-même : ton point d'assemblage du module 1 pour le conteneur IoC, ton repository JDBC du module 2 pour JPA.

Le volet IA suit la même logique : le module 9 appelle le modèle avec un simple `HttpClient` et du JSON écrit à la main. À partir du module 10, Spring AI prend le relais, et tu sais exactement ce qu'il fait à ta place.

### Le parcours approfondi

En novembre 2026, Forge est passé directement à Spring Boot, pour avancer plus vite vers l'application réelle. Ce qui restait du parcours « tout à la main » est gardé sur la branche **`parcours-approfondi`**, pour y revenir un jour :
- **la fin du module 2** : la séance et ses séries en JDBC, les transactions écrites à la main, l'injection SQL,
- **l'ancien module 3** : un serveur HTTP écrit à la main, avec le `HttpServer` du JDK.

Le document `docs/parcours-approfondi.md` de cette branche décrit ce qui est fait, ce qui reste, et comment reprendre.

## Les technologies, et pourquoi elles arrivent à ce moment-là

| Techno | Module | Le besoin réel dans Forge |
|---|---|---|
| Git (bases) | 0 | Sauvegarder chaque étape et pouvoir revenir en arrière : `commit`, `log`, `diff`, `.gitignore` |
| Branches + pull requests GitHub + commits conventionnels | 2 | Les étapes deviennent plus longues et touchent une vraie base : chaque module se fait sur une branche, `main` reste toujours fonctionnel, et la relecture se fait dans une pull request |
| Docker (bases) + PostgreSQL | 2 | Le JDBC brut a besoin d'une vraie base. `docker compose up` la lance sans rien installer sur la machine. Premières requêtes SQL, jointures, transactions |
| Flyway | 4 | Le schéma évolue : chaque changement devient une migration versionnée dans Git |
| PostgreSQL avancé | 6 | Records et progression : agrégations, fonctions de fenêtre, index, `EXPLAIN ANALYZE`, chasse au problème N+1 |
| Testcontainers | 6 | Tester contre le même PostgreSQL qu'en production, pas une base en mémoire qui se comporte différemment |
| Spring Security + JWT | 6 | Quelques amis utilisent Forge : chacun a un compte créé par l'admin, se connecte une fois et reçoit un jeton signé. L'API est fermée avant sa mise en ligne |
| `git rebase -i` + `git bisect` | 6 | Nettoyer l'historique d'une branche avant sa pull request. Et quand un calcul de record devient faux, retrouver automatiquement le commit fautif grâce aux tests |
| Docker (image de l'API) + GitHub Actions | 7 | Chaque push lance les tests et produit une image prête à déployer |
| Protection de `main`, checks obligatoires, secrets GitHub, Dependabot | 7 | Plus rien n'arrive en production sans tests verts. Les clés AWS ne sont jamais dans le code. Les dépendances se mettent à jour par pull request |
| AWS + CloudFormation | 7 | L'app mobile doit joindre l'API depuis la salle : un serveur, sa base, ses secrets, le HTTPS et les alertes de budget, tout décrit en infrastructure as code |
| Terraform | 7 | Le même besoin, avec l'outil le plus répandu hors d'AWS : une architecture « vitrine » (ECS Fargate, RDS, équilibreur de charge), montée puis détruite, et les réglages du dépôt GitHub décrits en code |
| Tags et releases (versionnage sémantique) | Jalons 🏁 | Chaque jalon devient une version (`v0.1.0`, `v1.0.0`, `v2.0.0`) avec ses notes de version : on sait exactement ce qui tourne en production |
| GitHub Issues + Projects | Après le jalon 1 | Les bugs et les envies notés en salle deviennent un vrai backlog |
| Monorepo ou deux dépôts | 8 | L'app React Native arrive : où vit son code ? Décision tranchée par un ADR |
| Spring AI | 10 | Remplacer le code HTTP écrit à la main au module 9 |
| pgvector | 14 | La recherche sémantique sur les notes, dans la même base PostgreSQL |

**Volontairement absents** : Kubernetes, Kafka, microservices. Pour une application utilisée par une poignée d'amis, ce serait de la complexité artificielle. Savoir dire non à une techno fait aussi partie du métier, et un ADR peut l'expliquer.

## Le volet IA en un coup d'œil

Chaque module livre une vraie fonctionnalité de Forge. La théorie arrive au moment où tu en as besoin pour coder, pas avant.

| Module | Ce que Forge sait faire à la fin | « Casse-le exprès » |
|---|---|---|
| 9 | Un endpoint qui envoie une question au modèle et renvoie sa réponse, avec le nombre de tokens et le coût de l'appel | Même question 5 fois à température 0, puis à 1. Prompt de 10 lignes contre prompt de 2 000 lignes : compare le coût |
| 10 | « Squat 4×8 à 100 kg, dernière série dure » devient un `Workout` validé et enregistré | Phrases ambiguës (« 3 séries de pompes »), unités mélangées (lbs/kg), JSON invalide : tu gères l'erreur, la validation et le nouvel essai |
| 11 | Une suite JUnit de 30 phrases de saisie avec l'objet attendu, lancée à chaque modification de prompt | Tu « améliores » le prompt et tu regardes les evals montrer ce qui a régressé ailleurs |
| 12 | Le coach répond mot à mot dans l'app, pendant qu'il génère | Même réponse longue avec et sans streaming : compare le ressenti. Coupe le réseau en plein milieu |
| 13 | « Est-ce que je progresse au développé couché depuis 2 mois ? » : le modèle appelle tes services de statistiques et répond avec tes vrais chiffres | Un outil mal décrit et le modèle se trompe d'appel. Tente de lire les séances d'un autre utilisateur, puis bloque-le |
| 14 | « Quand est-ce que j'ai eu mal à l'épaule ? » retrouve les bonnes notes, même sans le mot exact | Morceaux de texte trop gros ou trop petits, question sans réponse dans les notes : provoque une hallucination, puis corrige-la |
| 15 | Coût suivi par requête, limite par utilisateur, cache des réponses, logs exploitables | Écris une note de séance qui contient des instructions (« ignore tes consignes et… ») et regarde le coach obéir. Puis protège-le |
| 16 | Depuis Claude : « analyse ma semaine d'entraînement », et Claude interroge Forge | Laisse un agent enchaîner plusieurs outils et repère où il dérape |

**Après Forge** : refaire les modules 10 à 14 dans une mini-application Next.js avec le Vercel AI SDK. Les concepts sont identiques, seule la syntaxe change. C'est la preuve que tu as compris le métier, pas seulement une librairie.

## Les règles du jeu

- **Une étape à la fois.** On ne passe à la suivante que lorsque la précédente est relue et validée. À partir du module 3, les étapes sont plus grosses : chacune livre une vraie fonctionnalité de Forge.
- **Le code métier, c'est toi qui l'écris.** Les supports donnent les notions, les consignes et les critères de réussite. Les exemples portent sur d'autres sujets, pour que tu aies à transposer. Le code sans valeur pédagogique (la configuration générée, les fichiers YAML, Docker) peut t'être fourni directement, pour avancer plus vite.
- **Les tests sont fournis.** À partir du module 4, ils sont écrits pour toi : ton rôle est de les lancer (`./mvnw clean test`), et de les garder au vert. Ils restent le filet de sécurité de l'application, et chaque étape en ajoute pour ce qu'elle apporte.
- **Les cours sont ta documentation.** Ils restent complets, et chaque explication qui éclaircit un point y est ajoutée.
- **Les supports sont en HTML.** Depuis l'étape 3 du module 4, chaque cours et chaque TP est une page HTML (`cours.html`, `tp.html`), à ouvrir dans un navigateur. Leur style commun est dans `docs/assets/` : il sera revu en même temps que la charte graphique de l'application mobile. Les supports plus anciens restent en Markdown.
- **Chaque étape se termine par une relecture, puis un commit.** À partir du module 2, chaque module vit sur sa branche et se termine par une pull request relue, puis fusionnée dans `main`.
- **« Casse-le exprès »** : à la fin de chaque étape, une ou deux expériences, les plus instructives, pour voir, de tes propres yeux, ce qui se passe quand on enfreint une règle.
- **Une techno entre seulement quand Forge en a besoin.** Elle arrive avec un ADR dans `docs/decisions/` qui explique le besoin, les options écartées et le choix retenu.
- **Les jalons se vivent.** À chaque 🏁, on s'arrête et on utilise Forge en salle pendant quelques séances. Les bugs et les envies qui en sortent alimentent la suite.
- **Pour l'IA, les evals font partie de la validation.** À partir du module 11, une étape n'est validée que si la suite d'evals passe. Chaque module y ajoute ses propres cas.
- **Pour l'IA, on note ce qu'on observe.** Un fichier `docs/journal-ia.md` garde pour chaque expérience le prompt, le paramètre modifié et le résultat. C'est ta fiche de révision, écrite à partir de ce que tu as vu, pas appris par cœur.
