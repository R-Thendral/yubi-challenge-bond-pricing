FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
COPY tests ./tests
RUN mvn -B -q package

FROM eclipse-temurin:21-jre
COPY --from=build /app/target/bond-pricing-0.1.0.jar /app.jar
ENTRYPOINT ["java", "-jar", "/app.jar"]
