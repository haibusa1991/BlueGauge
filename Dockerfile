FROM maven:3.9-eclipse-temurin-25 AS build
WORKDIR /workspace

COPY pom.xml ./
COPY backend/pom.xml backend/pom.xml
COPY bulletin-processing/pom.xml bulletin-processing/pom.xml
COPY backend/src/main backend/src/main
COPY bulletin-processing/src/main bulletin-processing/src/main

RUN mvn -B -pl backend -am -Dmaven.test.skip=true package

FROM eclipse-temurin:25-jre
WORKDIR /app

COPY --from=build /workspace/backend/target/bluegauge-*.jar /app/app.jar

USER 10001:10001
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
