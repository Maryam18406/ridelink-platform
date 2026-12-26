# Step 1: build the application
FROM eclipse-temurin:17-jdk AS build
WORKDIR /app
COPY .mvn .mvn
COPY mvnw pom.xml ./
# Removes Windows line endings, which would stop the script from running
RUN sed -i 's/\r$//' mvnw && chmod +x mvnw && ./mvnw -B -q dependency:go-offline
COPY src src
# Tests run in the CI pipeline, not here
RUN ./mvnw -B -q -DskipTests package

# Step 2: a smaller image with only what is needed to run
FROM eclipse-temurin:17-jre
WORKDIR /app
RUN useradd --system ridelink && mkdir logs && chown ridelink logs
COPY --from=build /app/target/*.jar app.jar
USER ridelink
EXPOSE 8090
ENTRYPOINT ["java", "-jar", "app.jar"]
