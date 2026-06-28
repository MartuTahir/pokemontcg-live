# Pokemon TCG backend — deploy image (Render web service).
# Build stage uses the JDK so we can run Maven; runtime stage drops to the JRE.
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app

# Maven wrapper + pom first so the dependency layer caches across code changes.
COPY BE/.mvn .mvn
COPY BE/mvnw BE/pom.xml ./
RUN chmod +x mvnw && ./mvnw -B -ntp dependency:go-offline

COPY BE/src src
RUN ./mvnw -B -ntp -DskipTests package

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar

# Render injects PORT, but Spring binds to 8080 by default. We expose 8080 and
# rely on Render's port detection (configurable in the service settings).
ENV SPRING_PROFILES_ACTIVE=prod
EXPOSE 8080
ENTRYPOINT ["java","-jar","/app/app.jar"]
