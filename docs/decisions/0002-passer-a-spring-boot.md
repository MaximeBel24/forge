# 0002. Passer à Spring Boot en transformant le projet en place

- Statut : Accepté
- Date : 2026-11-17

## Contexte

Forge a été construit à la main, sans framework, pour comprendre ce que Spring fait à notre place : l'injection de
dépendances (module 1), puis l'accès à PostgreSQL en JDBC (module 2). Après un mois de pause, l'avancement est jugé trop
lent pour atteindre l'objectif réel : une application utilisée en salle, puis une API en production.

L'essentiel de ce que le parcours « à la main » devait apprendre est acquis : le point d'assemblage, les interfaces, un
repository JDBC complet et testé. Ce qui reste (les transactions écrites à la main, un serveur HTTP fait maison) apporte
surtout de la répétition.

## Options envisagées

**1. Terminer le parcours à la main, puis passer à Spring**

- Avantage : chaque outil de Spring arrive après avoir été construit à la main.
- Inconvénient : plusieurs semaines de plus avant d'écrire le code définitif, avec un risque d'abandon.

**2. Démarrer un nouveau projet Spring Boot, à côté de l'ancien**

- Avantage : l'ancien code reste intact et consultable.
- Inconvénient : deux projets à maintenir dans le même dépôt, du modèle et des tests à dupliquer.

**3. Transformer le projet actuel en projet Spring Boot**

- Avantage : le modèle, ses règles et ses tests sont conservés tels quels. Un seul projet, une seule histoire Git.
- Inconvénient : le code d'apprentissage disparaît de la branche principale.

## Décision

On transforme le projet actuel en projet Spring Boot, sur la branche du module 3. Le modèle et ses tests sont conservés,
et le code d'apprentissage est supprimé. La fin du parcours « à la main » est mise de côté sur la branche
`parcours-approfondi`.

## Conséquences

**Positif**

- Le code définitif de Forge commence immédiatement, sur la base du modèle déjà testé.
- Rien n'est perdu : les tags `module-01` et `module-02` gardent l'état du projet à la fin de chaque module, et la
  branche `parcours-approfondi` garde le travail en cours sur les transactions et le serveur HTTP.
- Les cours de Spring s'appuient sur ce qui a été construit à la main : le point d'assemblage pour le conteneur IoC,
  le repository JDBC pour JPA.

**Négatif**

- Les transactions et le fonctionnement interne de HTTP sont appris avec Spring, sans les avoir écrits à la main.
  Les cours compensent par des sections « sous le capot ».
- Le code d'apprentissage (`Main`, `JdbcDemo`…) n'est plus visible sur `main` : il faut passer par les tags ou par
  l'historique pour le relire.

**À faire**

- Mettre à jour la feuille de route : Spring Boot devient le module 3, et les modules suivants sont renumérotés.
- Organiser le code par fonctionnalité, dès la transformation.
