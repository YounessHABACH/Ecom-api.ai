# syntax=docker/dockerfile:1

# ---------------------------------------------------------------------------
# Stage 1: build the jar with the Maven wrapper on a full JDK
# ---------------------------------------------------------------------------
FROM eclipse-temurin:21-jdk-noble AS build
WORKDIR /workspace

# Without unzip the Maven wrapper falls back to the .tar.gz download, which fails
# the SHA-256 pinned for the .zip in maven-wrapper.properties.
RUN apt-get update \
 && apt-get install -y --no-install-recommends unzip \
 && rm -rf /var/lib/apt/lists/*

# Wrapper and pom first: dependency downloads stay cached until pom.xml changes.
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN --mount=type=cache,target=/root/.m2 \
    chmod +x mvnw && ./mvnw -B -q dependency:go-offline

COPY src/ src/

# Tests are skipped here because they need Docker (Testcontainers), which a
# build container doesn't have. Run `./mvnw verify` in CI before building the image.
RUN --mount=type=cache,target=/root/.m2 \
    ./mvnw -B -q package -DskipTests \
 && cp target/ecom-api-*.jar app.jar \
 && java -Djarmode=tools -jar app.jar extract --layers --launcher --destination extracted

# ---------------------------------------------------------------------------
# Stage 2: run on a JRE only, as a non-root user
# ---------------------------------------------------------------------------
FROM eclipse-temurin:21-jre-noble

# curl is used by the HEALTHCHECK only.
RUN apt-get update \
 && apt-get install -y --no-install-recommends curl \
 && rm -rf /var/lib/apt/lists/*

# Fixed ids, so volume permissions and Kubernetes runAsUser stay predictable.
RUN groupadd --system --gid 10001 app \
 && useradd --system --uid 10001 --gid app --no-create-home --shell /usr/sbin/nologin app

WORKDIR /app

# One layer per change frequency: dependencies change rarely, application code often.
COPY --from=build /workspace/extracted/dependencies/ ./
COPY --from=build /workspace/extracted/spring-boot-loader/ ./
COPY --from=build /workspace/extracted/snapshot-dependencies/ ./
COPY --from=build /workspace/extracted/application/ ./

USER app:app

# Size the heap from the container memory limit and restart cleanly on OOM
# instead of running in a broken state. Override or extend with JAVA_OPTS.
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75.0 -XX:+ExitOnOutOfMemoryError" \
    JAVA_OPTS=""

EXPOSE 8080

# Reports unhealthy when the app or its database connection is down.
HEALTHCHECK --interval=30s --timeout=5s --start-period=60s --retries=3 \
    CMD curl -fsS http://localhost:8080/actuator/health || exit 1

# exec makes java PID 1, so it receives SIGTERM and shuts down gracefully.
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS org.springframework.boot.loader.launch.JarLauncher"]
