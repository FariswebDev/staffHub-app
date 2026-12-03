# ---- Stage 1: build the jar ----
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -q -B dependency:go-offline
COPY src ./src
RUN mvn -q -B clean package -DskipTests

# ---- Stage 2: run it ----
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/target/staffhub-1.0.0.jar app.jar
# Database file location. Mount a persistent disk at /data or data is lost on redeploy.
ENV DB_PATH=/data/staffhub
EXPOSE 8080
ENTRYPOINT ["java", "-Xmx380m", "-jar", "app.jar"]
