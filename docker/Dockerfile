# Imagem 'app': JDK 21 + Maven + SoftHSM2. Compila o poc-otc-ref e roda os
# benchmarks (P1/P2/P3/P3-DB) e a demo integrada.
FROM maven:3.9-eclipse-temurin-21

# SoftHSM2 (HSM simulado para o P2) + libs PKCS#11
RUN apt-get update \
    && apt-get install -y --no-install-recommends softhsm2 \
    && rm -rf /var/lib/apt/lists/*

WORKDIR /app

# Build do projeto. Copiamos tudo e instalamos no repositório local da imagem;
# assim exec:java em runtime resolve ac-otc/ref-core sem rede.
COPY pom.xml .
COPY ac-otc ac-otc
COPY ref-core ref-core
COPY benchmark benchmark
RUN mvn -q -DskipTests install

COPY docker/app-entrypoint.sh /usr/local/bin/app-entrypoint.sh
RUN chmod +x /usr/local/bin/app-entrypoint.sh

ENTRYPOINT ["/usr/local/bin/app-entrypoint.sh"]
CMD ["benchmark"]
