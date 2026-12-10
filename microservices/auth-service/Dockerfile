# ---- Stage 1: build the jar with Maven (nothing is installed on your machine) ----
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
# The cache mount keeps downloaded dependencies between builds (shared by all services).
RUN --mount=type=cache,target=/root/.m2 mvn -B -q package -DskipTests

# ---- Optional stage: run the unit tests ----
# docker build --target test <service-folder>
FROM build AS test
RUN --mount=type=cache,target=/root/.m2 mvn -B test

# ---- Stage 2: small runtime image with only a JRE and the jar ----
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/target/app.jar app.jar
# Small heap (JAVA_OPTS is set in docker-compose.yml).
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar app.jar"]
