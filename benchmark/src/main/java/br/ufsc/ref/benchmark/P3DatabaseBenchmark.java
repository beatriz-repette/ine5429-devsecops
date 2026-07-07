package br.ufsc.ref.benchmark;

import br.ufsc.ref.core.RefCoreApplication;
import br.ufsc.ref.core.application.AtoSubmissionService;
import br.ufsc.ref.core.application.DadosDoAto;
import br.ufsc.ref.core.application.ParticipanteInput;
import br.ufsc.ref.core.domain.model.Serventia;
import br.ufsc.ref.core.domain.repository.ServentiaRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * P3 end-to-end <b>com persistência real</b> em Postgres.
 *
 * <p>Diferente do P3 do {@link BenchmarkRunner} (que mede só a parte
 * criptográfica), este runner conecta a um Postgres real, inicializa o schema
 * com Flyway e mede o {@code AtoSubmissionService.submeter()} completo:
 * serialização → SHA-256 → keygen Ed25519 → emissão do OTC → verificação →
 * INSERT em {@code atos_registrais} → trigger de hash-chain que popula
 * {@code trilha_auditoria}.</p>
 *
 * <p>O serviço real gera a chave efêmera a cada chamada (semântica OTC-D);
 * não há variante de pool (OTC-B) no fluxo de produção, por isso medimos
 * apenas a estratégia real.</p>
 *
 * <p>A conexão é configurável por propriedades de sistema ({@code -Dp3.db.url},
 * {@code -Dp3.db.user}, {@code -Dp3.db.pass}); por padrão aponta para
 * {@code jdbc:postgresql://localhost:5432/ref_poc}. O container Postgres é
 * gerido externamente (CLI do Docker) — ver {@code run-p3-db-benchmark.sh}.
 * Optou-se por não usar Testcontainers porque o docker-java embarcado neste
 * ambiente negocia a API Docker 1.32, rejeitada pelo daemon (mín. 1.40).</p>
 */
public final class P3DatabaseBenchmark {

    private static final int WARMUP = 50;
    private static final int ITERS  = 500;

    private static final String DEFAULT_URL  = "jdbc:postgresql://localhost:5432/ref_poc";
    private static final String DEFAULT_USER = "ref";
    private static final String DEFAULT_PASS = "ref";

    public record P3DbStat(String estrategia, double mediaMs, double p50Ms,
                           double p95Ms, double p99Ms, double atosPorSeg) {}

    public static void main(String[] args) throws Exception {
        System.out.println("╔══════════════════════════════════════════════════════════╗");
        System.out.println("║   P3 End-to-End com Postgres real                         ║");
        System.out.println("╚══════════════════════════════════════════════════════════╝");

        String url  = System.getProperty("p3.db.url",  DEFAULT_URL);
        String user = System.getProperty("p3.db.user", DEFAULT_USER);
        String pass = System.getProperty("p3.db.pass", DEFAULT_PASS);
        System.out.println("[P3-DB] Conectando em: " + url);

        // Passados como ARGUMENTOS de linha de comando (--prop=val): a fonte
        // "command line args" tem precedência sobre o application.yml empacotado
        // do ref-core. Usar SpringApplicationBuilder.properties() NÃO funcionaria
        // aqui — vira "default properties" (menor precedência) e o application.yml
        // (localhost:5432) venceria, conectando no Postgres errado.
        ConfigurableApplicationContext ctx = new SpringApplicationBuilder(RefCoreApplication.class)
                .web(WebApplicationType.NONE)
                .bannerMode(org.springframework.boot.Banner.Mode.OFF)
                .run(
                        "--spring.datasource.url=" + url,
                        "--spring.datasource.username=" + user,
                        "--spring.datasource.password=" + pass,
                        "--spring.jpa.hibernate.ddl-auto=validate",
                        "--spring.flyway.enabled=true",
                        "--logging.level.root=WARN"
                );

        try {
            AtoSubmissionService svc = ctx.getBean(AtoSubmissionService.class);
            ServentiaRepository serventiaRepo = ctx.getBean(ServentiaRepository.class);

            // Semeia uma serventia para os atos
            Serventia s = new Serventia();
            s.setCns("999999");
            s.setNome("Cartório Benchmark");
            s.setMunicipio("Florianópolis");
            s.setUf("SC");
            serventiaRepo.save(s);
            UUID serventiaId = s.getId();
            System.out.println("[P3-DB] Serventia semeada: " + serventiaId);

            System.out.println("[P3-DB] Warmup (" + WARMUP + " submissões)...");
            for (int i = 0; i < WARMUP; i++) submitOne(svc, serventiaId, i);

            System.out.println("[P3-DB] Medindo " + ITERS + " submissões end-to-end...");
            long[] times = new long[ITERS];
            for (int i = 0; i < ITERS; i++) {
                long t0 = System.nanoTime();
                submitOne(svc, serventiaId, WARMUP + i);
                times[i] = System.nanoTime() - t0;
            }

            P3DbStat stat = stat("OTC-D (DB)", times);
            printTable(stat);
            mergeIntoJson(stat);

        } finally {
            ctx.close();
        }
    }

    /** Uma submissão completa; varia livro/folha/termo para registros distintos. */
    private static void submitOne(AtoSubmissionService svc, UUID serventiaId, int seq) {
        DadosDoAto dados = new DadosDoAto(
                serventiaId,
                "NASCIMENTO",
                "A",
                String.valueOf(seq),     // folha (VARCHAR(10))
                String.valueOf(seq),     // termo (VARCHAR(10))
                LocalDate.of(2024, 6, 9),
                "12345678901",
                List.of(
                        new ParticipanteInput("REGISTRADO", "Registrado Bench", "11111111111",
                                LocalDate.of(2024, 6, 9)),
                        new ParticipanteInput("MAE", "Mãe Bench", "22222222222",
                                LocalDate.of(1990, 1, 1))));
        svc.submeter(dados);
    }

    private static P3DbStat stat(String estrategia, long[] nanos) {
        long[] sorted = nanos.clone();
        Arrays.sort(sorted);
        long sum = 0;
        for (long n : nanos) sum += n;
        double meanMs = (double) sum / nanos.length / 1_000_000.0;
        double atosPorSeg = meanMs > 0 ? 1000.0 / meanMs : 0;
        return new P3DbStat(estrategia, meanMs,
                pctMs(sorted, 0.50), pctMs(sorted, 0.95), pctMs(sorted, 0.99), atosPorSeg);
    }

    private static double pctMs(long[] sorted, double p) {
        int idx = (int) Math.ceil(p * sorted.length) - 1;
        idx = Math.max(0, Math.min(idx, sorted.length - 1));
        return sorted[idx] / 1_000_000.0;
    }

    private static void printTable(P3DbStat s) {
        System.out.println("\n=== P3-DB: Fluxo End-to-End com Persistência (Postgres) ===");
        System.out.println("Estratégia  | Média(ms) | p50(ms) | p95(ms) | p99(ms) | Atos/s");
        System.out.println("------------|-----------|---------|---------|---------|-------");
        System.out.printf("%-11s | %9.2f | %7.2f | %7.2f | %7.2f | %6.0f%n",
                s.estrategia(), s.mediaMs(), s.p50Ms(), s.p95Ms(), s.p99Ms(), s.atosPorSeg());
    }

    /** Lê o benchmark_results.json existente e adiciona/atualiza a chave "p3_db". */
    @SuppressWarnings("unchecked")
    private static void mergeIntoJson(P3DbStat stat) throws Exception {
        Path outDir = Path.of("resultados");
        if (Files.isDirectory(Path.of("benchmark"))) {
            outDir = Path.of("benchmark", "resultados");
        }
        Files.createDirectories(outDir);
        Path jsonPath = outDir.resolve("benchmark_results.json");

        ObjectMapper mapper = new ObjectMapper();
        Map<String, Object> root;
        if (Files.exists(jsonPath)) {
            root = mapper.readValue(jsonPath.toFile(),
                    new TypeReference<LinkedHashMap<String, Object>>() {});
        } else {
            root = new LinkedHashMap<>();
        }

        List<Map<String, Object>> p3db = new ArrayList<>();
        Map<String, Object> entry = new LinkedHashMap<>();
        entry.put("estrategia", stat.estrategia());
        entry.put("mediaMs", stat.mediaMs());
        entry.put("p50Ms", stat.p50Ms());
        entry.put("p95Ms", stat.p95Ms());
        entry.put("p99Ms", stat.p99Ms());
        entry.put("atosPorSeg", stat.atosPorSeg());
        p3db.add(entry);
        root.put("p3_db", p3db);

        mapper.writerWithDefaultPrettyPrinter().writeValue(jsonPath.toFile(), root);
        System.out.println("\nResultados atualizados em: " + jsonPath.toAbsolutePath());
    }
}
