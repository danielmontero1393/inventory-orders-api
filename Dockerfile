# syntax=docker/dockerfile:1

# ---- Stage 1: compile and package the application ----
# The official Maven image already contains Maven and a JDK, so the build downloads only the dependencies.
# "noble" pins the operating system to Ubuntu 24.04 LTS, so a new Ubuntu release cannot change the build.
FROM maven:3.10-eclipse-temurin-21-noble AS build
WORKDIR /workspace

# Copy only pom.xml first and resolve dependencies.
# Docker caches this layer, so dependencies are downloaded again only when pom.xml changes.
COPY pom.xml ./
RUN mvn -B -q dependency:go-offline

# Tests run in CI, where Docker is available for Testcontainers; here we only package.
COPY src/ src/
RUN mvn -B -q package -DskipTests

# Split the jar into layers ordered from least to most frequently changed.
RUN cp target/*.jar application.jar && java -Djarmode=tools -jar application.jar extract --layers --destination extracted

# ---- Stage 2: the image that actually runs ----
# Only a Java runtime: no compiler, no Maven, no source code.
FROM eclipse-temurin:21-jre-noble
LABEL org.opencontainers.image.title="inventory-orders-api" \
      org.opencontainers.image.source="https://github.com/danielmontero1393/inventory-orders-api" \
      org.opencontainers.image.licenses="MIT"

# Run as an unprivileged user, so a compromised application cannot act as root inside the container.
RUN useradd --system --uid 10001 --no-create-home --shell /usr/sbin/nologin app
WORKDIR /application

# One layer per group. Rebuilding after a code change replaces only the last, small layer.
COPY --from=build /workspace/extracted/dependencies/ ./
COPY --from=build /workspace/extracted/spring-boot-loader/ ./
COPY --from=build /workspace/extracted/snapshot-dependencies/ ./
COPY --from=build /workspace/extracted/application/ ./

USER app
EXPOSE 8080

# Healthy once the application reports it is ready to receive traffic.
# Uses bash's built-in TCP support, so the image needs no extra tools such as curl.
HEALTHCHECK --interval=10s --timeout=3s --start-period=40s --retries=5 \
  CMD bash -c 'exec 3<>/dev/tcp/127.0.0.1/8080 && printf "GET /actuator/health/readiness HTTP/1.0\r\nHost: localhost\r\n\r\n" >&3 && grep -q "\"status\":\"UP\"" <&3'

# Use up to 75% of the container's memory for the Java heap.
# The exec form makes Java the main process, so it receives the stop signal and shuts down cleanly.
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-jar", "application.jar"]
