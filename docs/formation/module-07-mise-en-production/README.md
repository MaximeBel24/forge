# Module 7 : la mise en production

> **Objectif** : faire tourner Forge sur AWS, joignable en HTTPS depuis la salle, et y saisir tes séances pour de vrai. Chaque push lance les tests, construit une image et la déploie. Toute l'infrastructure est décrite en code : CloudFormation pour celle qui tourne au quotidien, Terraform pour une architecture « vitrine », montée pour la démonstration puis détruite.
> **État** : ⏳ en cours, étape 1.

## Objectifs pédagogiques

À la fin de ce module, tu sais :
- construire l'image Docker d'une application Spring Boot : petite, rapide à reconstruire, sans secret, sans `root`, et qui s'arrête proprement,
- lancer ton application et sa base ensemble avec Docker Compose, et exposer un point de santé,
- écrire une CI/CD avec GitHub Actions : les tests à chaque push, une image construite et poussée, un déploiement automatique,
- protéger `main` : des checks obligatoires, des secrets GitHub, des dépendances mises à jour par Dependabot,
- décrire une infrastructure AWS en code avec CloudFormation, la créer, la modifier par un change set, la supprimer,
- donner à GitHub Actions un accès à AWS sans aucune clé stockée (OIDC), et à chaque service le strict minimum (IAM),
- mettre une API en ligne en HTTPS, avec ses secrets hors du code, ses sauvegardes et ses alertes de budget,
- écrire, planifier et appliquer une infrastructure avec Terraform, et ranger son état à l'abri,
- comparer deux architectures, leur coût et leurs compromis, et le défendre dans un ADR.

## Les étapes

| Étape | Cours | TP | État |
|---|---|---|---|
| 1. L'image Docker : un Dockerfile en deux étapes, les couches et le cache, un utilisateur sans droits, l'arrêt propre, la mémoire de la JVM, les secrets hors de l'image, le point de santé Actuator, Forge dans Docker Compose | [Cours](01-image-docker/cours.html) | [TP](01-image-docker/tp.html) | 🔄 |
| 2. La CI avec GitHub Actions : les tests à chaque push et à chaque pull request, l'image construite, la protection de `main`, Dependabot | | | ⏳ |
| 3. Le socle AWS en CloudFormation : les alertes de budget, l'accès à AWS sans clé pour GitHub Actions (OIDC), le cadre de travail sur le compte | | | ⏳ |
| 4. Forge sur AWS, en CloudFormation : une machine EC2, Docker Compose, le HTTPS avec Caddy, les secrets dans Parameter Store, le registre d'images ECR | | | ⏳ |
| 5. Le déploiement continu : chaque fusion dans `main` part en production, les sauvegardes de la base, et la version `v0.1.0` | | | ⏳ |
| 🏁 **Jalon 1 (`v0.1.0`) : l'API tourne sur AWS, je saisis mes séances pour de vrai** | | | |
| 6. Terraform : la langue, le plan et l'état ; les réglages du dépôt GitHub décrits en code | | | ⏳ |
| 7. L'architecture « vitrine » en Terraform : ECS Fargate, RDS et un équilibreur de charge, montée, mesurée, puis détruite | | | ⏳ |

Tout le travail se fait sur la branche `module-07-mise-en-production`. Le module se termine par une pull request, et par le tag `v0.1.0` au jalon 1. Les choix d'architecture et d'outils sont expliqués dans l'[ADR 0006](../../decisions/0006-mise-en-production-sur-aws.md).

**À propos d'AWS** : à partir de l'étape 3, ce module crée des ressources payantes sur ton compte. Les alertes de budget (10, 20 et 30 $) sont posées **avant** toute autre ressource, et chaque TP dit ce qu'il crée, ce que ça coûte, et comment le supprimer.

## Lexique

| Terme | Définition courte |
|---|---|
| Image | un modèle figé : un système de fichiers en couches, et la commande à lancer ; on la construit une fois, on la lance partout |
| Conteneur | une image en train de tourner : un processus isolé, avec sa propre couche inscriptible, jetée à sa suppression |
| Dockerfile | la recette d'une image, une instruction par ligne (`FROM`, `COPY`, `RUN`, `ENTRYPOINT`…) |
| Contexte de construction | les fichiers que `docker build` envoie au constructeur ; le `.` à la fin de la commande |
| `.dockerignore` | la liste des fichiers que le contexte n'emporte jamais : secrets, `target/`, `.git/` |
| Couche | le résultat d'une instruction du Dockerfile ; chaque couche ne contient que ses différences avec la précédente |
| Cache de construction | les couches déjà construites, réutilisées tant que leur instruction et leurs fichiers n'ont pas changé |
| Construction en plusieurs étapes | plusieurs `FROM` dans un Dockerfile : on compile dans une image, on n'emporte que le résultat dans une autre |
| JDK / JRE | le kit pour compiler (`javac`, `jar`…) / le seul environnement pour exécuter |
| Tag | le nom et la version d'une image : `forge:local`, `postgres:18` |
| Registre | le service qui stocke les images : Docker Hub, puis Amazon ECR |
| PID 1 | le premier processus d'un conteneur ; c'est lui qui reçoit le signal d'arrêt |
| `SIGTERM` / `SIGKILL` | « arrête-toi proprement » / « meurs, tout de suite » ; `docker stop` envoie le premier, puis le second dix secondes plus tard |
| Forme exec / forme shell | `ENTRYPOINT ["java", "-jar", "app.jar"]` lance Java en PID 1 / `ENTRYPOINT java -jar app.jar` le lance sous un `/bin/sh` qui garde les signaux pour lui |
| Arrêt gracieux | l'application termine les requêtes en cours et ferme ses connexions avant de s'arrêter |
| `MaxRAMPercentage` | la part de la mémoire du conteneur que la JVM s'autorise pour son tas ; 25 % par défaut |
| Actuator | le module de Spring Boot qui expose l'état de l'application : santé, métriques… |
| Point de santé (`/actuator/health`) | répond `UP` ou `DOWN` ; c'est ce qu'interrogent Docker, un proxy ou AWS pour savoir si l'application tourne |
| Liveness / readiness | « faut-il redémarrer le processus ? » / « peut-il recevoir des requêtes ? » |
| Docker Compose | décrit plusieurs conteneurs, leurs variables, leurs ports et leurs volumes, dans `compose.yaml` |
| Profil Compose | un service qui ne démarre que si on le demande : `docker compose --profile app up` |
| `depends_on` + `service_healthy` | Compose attend que la base réponde à son contrôle de santé avant de lancer l'application |
