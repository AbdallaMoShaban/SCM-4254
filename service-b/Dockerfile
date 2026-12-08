FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
RUN mvn clean package -DskipTests

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=build /app/target/service-b-1.0.0.jar app.jar
COPY assignment-config.json /app/assignment-config.json
EXPOSE 9090
ENTRYPOINT ["java", "-jar", "app.jar"]