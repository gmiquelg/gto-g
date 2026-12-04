# Build stage: compiles the application with Maven. Tests are not run here because they need the
# "db-test" database; run them with `mvn verify` (see README).
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
RUN mvn -B -q package -DskipTests -Dspotless.skip=true

# Runtime stage: JRE only, non-root user.
FROM eclipse-temurin:21-jre AS production
RUN useradd --system --create-home appuser
WORKDIR /app
COPY --from=build /app/target/gtog-backend.jar app.jar
USER appuser
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
