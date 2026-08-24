# --- Build stage -----------------------------------------------------------
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app

# Cache dependencies separately from source for faster rebuilds
COPY pom.xml .
RUN mvn -B -q dependency:go-offline

COPY src ./src
RUN mvn -B -q -DskipTests clean package

# --- Runtime stage -----------------------------------------------------------
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

RUN addgroup -S scoreverse && adduser -S scoreverse -G scoreverse
COPY --from=build /app/target/scoreverse-backend-*.jar app.jar
RUN chown -R scoreverse:scoreverse /app
USER scoreverse

# Render injects $PORT at runtime; application.yml binds server.port to it.
EXPOSE 8080

ENTRYPOINT ["sh", "-c", "java -XX:MaxRAMPercentage=75 -jar app.jar"]
