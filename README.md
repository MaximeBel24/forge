# Forge

[![CI](https://github.com/MaximeBel24/forge/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/MaximeBel24/forge/actions/workflows/ci.yml)

Forge est une application de suivi de musculation : les séances, leurs séries (répétitions, charge, RPE), les exercices, et les records personnels détectés à chaque série. Pour l'instant, c'est une API REST ; une application mobile en React Native suivra, puis un volet IA.

C'est aussi un projet d'apprentissage, construit pas à pas, et documenté au même rythme : chaque étape a son cours et son travail pratique, et chaque choix technique son ADR.

## La pile

- Java 25, Spring Boot 4.1 : Spring MVC, Spring Data JPA, Spring Security avec des jetons JWT
- PostgreSQL 18, migrations Flyway
- Tests : JUnit, MockMvc et Testcontainers ; une collection Postman
- Docker (une image en deux étapes, sans `root`), Docker Compose
- GitHub Actions : les tests et l'image vérifiés à chaque pull request ; Dependabot
- À venir : la mise en production sur AWS, décrite en CloudFormation, puis en Terraform

## Lancer Forge sur sa machine

Il suffit de Docker Desktop.

```bash
cp .env.example .env    # puis remplis les valeurs ; la clé des jetons : openssl rand -base64 32
docker compose --profile app up -d --build
curl http://localhost:8090/actuator/health
```

Sans `--profile app`, Compose ne lance que la base : c'est le mode de développement, avec Forge lancée depuis IntelliJ.

## La formation

Les cours, les TP, la feuille de route et les décisions d'architecture sont dans [`docs/`](docs/README.md).
