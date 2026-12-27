# Build. Tests are skipped here: they need their own Docker daemon (Testcontainers).
FROM maven:3.9-eclipse-temurin-25 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src src
RUN mvn -B -q package -DskipTests

# Run
FROM eclipse-temurin:25-jre
WORKDIR /app
RUN useradd --system --uid 10001 puphub
COPY --from=build /app/target/puphub-back-*.jar app.jar
USER puphub
# Inside a container, the API must listen on every interface to be reachable.
# It trusts the Remote-User header: only the reverse proxy may be able to call it.
ENV SERVER_ADDRESS=0.0.0.0
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
