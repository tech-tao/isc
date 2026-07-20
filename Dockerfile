# ── Stage 1: build ──────────────────────────────────────────
FROM maven:3.9-eclipse-temurin-21 AS builder
WORKDIR /workspace
COPY pom.xml .
COPY isc-common/pom.xml isc-common/
COPY isc-pdf/pom.xml    isc-pdf/
COPY isc-rules/pom.xml  isc-rules/
COPY isc-report/pom.xml isc-report/
COPY isc-api/pom.xml    isc-api/
RUN mvn dependency:go-offline -q
COPY . .
RUN mvn package -pl isc-api -am -DskipTests -q

# ── Stage 2: run ─────────────────────────────────────────────
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=builder /workspace/isc-api/target/isc-api-*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
