# syntax=docker/dockerfile:1

# Build: the Maven wrapper packages the shaded jar. Tests run in CI, not here.
FROM eclipse-temurin:25-jdk AS build
# Without unzip, mvnw fetches Maven's .tar.gz instead of the .zip whose checksum it pins, and fails.
RUN apt-get update && apt-get install -y --no-install-recommends unzip && rm -rf /var/lib/apt/lists/*
WORKDIR /build
COPY mvnw pom.xml ./
COPY .mvn/ .mvn/
RUN chmod +x mvnw && ./mvnw -B -q dependency:go-offline
COPY src/ src/
RUN ./mvnw -B -q -o package -DskipTests \
    && cp target/vigorous-clockwork-service-0.0.1-SNAPSHOT.jar /build/app.jar

# Run: a JRE and the jar, as a user without privileges.
FROM eclipse-temurin:25-jre
RUN groupadd --system vigilant && useradd --system --gid vigilant --no-create-home vigilant
WORKDIR /app
COPY --from=build /build/app.jar app.jar
USER vigilant
EXPOSE 8080
# The app refuses to start without a real key: pass VIGILANT_API_KEY at run time.
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
