# Imagem 'api': expõe por HTTP o fluxo de submissão de atos do ref-core
# (POST /atos → validação → OTC → gravação no Postgres).
FROM maven:3.9-eclipse-temurin-21@sha256:99e61abcff91a9b1333463bd8451fb18495d6eba9250ac66a338b518f8278320 AS build

WORKDIR /build
COPY pom.xml .
COPY ac-otc ac-otc
COPY ref-core ref-core
COPY benchmark/pom.xml benchmark/pom.xml
RUN mvn -B -q -pl ref-core -am -DskipTests package

FROM eclipse-temurin:21-jre@sha256:d77e090ae1f6970c047b443c6f0a6c1358b0426d44432bb5a7753408cd43de0d

RUN useradd --system --uid 10001 --no-create-home api
WORKDIR /app
COPY --from=build /build/ref-core/target/ref-core-1.0.0-SNAPSHOT-exec.jar app.jar

USER 10001
EXPOSE 8080
HEALTHCHECK --interval=5s --timeout=3s --start-period=20s --retries=24 \
    CMD curl -fsS http://127.0.0.1:8081/actuator/health || exit 1

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
