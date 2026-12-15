# syntax=docker/dockerfile:1

# ---------- Étape 1 : compiler, avec le JDK ----------
FROM eclipse-temurin:25-jdk AS build
WORKDIR /workspace

# Les dépendances d'abord : cette couche ne change que si le pom.xml change.
COPY mvnw pom.xml lombok.config ./
COPY .mvn .mvn
RUN ./mvnw --batch-mode --quiet dependency:go-offline

# Le code ensuite : il change à chaque commit.
COPY src src
RUN ./mvnw --batch-mode --quiet package -DskipTests

# Le jar découpé en quatre dossiers, du plus stable au plus changeant.
RUN java -Djarmode=tools -jar target/forge-0.1.0-SNAPSHOT.jar extract --layers --application-filename forge.jar --destination extracted

# ---------- Étape 2 : exécuter, avec le JRE seul ----------
FROM eclipse-temurin:25-jre

# Un utilisateur sans droits, pour ne pas tourner en root.
RUN useradd --system --no-create-home --uid 10001 forge
WORKDIR /app

# Une couche par dossier : une nouvelle version ne change que la dernière.
COPY --from=build /workspace/extracted/dependencies/ ./
COPY --from=build /workspace/extracted/spring-boot-loader/ ./
COPY --from=build /workspace/extracted/snapshot-dependencies/ ./
COPY --from=build /workspace/extracted/application/ ./

USER forge
EXPOSE 8090

# Le tas peut prendre 75 % de la mémoire du conteneur, au lieu de 25 %.
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75"

# La forme exec : Java est le PID 1, il reçoit SIGTERM et s'arrête proprement.
ENTRYPOINT ["java", "-jar", "forge.jar"]
