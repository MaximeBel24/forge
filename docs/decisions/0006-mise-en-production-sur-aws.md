# 0006. La mise en production : une image Docker, AWS, et l'infrastructure décrite en code

- Statut : Accepté
- Date : 2026-12-09
- Complète : l'[ADR 0001](0001-postgresql-avec-docker-compose.md) (PostgreSQL dans Docker Compose), qui ne parlait que de la machine de développement

## Contexte

Jusqu'ici, Forge ne tourne que sur la machine de son auteur : l'API dans IntelliJ, PostgreSQL dans Docker Compose.
L'application mobile du module 8 devra joindre l'API depuis la salle, sur le réseau du téléphone. Il faut donc :

- **un serveur joignable depuis Internet, en HTTPS** : le mot de passe et le jeton circulent dans chaque requête
  (ADR 0005),
- **un déploiement reproductible** : ce qui tourne en production est exactement ce que les tests ont validé,
- **des secrets hors du code** : le mot de passe de la base, la clé `FORGE_JWT_SECRET`,
- **un coût faible et surveillé** : une poignée d'utilisateurs, et un compte AWS dont l'offre gratuite est terminée.

Forge est aussi un projet de portfolio, et un support de formation : l'infrastructure doit se lire, se relire en pull
request, et se recréer à l'identique.

## Options envisagées : où faire tourner Forge

**1. Une plateforme clé en main, hors AWS (Render, Fly.io, Railway…)**

- Avantage : le plus simple. On pousse le code ou l'image, la plateforme s'occupe du reste, HTTPS compris.
- Inconvénient : on n'apprend ni AWS, ni l'infrastructure as code, deux objectifs du projet.
- Inconvénient : les offres gratuites changent souvent, et la base y est souvent limitée ou payante à part.

**2. Une machine EC2, avec Docker Compose (Forge et PostgreSQL) et Caddy pour le HTTPS**

- Avantage : la même pile qu'en développement : la même image, le même `compose.yaml`, à peu de choses près.
- Avantage : une seule machine à payer, de l'ordre de 15 à 20 $ par mois (à confirmer au calculateur AWS à l'étape 3).
- Inconvénient : la machine est un point unique de panne, et c'est à nous de sauvegarder la base et de mettre le
  système à jour.

**3. ECS Fargate, une base RDS, et un équilibreur de charge (ALB)**

- Avantage : l'architecture qu'on rencontre en entreprise. Pas de machine à gérer, une base managée avec ses
  sauvegardes, des déploiements sans coupure.
- Inconvénient : plusieurs services facturés à l'heure, même sans trafic : plusieurs fois le prix de l'option 2.
- Inconvénient : beaucoup plus de pièces (réseau, rôles, groupes de sécurité) pour une poignée d'utilisateurs.

**4. Une machine EC2 pour l'API, et une base RDS**

- Avantage : la base devient managée, sans le coût d'un équilibreur de charge.
- Inconvénient : un compromis qui n'apprend rien de plus que les options 2 et 3 réunies.

**5. Kubernetes (EKS)**

- Inconvénient : un plan de contrôle payant à lui seul, et une complexité sans rapport avec le besoin. Écarté, comme
  l'annonce la feuille de route.

## Options envisagées : comment décrire l'infrastructure

**1. À la main, dans la console AWS**

- Avantage : rapide la première fois.
- Inconvénient : aucune trace de ce qui a été fait, rien à relire, impossible à recréer à l'identique.

**2. CloudFormation seul**

- Avantage : l'outil d'AWS, sans rien à installer. AWS garde l'état de chaque pile, et annule une mise à jour qui
  échoue.
- Inconvénient : ne connaît qu'AWS.

**3. Terraform seul**

- Avantage : très répandu, un même langage pour AWS, GitHub et des centaines d'autres services. `terraform plan`
  montre ce qui va changer avant de le faire.
- Inconvénient : l'état de l'infrastructure est un fichier qu'il faut ranger soi-même, à l'abri et partagé.

**4. Les deux, chacun sur son terrain**

- Avantage : les deux outils qu'on croise le plus souvent, chacun là où il est le plus naturel.
- Inconvénient : deux langages à apprendre dans le même module.

## Décision

**L'image** : Forge est livré sous forme d'image Docker. La même image passe les tests de la CI, puis part en
production. Elle est construite en deux étapes (JDK pour compiler, JRE pour exécuter), tourne sans `root`, et ne
contient aucun secret.

**L'architecture** : l'option 2, une machine EC2 avec Docker Compose et Caddy, tourne pour de vrai, 24 h sur 24.
L'option 3, ECS Fargate avec RDS et un ALB, est montée comme **vitrine** : créée, mesurée, documentée (captures,
sorties, coût), puis détruite. L'option 4 reste un exercice facultatif.

**Les outils** : l'option 4, chacun sur son terrain.

- **CloudFormation** décrit le **socle** du compte (alertes de budget à 10, 20 et 30 $, le rôle qui permet à GitHub
  Actions d'agir sur AWS sans clé stockée, le bucket qui range l'état de Terraform) et l'**architecture qui tourne**.
- **Terraform** décrit l'**architecture vitrine**, et les réglages du dépôt GitHub (protection de `main`, checks
  obligatoires).
- On ne décrit pas chaque architecture dans les deux outils : ce serait deux fois le même travail, sans notion
  nouvelle. Au plus, un petit exercice de traduction, facultatif.

**Les accès** :

- GitHub Actions s'authentifie auprès d'AWS par OIDC : un jeton à durée de vie courte, échangé contre un rôle limité.
  Aucune clé d'accès AWS n'est stockée dans GitHub.
- Les secrets de production vivent dans AWS Systems Manager Parameter Store, chiffrés, lus au démarrage par la
  machine.
- Le compte racine d'AWS reste protégé par la double authentification, sans clé d'accès.

## Conséquences

**Positif**

- Ce qui tourne en production est une image identifiée, déjà testée. Revenir à la version précédente revient à
  relancer l'image précédente.
- Toute l'infrastructure se relit en pull request, et se recrée en une commande.
- Le coût reste faible : une seule machine tourne en continu, et les alertes de budget préviennent avant toute
  surprise.

**Négatif**

- La machine EC2 est un point unique de panne : si elle tombe, l'API est coupée jusqu'à sa reconstruction. Acceptable
  pour une poignée d'amis.
- La base tourne dans un conteneur, sur le disque de la machine : ses sauvegardes sont à notre charge (étape 5).
- Deux langages d'infrastructure à apprendre dans le même module.

**À faire**

- Vérifier les prix au calculateur AWS, et choisir la région : étape 3.
- Vérifier le nom de domaine, et le brancher sur la machine : étape 4.
- Fermer définitivement l'architecture vitrine après sa démonstration, et garder ses preuves dans le dépôt : étape 7.
