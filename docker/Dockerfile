# Imagem 'app': JDK 21 + Maven + SoftHSM2. Compila o poc-otc-ref e roda os
# benchmarks (P1/P2/P3/P3-DB) e a demo integrada.
FROM maven:3.9-eclipse-temurin-21@sha256:99e61abcff91a9b1333463bd8451fb18495d6eba9250ac66a338b518f8278320

# SoftHSM2 (HSM simulado para o P2) + libs PKCS#11
RUN apt-get update \
    && apt-get install -y --no-install-recommends softhsm2 \
    && rm -rf /var/lib/apt/lists/*

ENV MAVEN_OPTS="-Dmaven.repo.local=/opt/m2"
WORKDIR /app

# Build do projeto. Copiamos tudo e instalamos no repositório local da imagem;
# assim exec:java em runtime resolve ac-otc/ref-core sem rede.
COPY pom.xml .
COPY ac-otc ac-otc
COPY ref-core ref-core
COPY benchmark benchmark
RUN mvn -q -DskipTests install && chmod -R a+rwX /opt/m2 /app

COPY docker/app-entrypoint.sh /usr/local/bin/app-entrypoint.sh
RUN chmod +x /usr/local/bin/app-entrypoint.sh \
    && useradd --system --uid 10001 --create-home app

USER 10001

ENTRYPOINT ["/usr/local/bin/app-entrypoint.sh"]
CMD ["benchmark"]
