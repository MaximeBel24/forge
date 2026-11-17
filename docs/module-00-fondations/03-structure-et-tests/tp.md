# TP, module 0, étape 3 : les dossiers, les packages et le premier test

> Cours associé : [cours.md](cours.md) · Sommaire du module : [README.md](../README.md)
> État : ✅ terminé

**Contexte** : première vraie règle de Forge, le **1RM estimé** (formule d'Epley).

**Travail à faire**
1. Crée la structure `src/main/java`, `src/main/resources`, `src/test/java`, puis le package `com.maxime.forge` dans `main` et dans `test`.
2. Crée `OneRepMax` avec `public static double estimate(double weightKg, int reps)` :
   - si `reps == 1` : renvoie `weightKg`,
   - sinon : `weightKg * (1 + reps / 30.0)`.
3. Crée `OneRepMaxTest`, avec un `@DisplayName` sur chaque test :

| Test | Entrée | Attendu |
|---|---|---|
| `returnsLiftedWeightForSingleRep` | 100 kg × 1 | `100.0` |
| `appliesEpleyFormulaFor8Reps` | 80 kg × 8 | `101.33` (marge `0.01`) |
| `appliesEpleyFormulaFor6Reps` | 85 kg × 6 | `102.0` (marge `0.01`) |

**Critères de validation**
- [x] Les classes sont dans `com.maxime.forge`, pas dans le package par défaut
- [x] `mvn test` affiche `Tests run: 3, Failures: 0` et `BUILD SUCCESS`

**🔨 Casse-le exprès**
1. Remplace `30.0` par `30`. Quels tests échouent, et que dit le message ?
2. Retire la marge du test 80 × 8.
3. Renomme la classe de test en `OneRepMaxCheck`. Combien de tests s'exécutent ?
4. Change la ligne `package` du test en `package com.maxime;`.

