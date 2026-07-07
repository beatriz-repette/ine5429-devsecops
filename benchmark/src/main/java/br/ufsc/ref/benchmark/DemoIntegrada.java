package br.ufsc.ref.benchmark;

import br.ufsc.ref.core.RefCoreApplication;
import br.ufsc.ref.core.application.AtoComOtc;
import br.ufsc.ref.core.application.AtoSubmissionService;
import br.ufsc.ref.core.application.CanonicalAto;
import br.ufsc.ref.core.application.DadosDoAto;
import br.ufsc.ref.core.application.ParticipanteInput;
import br.ufsc.ref.core.domain.model.AtoRegistral;
import br.ufsc.ref.core.domain.model.Averbacao;
import br.ufsc.ref.core.domain.model.Serventia;
import br.ufsc.ref.core.domain.model.TrilhaAuditoria;
import br.ufsc.ref.core.domain.repository.AverbacaoRepository;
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
import java.security.MessageDigest;
import java.time.Duration;
import java.time.LocalDate;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Scanner;
import java.util.Set;
import java.util.UUID;

/**
 * Demo integrada ponta a ponta da PoC OTC-REF.
 *
 * <p>Fluxo quando há averbação: IA → ato → OTC → averbação vinculada → trilha.<br>
 * Fluxo sem averbação:          ato → OTC → trilha.</p>
 *
 * <p>Parâmetros de sistema:
 * <ul>
 *   <li>{@code demo.tipo}       — tipo do ato registral (padrão: NASCIMENTO)</li>
 *   <li>{@code demo.texto}      — texto da averbação a classificar (opcional)</li>
 *   <li>{@code demo.interativo} — aguarda ENTER entre passos (padrão: true)</li>
 * </ul>
 */
public final class DemoIntegrada {

    private static final Set<String> TIPOS_VALIDOS = Set.of(
            "NASCIMENTO", "CASAMENTO", "OBITO", "RECONHECIMENTO_FILIACAO", "ADOCAO");

    private static final Scanner STDIN = new Scanner(System.in);
    private static boolean interativo;

