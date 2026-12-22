# Stage 1: Build JAR with Maven & Java 21
FROM eclipse-temurin:21-jdk-alpine AS build
WORKDIR /app

COPY pom.xml .
COPY .mvn .mvn
COPY mvnw .
RUN chmod +x mvnw && ./mvnw dependency:go-offline -B

COPY src src
RUN ./mvnw clean package -DskipTests -B

# Stage 2: Minimal non-root runtime image
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

RUN addgroup -S jobconnect && adduser -S jobconnect -G jobconnect \
    && mkdir -p /app/uploads && chown -R jobconnect:jobconnect /app

COPY --from=build /app/target/*.jar app.jar
RUN chown jobconnect:jobconnect app.jar

USER jobconnect
EXPOSE 8080

ENV JAVA_OPTS="-XX:+UseContainerSupport -XX:MaxRAMPercentage=65.0 -XX:+UseSerialGC -Xss256k"

HEALTHCHECK --interval=30s --timeout=5s --start-period=60s --retries=3 \
  CMD sh -c 'wget -qO- "http://localhost:${PORT:-8080}/actuator/health" || exit 1'

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar app.jar"]
