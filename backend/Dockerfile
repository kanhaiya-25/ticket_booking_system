# Multi-stage build for Java backend
FROM eclipse-temurin:17-jdk-jammy AS builder

WORKDIR /app
COPY pom.xml .
COPY .mvn .mvn
COPY mvnw.cmd mvnw

# Download dependencies (cached layer)
RUN apt-get update && apt-get install -y dos2unix && dos2unix mvnw || true

# Copy source and build
COPY src ./src
RUN ./mvnw.cmd package -DskipTests -q || mvn package -DskipTests -q

# ===== Runtime stage =====
FROM eclipse-temurin:17-jre-jammy

WORKDIR /app
COPY --from=builder /app/target/*.jar app.jar

EXPOSE 8080

ENV JAVA_OPTS="-XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0 -Djava.security.egd=file:/dev/./urandom"

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
