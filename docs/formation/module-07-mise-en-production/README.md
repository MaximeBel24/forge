# Module 7 : la mise en production

> **Objectif** : faire tourner Forge sur AWS, joignable en HTTPS depuis la salle, et y saisir tes séances pour de vrai. Chaque push lance les tests, construit une image et la déploie. Toute l'infrastructure est décrite en code : CloudFormation pour celle qui tourne au quotidien, Terraform pour une architecture « vitrine », montée pour la démonstration puis détruite.
> **État** : ⏳ en cours, étape 2.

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
| 1. L'image Docker : un Dockerfile en deux étapes, les couches et le cache, un utilisateur sans droits, l'arrêt propre, la mémoire de la JVM, les secrets hors de l'image, le point de santé Actuator, Forge dans Docker Compose | [Cours](01-image-docker/cours.html) | [TP](01-image-docker/tp.html) | ✅ (casse-le facultatifs) |
| 2. La CI avec GitHub Actions : les tests et l'image vérifiés à chaque pull request, un dépôt public, la protection de `main`, Dependabot | [Cours](02-ci-github-actions/cours.html) | [TP](02-ci-github-actions/tp.html) | 🔄 |
| 3. Le socle AWS en CloudFormation : les alertes de budget, l'accès à AWS sans clé pour GitHub Actions (OIDC), le cadre de travail sur le compte | | | ⏳ |
| 4. Forge sur AWS, en CloudFormation : une machine EC2, Docker Compose, le HTTPS avec Caddy, les secrets dans Parameter Store, le registre d'images ECR | | | ⏳ |
| 5. Le déploiement continu : chaque fusion dans `main` part en production, les sauvegardes de la base, et la version `v0.1.0` | | | ⏳ |
| 🏁 **Jalon 1 (`v0.1.0`) : l'API tourne sur AWS, je saisis mes séances pour de vrai** | | | |
| 6. Terraform : la langue, le plan et l'état ; les réglages du dépôt GitHub décrits en code | | | ⏳ |
| 7. L'architecture « vitrine » en Terraform : ECS Fargate, RDS et un équilibreur de charge, montée, mesurée, puis détruite | | | ⏳ |

Tout le travail se fait sur la branche `module-07-mise-en-production`. À partir de l'étape 2, chaque étape se termine par une pull request fusionnée dans `main`, une fois la CI verte ; la branche est gardée pour l'étape suivante. Le tag `v0.1.0` marque le jalon 1. Les choix d'architecture et d'outils sont expliqués dans l'[ADR 0006](../../decisions/0006-mise-en-production-sur-aws.md).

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
| CI (intégration continue) | chaque changement proposé est compilé et testé automatiquement, sur une machine neutre, avant d'être fusionné |
| CD (livraison continue) | chaque fusion dans `main` produit une version prête, et la déploie |
| GitHub Actions | le service de CI/CD de GitHub ; ses workflows sont des fichiers YAML dans `.github/workflows/` |
| Workflow / événement | une automatisation, et ce qui la déclenche (`on:`) : une pull request, un push sur `main`, un clic |
| Job / étape | une suite d'étapes exécutée sur une même machine / une commande (`run:`) ou une action (`uses:`) |
| Runner | la machine qui exécute un job : chez GitHub, une machine virtuelle neuve, détruite à la fin du job |
| Action | une étape toute faite, publiée sur GitHub, réglée par `with:` : `actions/checkout@v7` |
| Check | le résultat d'un job sur un commit, affiché dans la pull request : vert, rouge, en cours, sauté |
| Artefact | un fichier gardé par un run, téléchargeable depuis sa page : les rapports de tests en cas d'échec |
| `needs` | un job attend qu'un autre ait réussi ; sinon, il est sauté |
| `GITHUB_TOKEN` / `permissions` | le jeton prêté au workflow pour parler à GitHub / ses droits, réduits au minimum (`contents: read`) |
| `concurrency` | range les runs en groupes ; un nouveau run peut annuler celui en cours du même groupe |
| Pull request en brouillon | une pull request ouverte tôt pour faire tourner la CI, qui ne peut pas être fusionnée |
| Test de démarrage (*smoke test*) | on lance l'application pour de vrai et on attend qu'elle réponde `UP` |
| Ruleset | des règles posées sur des branches : pas de suppression, pas de `--force`, une pull request et des checks verts obligatoires |
| Dependabot | propose en pull request les mises à jour des dépendances (`dependabot.yml`), et les corrections de failles connues |
| Tag flottant | un tag d'image que son mainteneur republie à chaque correctif : `postgres:18`, `eclipse-temurin:25-jre` |
| Adresse `noreply` | l'adresse fournie par GitHub pour signer ses commits sans montrer son adresse personnelle |