    public static void main(String[] args) throws Exception {
        String iaUrl   = System.getProperty("ia.url",          "http://ia:8000");
        String texto   = System.getProperty("demo.texto",      "");
        String tipoAto = System.getProperty("demo.tipo",       "NASCIMENTO").toUpperCase();
        String dbUrl   = System.getProperty("p3.db.url",       "jdbc:postgresql://localhost:5432/ref_poc");
        String dbUser  = System.getProperty("p3.db.user",      "ref");
        String dbPass  = System.getProperty("p3.db.pass",      "ref");
        interativo     = Boolean.parseBoolean(System.getProperty("demo.interativo", "true"));

        if (!TIPOS_VALIDOS.contains(tipoAto)) {
            System.err.println("Tipo de ato inválido: " + tipoAto);
            System.err.println("Valores aceitos: " + TIPOS_VALIDOS);
            System.exit(1);
        }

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
            AtoSubmissionService      svc          = ctx.getBean(AtoSubmissionService.class);
            ServentiaRepository       serventiaRepo = ctx.getBean(ServentiaRepository.class);
            TrilhaAuditoriaRepository trilhaRepo    = ctx.getBean(TrilhaAuditoriaRepository.class);
            AverbacaoRepository       avRepo        = ctx.getBean(AverbacaoRepository.class);

            Serventia s = serventiaRepo.findByCns("123456").orElseGet(() -> {
                Serventia nova = new Serventia();
                nova.setCns("123456");
                nova.setNome("Cartório da Demonstração");
                nova.setMunicipio("Florianópolis");
                nova.setUf("SC");
                return serventiaRepo.save(nova);
            });
            UUID serventiaId = s.getId();

            // ── Cabeçalho ───────────────────────────────────────────────────
            linha();
            System.out.println("  DEMO INTEGRADA — PoC OTC-REF");
            linha();
            System.out.println("  Serventia   : " + s.getNome() + " (CNS " + s.getCns() + ")");
            System.out.println("  Tipo de ato : " + tipoAto);
            if (!texto.isBlank())
                System.out.println("  Averbação   : \"" + texto + "\"");
            System.out.println();
            aguardar("Pressione ENTER para iniciar");

            // ── Passo 1: aval da IA — só existe para averbações ─────────────
            Map<String, Object> veredito = null;
            boolean baixoRisco = true;
            if (!texto.isBlank()) {
                passo("1", "Classificação de risco pela IA");
                System.out.println("  O texto da averbação é avaliado antes do registro.\n");
                veredito = consultarIA(iaUrl, texto);
                if (veredito == null) {
                    System.out.println("  ⚠  IA indisponível — prosseguindo sem o aval.");
                } else {
                    String classe = String.valueOf(veredito.get("classe"));
                    Object conf   = veredito.get("confianca");
                    baixoRisco    = Boolean.TRUE.equals(veredito.get("baixo_risco"));

                    System.out.println("  Classe de risco : " + classe.toUpperCase()
                            + "  (confiança " + conf + ")");

                    @SuppressWarnings("unchecked")
                    Map<String, Object> probs = (Map<String, Object>) veredito.get("probabilidades");
                    if (probs != null) {
                        probs.entrySet().stream()
                                .sorted((a, b) -> Double.compare(
                                        ((Number) b.getValue()).doubleValue(),
                                        ((Number) a.getValue()).doubleValue()))
                                .forEach(e -> {
                                    double p = ((Number) e.getValue()).doubleValue();
                                    String bar = "█".repeat((int) Math.round(p * 20));
                                    System.out.printf("    %-22s %-20s %.4f%n",
                                            e.getKey(), bar, p);
                                });
                    }

                    @SuppressWarnings("unchecked")
                    List<String> topTermos = (List<String>) veredito.get("top_termos");
                    if (topTermos != null && !topTermos.isEmpty())
                        System.out.println("\n  Termos-chave : " + topTermos);

                    System.out.println("\n  Veredito : " + (baixoRisco
                            ? "✓ BAIXO RISCO — liberação automática"
                            : "⚠ SUSPEITA — sinalizar para revisão humana"));
                }
                aguardar("\nPressione ENTER para prosseguir com o registro do ato");
            }

            // ── Passo 2: serialização canônica e hash ────────────────────────
            passo("2", "Serialização canônica e cálculo do hash");

            List<ParticipanteInput> participantes = participantesPara(tipoAto);
            DadosDoAto dados = new DadosDoAto(
                    serventiaId, tipoAto, "A", "100", "001",
                    LocalDate.of(2024, 6, 9), "12345678901", participantes);

            String canonicalJson = CanonicalAto.toPrettyString(dados);
            byte[] docHash = MessageDigest.getInstance("SHA-256")
                    .digest(CanonicalAto.toBytes(dados));

            System.out.println("  O ato e seus " + participantes.size() + " participantes são");
            System.out.println("  serializados de forma determinística; o SHA-256 desse blob");
            System.out.println("  (metadados + participantes) é o que será embutido no OTC.\n");
            System.out.println("  JSON canônico:\n");
            for (String line : canonicalJson.split("\n"))
                System.out.println("    " + line);
            System.out.println("\n  SHA-256 : " + HexFormat.of().formatHex(docHash));
            System.out.println("  (este hash será embutido no certificado X.509)");
            aguardar("\nPressione ENTER para gerar o par Ed25519 e emitir o OTC");

            // ── Passo 3: emissão do OTC e persistência ───────────────────────
            passo("3", "Emissão do OTC e persistência");
            System.out.println("  Gerando par de chaves Ed25519 efêmero...");

            AtoComOtc resultado = svc.submeter(dados);
            AtoRegistral ato = resultado.ato();

            System.out.println("  ✓ Par gerado, OTC emitido, chave privada descartada.\n");
            System.out.println("  Ato registrado  : " + ato.getId());
            System.out.println("  Tipo / Livro    : " + ato.getTipoAto() + " / " + ato.getLivro());
            System.out.println("  OTC serial      : " + ato.getOtcSerial());
            System.out.println("  OTC fingerprint : " + ato.getOtcFingerprint());
            System.out.println("  OTC docHash     : " + ato.getOtcDocHash());
            System.out.println("  Subject DN      : " + ato.getOtcSubjectDn());

            // Persiste a averbação vinculada ao ato (só se houver texto)
            if (!texto.isBlank()) {
                System.out.println();
                Averbacao av = new Averbacao();
                av.setAto(ato);
                av.setTipoAverbacao(baixoRisco ? "RETIFICACAO" : "ALTERACAO_NOME");
                av.setDescricao(texto);
                av.setOperadorCpf("12345678901");
                av.setDataAverbacao(LocalDate.of(2024, 6, 9));
                avRepo.save(av);
                System.out.println("  Averbação id    : " + av.getId());
                System.out.println("  Tipo averbação  : " + av.getTipoAverbacao());
                System.out.println("  → FK ato_id     : " + ato.getId());
            }

            aguardar("\nPressione ENTER para ver a trilha de auditoria");

            // ── Passo 4: trilha de auditoria ─────────────────────────────────
            passo("4", "Trilha de auditoria (hash-chain via trigger SQL)");
            List<TrilhaAuditoria> trilha =
                    trilhaRepo.findByServentiaIdOrderByTimestampUtcAsc(serventiaId);
            int n = trilha.size();
            if (!trilha.isEmpty()) {
                TrilhaAuditoria elo = trilha.get(n - 1);
                System.out.println("  [elo " + n + " da cadeia desta serventia]\n");
                System.out.println("  registroId : " + elo.getRegistroId());
                System.out.println("  operador   : " + elo.getOperadorCpf());
                System.out.println("  timestamp  : " + elo.getTimestampUtc());
                System.out.println("  hash ant.  : " + elo.getHashAnterior());
                System.out.println("  hash atual : " + elo.getHashAtual());

                if (n > 1) {
                    TrilhaAuditoria anterior = trilha.get(n - 2);
                    boolean encadeado = anterior.getHashAtual().equals(elo.getHashAnterior());
                    System.out.println("\n  ✓ hash_atual[elo " + (n - 1) + "] == hash_anterior[elo " + n + "]: " + encadeado);
                }
            }

            // ── Conclusão ────────────────────────────────────────────────────
            System.out.println();
            linha();
            String fluxo = (!texto.isBlank() ? "IA → " : "")
                    + "ato → OTC"
                    + (!texto.isBlank() ? " → averbação" : "")
                    + " → trilha";
            System.out.println("  ✓ Demo concluída: " + fluxo + ".");
            linha();

        } finally {
            ctx.close();
        }
    }

    /** Participantes plausíveis por tipo de ato, conforme o modelo exigido. */
    private static List<ParticipanteInput> participantesPara(String tipo) {
        LocalDate nasc = LocalDate.of(1990, 3, 15);
        return switch (tipo) {
            case "NASCIMENTO" -> List.of(
                    new ParticipanteInput("REGISTRADO", "Beatriz Alves Souza", "10120230034",
                            LocalDate.of(2024, 6, 9)),
                    new ParticipanteInput("MAE", "Carla Alves Souza", "20230034051", nasc),
                    new ParticipanteInput("PAI", "Diego Ramos Souza", "30340051062", nasc));
            case "CASAMENTO" -> List.of(
                    new ParticipanteInput("CONJUGE_1", "Eduardo Lima Costa", "40450062073", nasc),
                    new ParticipanteInput("CONJUGE_2", "Fernanda Dias Costa", "50560073084", nasc));
            case "OBITO" -> List.of(
                    new ParticipanteInput("FALECIDO", "Gabriel Nunes Prado", "60670084095",
                            LocalDate.of(1940, 2, 20)));
            case "RECONHECIMENTO_FILIACAO" -> List.of(
                    new ParticipanteInput("REGISTRADO", "Helena Prado Reis", "70780095106",
                            LocalDate.of(2015, 8, 1)),
                    new ParticipanteInput("PAI", "Igor Prado Reis", "80890106117", nasc));
            case "ADOCAO" -> List.of(
                    new ParticipanteInput("REGISTRADO", "João Vieira Melo", "90900117128",
                            LocalDate.of(2018, 11, 5)),
                    new ParticipanteInput("PAI", "Lucas Vieira Melo", "10010128139", nasc));
            default -> throw new IllegalArgumentException("Tipo sem participantes de demo: " + tipo);
        };
    }

    private static void passo(String n, String titulo) {
        int pad = Math.max(0, 44 - titulo.length());
        System.out.println("\n── Passo " + n + ": " + titulo + " " + "─".repeat(pad));
    }

    private static void aguardar(String msg) {
        if (!interativo) return;
        System.out.print(msg + " ");
        STDIN.nextLine();
    }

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
                System.out.println("  IA respondeu HTTP " + resp.statusCode());
                return null;
            }
            @SuppressWarnings("unchecked")
            Map<String, Object> m = mapper.readValue(resp.body(), Map.class);
            return m;
        } catch (Exception e) {
            System.out.println("  Falha ao consultar IA: " + e.getMessage());
            return null;
        }
    }

    private static void linha() {
        System.out.println("═".repeat(58));
    }
}
