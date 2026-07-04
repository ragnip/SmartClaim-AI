# Build context is the repo root (see docker-compose.yml) because this is a multi-module
# Maven reactor - the parent pom.xml's <modules> list must resolve against the full checkout.
FROM maven:3.9.9-eclipse-temurin-17 AS build
WORKDIR /workspace
COPY . .
RUN mvn -q -pl services/audit-service -am -DskipTests package

FROM eclipse-temurin:17-jre-jammy
WORKDIR /app
COPY --from=build /workspace/services/audit-service/target/audit-service.jar app.jar
EXPOSE 8086
ENTRYPOINT ["java", "-jar", "app.jar"]
