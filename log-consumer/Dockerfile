
FROM gradle:8.8.0-jdk17 AS build
WORKDIR /app

COPY settings.gradle.kts settings.gradle.kts

COPY log-common log-common
COPY log-producer log-producer
COPY log-consumer log-consumer

RUN gradle :log-consumer:bootJar --no-daemon

FROM eclipse-temurin:17-jre
WORKDIR /app

COPY --from=build /app/log-consumer/build/libs/*.jar app.jar

ENTRYPOINT ["java", "-jar", "app.jar"]