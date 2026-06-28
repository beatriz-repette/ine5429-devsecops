package br.ufsc.ref.benchmark;

import br.ufsc.ref.core.RefCoreApplication;
import br.ufsc.ref.core.application.AtoComOtc;
import br.ufsc.ref.core.application.AtoSubmissionService;
import br.ufsc.ref.core.application.DadosDoAto;
import br.ufsc.ref.core.domain.model.AtoRegistral;
import br.ufsc.ref.core.domain.model.Serventia;
import br.ufsc.ref.core.domain.model.TrilhaAuditoria;
import br.ufsc.ref.core.domain.repository.ServentiaRepository;
import br.ufsc.ref.core.domain.repository.TrilhaAuditoriaRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.Banner;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Demo integrada ponta a ponta da PoC OTC-REF:
 *
 * <ol>
 *   <li>recebe o texto de uma averbação;</li>
 *   <li>consulta a IA (serviço HTTP) para o "aval" de risco;</li>
 *   <li>submete o ato no {@code AtoSubmissionService} (emite o OTC e persiste);</li>
 *   <li>exibe o OTC emitido e o evento gravado na trilha de auditoria.</li>
 * </ol>
 */
public final class DemoIntegrada {

    private static final String DEFAULT_TEXTO =
            "Retifica-se o prenome da registrada de \"Joao\" para \"João\", "
            + "incluindo-se o acento, por evidente erro material.";

    public static void main(String[] args) throws Exception {
        String iaUrl = System.getProperty("ia.url", "http://ia:8000");
        String texto = System.getProperty("demo.texto", DEFAULT_TEXTO);
        String dbUrl = System.getProperty("p3.db.url", "jdbc:postgresql://localhost:5432/ref_poc");
        String dbUser = System.getProperty("p3.db.user", "ref");
        String dbPass = System.getProperty("p3.db.pass", "ref");

        linha();
        System.out.println("  DEMO INTEGRADA — PoC OTC-REF");
        linha();
        System.out.println("Averbação a registrar:");
        System.out.println("  \"" + texto + "\"\n");

        // ── Passo 1: aval da IA ──────────────────────────────────────────────
        Map<String, Object> veredito = consultarIA(iaUrl, texto);
        boolean baixoRisco = true;
        if (veredito == null) {
            System.out.println("⚠  IA indisponível — prosseguindo sem o aval (modo degradado).\n");
        } else {
            String classe = String.valueOf(veredito.get("classe"));
            Object conf = veredito.get("confianca");
            baixoRisco = Boolean.TRUE.equals(veredito.get("baixo_risco"));
            System.out.println("── Aval da IA ───────────────────────────────────────");
            System.out.println("  Classe de risco : " + classe.toUpperCase()
                    + "  (confiança " + conf + ")");
            @SuppressWarnings("unchecked")
            Map<String, Object> probs = (Map<String, Object>) veredito.get("probabilidades");
            if (probs != null) {
                probs.entrySet().stream()
                        .sorted((a, b) -> Double.compare(
                                ((Number) b.getValue()).doubleValue(),
                                ((Number) a.getValue()).doubleValue()))
                        .forEach(e -> System.out.printf("    %-22s %s%n", e.getKey(), e.getValue()));
            }
            System.out.println("  Veredito        : "
                    + (baixoRisco ? "✓ BAIXO RISCO — liberação automática"
                                  : "⚠ SUSPEITA — sinalizar para revisão humana"));
            System.out.println();
        }

        // ── Passos 2-4: submeter o ato e mostrar OTC + trilha ────────────────
        ConfigurableApplicationContext ctx = new SpringApplicationBuilder(RefCoreApplication.class)
                .web(WebApplicationType.NONE)
                .bannerMode(Banner.Mode.OFF)
                .run(
                        "--spring.datasource.url=" + dbUrl,
                        "--spring.datasource.username=" + dbUser,
                        "--spring.datasource.password=" + dbPass,
                        "--spring.jpa.hibernate.ddl-auto=validate",
                        "--spring.flyway.enabled=true",
                        "--logging.level.root=WARN"
                );
        try {
            AtoSubmissionService svc = ctx.getBean(AtoSubmissionService.class);
            ServentiaRepository serventiaRepo = ctx.getBean(ServentiaRepository.class);
            TrilhaAuditoriaRepository trilhaRepo = ctx.getBean(TrilhaAuditoriaRepository.class);

            Serventia s = new Serventia();
            s.setCns("123456");
            s.setNome("Cartório da Demonstração");
            s.setMunicipio("Florianópolis");
            s.setUf("SC");
            serventiaRepo.save(s);
            UUID serventiaId = s.getId();

            DadosDoAto dados = new DadosDoAto(
                    serventiaId, "NASCIMENTO", "A", "100", "001",
                    LocalDate.of(2024, 6, 9), "12345678901");

            System.out.println("── Submissão do ato ─────────────────────────────────");
            AtoComOtc resultado = svc.submeter(dados);
            AtoRegistral ato = resultado.ato();
            System.out.println("  Ato registrado  : " + ato.getId());
            System.out.println("  Tipo / Livro    : " + ato.getTipoAto() + " / " + ato.getLivro());
            System.out.println("  OTC serial      : " + ato.getOtcSerial());
            System.out.println("  OTC fingerprint : " + ato.getOtcFingerprint());
            System.out.println("  OTC docHash     : " + ato.getOtcDocHash());
            System.out.println("  Subject DN      : " + ato.getOtcSubjectDn());
            System.out.println();

            System.out.println("── Trilha de auditoria (hash-chain via trigger) ─────");
            List<TrilhaAuditoria> trilha =
                    trilhaRepo.findByServentiaIdOrderByTimestampUtcAsc(serventiaId);
            for (TrilhaAuditoria t : trilha) {
                System.out.println("  Evento registroId=" + t.getRegistroId()
                        + " operador=" + t.getOperadorCpf()
                        + " ts=" + t.getTimestampUtc());
            }
            System.out.println();
            linha();
            System.out.println("  ✓ Demo concluída: IA → ato → OTC → trilha.");
            linha();
        } finally {
            ctx.close();
        }
    }

    /** POST {iaUrl}/classificar com {"texto": ...}; null se a IA não responder. */
    private static Map<String, Object> consultarIA(String iaUrl, String texto) {
        try {
            ObjectMapper mapper = new ObjectMapper();
            String body = mapper.writeValueAsString(Map.of("texto", texto));
            HttpClient client = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(5)).build();
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(iaUrl + "/classificar"))
                    .timeout(Duration.ofSeconds(10))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();
            HttpResponse<String> resp = client.send(req, HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() != 200) {
                System.out.println("IA respondeu HTTP " + resp.statusCode());
                return null;
            }
            @SuppressWarnings("unchecked")
            Map<String, Object> m = mapper.readValue(resp.body(), Map.class);
            return m;
        } catch (Exception e) {
            System.out.println("Falha ao consultar IA: " + e.getMessage());
            return null;
        }
    }

    private static void linha() {
        System.out.println("═".repeat(58));
    }
}
