# TP, module 0, étape 2 : l'environnement Java

> Cours associé : [cours.md](cours.md) · Sommaire du module : [README.md](../README.md)
> État : ✅ terminé

**Contexte** : plusieurs JDK cohabitent sur la machine. `java` et `mvn` n'utilisent pas forcément le même.

**Travail à faire**
1. Installe un **JDK 25 LTS** (Eclipse Temurin) via IntelliJ : **File → Project Structure → SDK → Add SDK → Download JDK**.
2. Fais pointer les `JAVA_HOME` système et utilisateur vers ce JDK.
3. Nettoie le `PATH` : retire les entrées qui passent devant, et répare les entrées mal formées.
4. Dans Git Bash, désactive l'initialisation de SDKMAN dans `~/.bashrc` (en commentant les lignes, sans les supprimer).
5. Passe `maven.compiler.release` à `25`, **en dernier**.

**Critères de validation**
- [x] `java -version` affiche 25, après réouverture du terminal
- [x] `mvn -v` affiche `Java version: 25…`
- [x] IntelliJ utilise le même JDK 25 comme SDK du projet

