package br.ufsc.ref.benchmark;

import br.ufsc.labrec.poc.ac.asn1.OTCObjectIdentifiers;
import br.ufsc.labrec.poc.ac.asn1.OneTimeCertificateHash;
import br.ufsc.labrec.poc.ac.ca.CAKeyMaterial;
import br.ufsc.labrec.poc.ac.ca.CASetup;
import br.ufsc.labrec.poc.ac.issuer.BCOTCIssuer;
import br.ufsc.labrec.poc.ac.issuer.OTCIssueRequest;
import br.ufsc.labrec.poc.ac.issuer.OTCIssuer;
import br.ufsc.ref.core.application.DadosDoAto;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.bouncycastle.asn1.ASN1OctetString;
import org.bouncycastle.asn1.ASN1Primitive;
import org.bouncycastle.jce.provider.BouncyCastleProvider;

import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.KeyStore;
import java.security.MessageDigest;
import java.security.Provider;
import java.security.Security;
import java.security.Signature;
import java.security.cert.X509Certificate;
import java.security.spec.AlgorithmParameterSpec;
import java.security.spec.ECGenParameterSpec;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

/**
 * Benchmark de desempenho criptográfico da PoC OTC-REF.
 *
 * <p>Mede três cenários, com medição manual via {@link System#nanoTime()}
 * (sem JMH):</p>
 * <ul>
 *   <li><b>P1</b> — operações em memória pura (replica a Tabela I de
 *       Mayr et al., 2024);</li>
 *   <li><b>P2</b> — mesmas operações via SoftHSM2 (overhead de HSM);</li>
 *   <li><b>P3</b> — fluxo de emissão de OTC (parte criptográfica do
 *       {@code AtoSubmissionService}, sem persistência).</li>
 * </ul>
 */
public final class BenchmarkRunner {

    // ── Parâmetros de medição ────────────────────────────────────────────────
    private static final int WARMUP   = 200;
    private static final int ITERS    = 1000;
    private static final int P3_WARMUP = 50;
    private static final int P3_ITERS  = 500;

    /** Dados a assinar: 256 bytes fixos (simula um digest SHA-256). */
    private static final byte[] DATA = new byte[256];
    static {
        for (int i = 0; i < DATA.length; i++) DATA[i] = (byte) (i & 0xFF);
    }

    private static final String SHA256_OID = "2.16.840.1.101.3.4.2.1";
    private static final String SOFTHSM_LIB =
            "/usr/lib/x86_64-linux-gnu/softhsm/libsofthsm2.so";
    private static final String SOFTHSM_PIN = "1234";

    /** Sumidouro para impedir que o JIT elimine operações "sem efeito". */
    private static volatile long blackhole = 0L;

    static {
        if (Security.getProvider(BouncyCastleProvider.PROVIDER_NAME) == null) {
            Security.addProvider(new BouncyCastleProvider());
        }
    }

    public static void main(String[] args) throws Exception {
        System.out.println("╔══════════════════════════════════════════════════════════╗");
        System.out.println("║   Benchmark de Desempenho Criptográfico — PoC OTC-REF      ║");
        System.out.println("╚══════════════════════════════════════════════════════════╝");

        Map<String, Object> resultados = new LinkedHashMap<>();

        List<P1Stat> p1 = runP1();
        resultados.put("p1", p1);

        List<P2Stat> p2 = runP2(p1);
        resultados.put("p2", p2);

        List<P3Stat> p3 = runP3();
        resultados.put("p3", p3);

        // ── Persiste JSON ────────────────────────────────────────────────────
        Path outDir = Path.of("resultados");
        if (Files.isDirectory(Path.of("benchmark"))) {
            outDir = Path.of("benchmark", "resultados");
        }
        Files.createDirectories(outDir);
        Path jsonPath = outDir.resolve("benchmark_results.json");
        new ObjectMapper().writerWithDefaultPrettyPrinter()
                .writeValue(jsonPath.toFile(), resultados);
        System.out.println("\nResultados salvos em: " + jsonPath.toAbsolutePath());
    }

    // ════════════════════════════════════════════════════════════════════════
    //  P1 — Operações em memória pura
    // ════════════════════════════════════════════════════════════════════════

    private record AlgoSpec(String label, String kpgAlgo,
                            AlgorithmParameterSpec params, Integer keySize,
                            String sigAlgo) {}

    public record P1Stat(String algoritmo, String op,
                         double mediaUs, double p50Us, double p95Us, double p99Us) {}

    private static List<P1Stat> runP1() throws Exception {
        List<AlgoSpec> algos = List.of(
                new AlgoSpec("Ed25519",    "Ed25519", null,
                        null, "Ed25519"),
                new AlgoSpec("ECDSA-P256", "EC",      new ECGenParameterSpec("secp256r1"),
                        null, "SHA256withECDSA"),
                new AlgoSpec("RSA-2048",   "RSA",     null,
                        2048, "SHA256withRSA"),
                new AlgoSpec("RSA-3072",   "RSA",     null,
                        3072, "SHA256withRSA")
        );

        List<P1Stat> stats = new ArrayList<>();
        for (AlgoSpec a : algos) {
            // KEYGEN
            System.out.println("[P1] Medindo " + a.label() + " KEYGEN...");
            long[] keygen = measure(() -> {
                KeyPair kp = newKpg(a, "BC").generateKeyPair();
                blackhole += kp.getPublic().hashCode();
            }, WARMUP, ITERS);
            stats.add(stats("P1", a.label(), "KEYGEN", keygen));

            // Par fixo para SIGN/VERIFY
            KeyPair pair = newKpg(a, "BC").generateKeyPair();
            Signature signer = Signature.getInstance(a.sigAlgo(), "BC");
            byte[] sig = sign(signer, pair, DATA);

            System.out.println("[P1] Medindo " + a.label() + " SIGN...");
            long[] signTimes = measure(() -> {
                byte[] s = sign(signer, pair, DATA);
                blackhole += s[0];
            }, WARMUP, ITERS);
            stats.add(stats("P1", a.label(), "SIGN", signTimes));

            System.out.println("[P1] Medindo " + a.label() + " VERIFY...");
            Signature verifier = Signature.getInstance(a.sigAlgo(), "BC");
            long[] verifyTimes = measure(() -> {
                verifier.initVerify(pair.getPublic());
                verifier.update(DATA);
                if (verifier.verify(sig)) blackhole++;
            }, WARMUP, ITERS);
            stats.add(stats("P1", a.label(), "VERIFY", verifyTimes));
        }

        printP1Table(stats);
        return stats;
    }

    private static KeyPairGenerator newKpg(AlgoSpec a, String provider) throws Exception {
        KeyPairGenerator kpg = (provider != null)
                ? KeyPairGenerator.getInstance(a.kpgAlgo(), provider)
                : KeyPairGenerator.getInstance(a.kpgAlgo());
        if (a.params() != null) kpg.initialize(a.params());
        else if (a.keySize() != null) kpg.initialize(a.keySize());
        return kpg;
    }

    private static byte[] sign(Signature signer, KeyPair pair, byte[] data) {
        try {
            signer.initSign(pair.getPrivate());
            signer.update(data);
            return signer.sign();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private static void printP1Table(List<P1Stat> stats) {
        System.out.println("\n=== P1: Operações em Memória Pura ===");
        System.out.println("Algoritmo    | Op      | Média(µs) | p50(µs) | p95(µs) | p99(µs)");
        System.out.println("-------------|---------|-----------|---------|---------|--------");
        for (P1Stat s : stats) {
            System.out.printf("%-12s | %-7s | %9.1f | %7.1f | %7.1f | %7.1f%n",
                    s.algoritmo(), s.op(), s.mediaUs(), s.p50Us(), s.p95Us(), s.p99Us());
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    //  P2 — Operações via SoftHSM2 (PKCS#11)
    // ════════════════════════════════════════════════════════════════════════

    public record P2Stat(String algoritmo, String op,
                         Double memUs, Double hsmUs, String overhead) {}

    private static List<P2Stat> runP2(List<P1Stat> p1) {
        System.out.println("\n--- Inicializando SoftHSM2 (PKCS#11) ---");
        Provider hsm;
        try {
            hsm = initSoftHSM();
        } catch (Throwable t) {
            System.out.println("AVISO: não foi possível inicializar o SoftHSM2 — "
                    + "pulando P2. Causa: " + t.getMessage());
            System.out.println("Dica: defina SOFTHSM2_CONF antes de rodar o benchmark.");
            return List.of();
        }

        List<P2Stat> stats = new ArrayList<>();

        // ECDSA P-256
        measureHsmPair(hsm, "ECDSA-P256", "EC", new ECGenParameterSpec("secp256r1"),
                null, "SHA256withECDSA", p1, stats);
        // RSA-2048
        measureHsmPair(hsm, "RSA-2048", "RSA", null, 2048,
                "SHA256withRSA", p1, stats);
        // Ed25519 via PKCS#11: tentativa best-effort
        try {
            System.out.println("[P2] Tentando Ed25519 KEYGEN via PKCS#11...");
            KeyPairGenerator kpg = KeyPairGenerator.getInstance("Ed25519", hsm);
            kpg.generateKeyPair();
            // Se chegou aqui, é suportado — mede normalmente
            measureHsmPair(hsm, "Ed25519", "Ed25519", null, null,
                    "Ed25519", p1, stats);
        } catch (Throwable t) {
            System.out.println("[P2] Ed25519 via PKCS#11 não suportado: " + t.getMessage());
            stats.add(new P2Stat("Ed25519", "KEYGEN", null, null, "N/A"));
            stats.add(new P2Stat("Ed25519", "SIGN", null, null, "N/A"));
        }

        printP2Table(stats);
        return stats;
    }

    /** Mede KEYGEN e SIGN de um algoritmo no HSM e compara com o baseline em memória. */
    private static void measureHsmPair(Provider hsm, String label, String kpgAlgo,
                                       AlgorithmParameterSpec params, Integer keySize,
                                       String sigAlgo, List<P1Stat> p1, List<P2Stat> out) {
        try {
            // KEYGEN no HSM
            System.out.println("[P2] Medindo " + label + " KEYGEN (HSM)...");
            long[] keygen = measure(() -> {
                KeyPairGenerator kpg = KeyPairGenerator.getInstance(kpgAlgo, hsm);
                if (params != null) kpg.initialize(params);
                else if (keySize != null) kpg.initialize(keySize);
                KeyPair kp = kpg.generateKeyPair();
                blackhole += kp.getPublic().hashCode();
            }, WARMUP, ITERS);
            out.add(p2Stat(label, "KEYGEN", keygen, p1));

            // SIGN no HSM (reusa um par gerado no token)
            System.out.println("[P2] Medindo " + label + " SIGN (HSM)...");
            KeyPairGenerator kpg = KeyPairGenerator.getInstance(kpgAlgo, hsm);
            if (params != null) kpg.initialize(params);
            else if (keySize != null) kpg.initialize(keySize);
            KeyPair pair = kpg.generateKeyPair();
            Signature signer = Signature.getInstance(sigAlgo, hsm);
            long[] signTimes = measure(() -> {
                signer.initSign(pair.getPrivate());
                signer.update(DATA);
                byte[] s = signer.sign();
                blackhole += s[0];
            }, WARMUP, ITERS);
            out.add(p2Stat(label, "SIGN", signTimes, p1));

        } catch (Throwable t) {
            System.out.println("[P2] Falha medindo " + label + ": " + t.getMessage());
            out.add(new P2Stat(label, "KEYGEN", null, null, "N/A"));
            out.add(new P2Stat(label, "SIGN", null, null, "N/A"));
        }
    }

    /** Combina o tempo de HSM com o baseline de memória (mesmo algo/op em P1). */
    private static P2Stat p2Stat(String label, String op, long[] hsmNanos, List<P1Stat> p1) {
        double hsmUs = mean(hsmNanos) / 1000.0;
        Double memUs = p1.stream()
                .filter(s -> s.algoritmo().equals(label) && s.op().equals(op))
                .map(P1Stat::mediaUs)
                .findFirst().orElse(null);
        String overhead = "N/A";
        if (memUs != null && memUs > 0) {
            overhead = String.format("%+.0f%%", (hsmUs - memUs) / memUs * 100.0);
        }
        return new P2Stat(label, op, memUs, hsmUs, overhead);
    }

    private static void printP2Table(List<P2Stat> stats) {
        System.out.println("\n=== P2: Operações via SoftHSM2 (PKCS#11) ===");
        System.out.println("Algoritmo    | Op      | Mem(µs) | HSM(µs) | Overhead");
        System.out.println("-------------|---------|---------|---------|--------");
        for (P2Stat s : stats) {
            String mem = s.memUs() == null ? "    N/A" : String.format("%7.1f", s.memUs());
            String hsm = s.hsmUs() == null ? "    N/A" : String.format("%7.1f", s.hsmUs());
            System.out.printf("%-12s | %-7s | %s | %s | %7s%n",
                    s.algoritmo(), s.op(), mem, hsm, s.overhead());
        }
    }

    /**
     * Inicializa o provider SunPKCS11 apontando para o SoftHSM2 e autentica
     * no token com o PIN do usuário.
     */
    private static Provider initSoftHSM() throws Exception {
        // SOFTHSM2_CONF: a lib nativa lê a variável de ambiente. Se ausente,
        // tentativa best-effort via System property (pode não surtir efeito no
        // getenv nativo, mas seguimos a especificação).
        String env = System.getenv("SOFTHSM2_CONF");
        if (env == null || env.isBlank()) {
            String configHome = System.getProperty("user.home")
                    + "/.config/softhsm2/softhsm2.conf";
            System.setProperty("SOFTHSM2_CONF", configHome);
            System.out.println("SOFTHSM2_CONF não estava no ambiente; "
                    + "tentando " + configHome + " (best-effort).");
        }

        Path tmpConfig = Files.createTempFile("pkcs11-", ".cfg");
        tmpConfig.toFile().deleteOnExit();
        Files.writeString(tmpConfig,
                "name = SoftHSM2\n" +
                "library = " + SOFTHSM_LIB + "\n" +
                "slotListIndex = 0\n");

        Provider p = Security.getProvider("SunPKCS11").configure(tmpConfig.toString());
        Security.addProvider(p);

        // Login no token (necessário para gerar/assinar)
        KeyStore ks = KeyStore.getInstance("PKCS11", p);
        ks.load(null, SOFTHSM_PIN.toCharArray());

        System.out.println("SoftHSM2 inicializado: provider " + p.getName());
        return p;
    }

    // ════════════════════════════════════════════════════════════════════════
    //  P3 — Fluxo end-to-end de emissão de OTC (parte criptográfica)
    // ════════════════════════════════════════════════════════════════════════

    public record P3Stat(String estrategia, double mediaMs, double p50Ms,
                         double p95Ms, double p99Ms, double atosPorSeg) {}

    private static List<P3Stat> runP3() throws Exception {
        System.out.println("\n--- Preparando fluxo P3 (emissão de OTC) ---");
        System.out.println("NOTA: P3 mede a parte CRIPTOGRÁFICA do AtoSubmissionService");
        System.out.println("      (serialização canônica + SHA-256 + keygen + emissão do");
        System.out.println("      OTC + extração/verificação). NÃO inclui persistência em");
        System.out.println("      banco nem o trigger de hash-chain (passos 9-10 do serviço).");

        CAKeyMaterial ca = CASetup.generateEd25519CA("CN=Benchmark Root CA,O=REF-RCPN,C=BR", 10);
        OTCIssuer issuer = new BCOTCIssuer(ca);
        ObjectMapper mapper = new ObjectMapper();

        DadosDoAto dados = new DadosDoAto(
                UUID.randomUUID(), "NASCIMENTO", "A", "01", "001",
                LocalDate.of(2024, 6, 9), "12345678901");

        List<P3Stat> stats = new ArrayList<>();

        // ── OTC-D: gera o par Ed25519 na hora, a cada iteração ───────────────
        System.out.println("[P3] Medindo OTC-D (keygen na hora)...");
        for (int i = 0; i < P3_WARMUP; i++) otcFlow(dados, null, issuer, ca, mapper);
        long[] otcD = new long[P3_ITERS];
        for (int i = 0; i < P3_ITERS; i++) {
            long t0 = System.nanoTime();
            otcFlow(dados, null, issuer, ca, mapper);
            otcD[i] = System.nanoTime() - t0;
        }
        stats.add(p3Stat("OTC-D", otcD));

        // ── OTC-B: pool de 500 pares Ed25519 pré-gerados, consome um por vez ──
        System.out.println("[P3] Pré-gerando pool de " + P3_ITERS + " pares Ed25519...");
        KeyPairGenerator g = KeyPairGenerator.getInstance("Ed25519", "BC");
        KeyPair[] pool = new KeyPair[P3_ITERS];
        for (int i = 0; i < P3_ITERS; i++) pool[i] = g.generateKeyPair();

        System.out.println("[P3] Medindo OTC-B (pool pré-gerado)...");
        for (int i = 0; i < P3_WARMUP; i++) otcFlow(dados, pool[i % P3_ITERS], issuer, ca, mapper);
        long[] otcB = new long[P3_ITERS];
        for (int i = 0; i < P3_ITERS; i++) {
            long t0 = System.nanoTime();
            otcFlow(dados, pool[i], issuer, ca, mapper);
            otcB[i] = System.nanoTime() - t0;
        }
        stats.add(p3Stat("OTC-B", otcB));

        printP3Table(stats);
        return stats;
    }

    /**
     * Replica os passos criptográficos do {@code AtoSubmissionService.submeter()}:
     * serialização canônica → SHA-256 → (keygen efêmero ou par do pool) →
     * emissão do OTC → extração e verificação do hash e da assinatura.
     *
     * @param fixedPair se não-nulo, usa este par (estratégia OTC-B);
     *                  se nulo, gera um par Ed25519 efêmero (OTC-D).
     */
    private static void otcFlow(DadosDoAto dados, KeyPair fixedPair,
                                OTCIssuer issuer, CAKeyMaterial ca,
                                ObjectMapper mapper) throws Exception {
        // Passo 1: serialização canônica (TreeMap → ordem alfabética das chaves)
        var canonical = new TreeMap<String, Object>();
        canonical.put("dataAto", dados.dataAto().toString());
        canonical.put("folha", dados.folha());
        canonical.put("livro", dados.livro());
        canonical.put("operadorCpf", dados.operadorCpf());
        canonical.put("serventiaId", dados.serventiaId().toString().toLowerCase());
        canonical.put("termo", dados.termo());
        canonical.put("tipoAto", dados.tipoAto());
        byte[] canonicalJson = mapper.writeValueAsBytes(canonical);

        // Passo 2: SHA-256
        byte[] docHash = MessageDigest.getInstance("SHA-256").digest(canonicalJson);

        // Passo 3: par de chaves do titular (efêmero ou do pool)
        KeyPair pair = (fixedPair != null) ? fixedPair
                : KeyPairGenerator.getInstance("Ed25519", "BC").generateKeyPair();

        // Passo 4: emitir OTC
        String subjectDn = "CN=" + dados.operadorCpf() + ",O=REF-RCPN,C=BR";
        var request = new OTCIssueRequest(pair.getPublic(), subjectDn, docHash, SHA256_OID);
        X509Certificate cert = issuer.issue(request).certificate();

        // Passos 6-7: extrair metadados e conferir o hash embutido na extensão
        byte[] certDer = cert.getEncoded();
        byte[] fingerprint = MessageDigest.getInstance("SHA-256").digest(certDer);
        byte[] extRaw = cert.getExtensionValue(
                OTCObjectIdentifiers.ID_CE_ONE_TIME_CERTIFICATE_HASH.getId());
        ASN1OctetString outer = (ASN1OctetString) ASN1Primitive.fromByteArray(extRaw);
        OneTimeCertificateHash otcExt = OneTimeCertificateHash.getInstance(
                ASN1Primitive.fromByteArray(outer.getOctets()));
        if (!Arrays.equals(docHash, otcExt.getDocumentHash())) {
            throw new IllegalStateException("hash do documento diverge");
        }

        // Passo 8: verificar a assinatura do certificado contra a chave da AC
        cert.verify(ca.getCertificate().getPublicKey(), BouncyCastleProvider.PROVIDER_NAME);

        blackhole += fingerprint[0];
    }

    private static P3Stat p3Stat(String estrategia, long[] nanos) {
        long[] s = nanos.clone();
        Arrays.sort(s);
        double meanMs = mean(nanos) / 1_000_000.0;
        double atosPorSeg = meanMs > 0 ? 1000.0 / meanMs : 0;
        return new P3Stat(estrategia, meanMs,
                pct(s, 0.50) / 1_000_000.0,
                pct(s, 0.95) / 1_000_000.0,
                pct(s, 0.99) / 1_000_000.0,
                atosPorSeg);
    }

    private static void printP3Table(List<P3Stat> stats) {
        System.out.println("\n=== P3: Fluxo End-to-End de Submissão ===");
        System.out.println("Estratégia | Média(ms) | p50(ms) | p95(ms) | p99(ms) | Atos/s");
        System.out.println("-----------|-----------|---------|---------|---------|-------");
        for (P3Stat s : stats) {
            System.out.printf("%-10s | %9.1f | %7.1f | %7.1f | %7.1f | %6.0f%n",
                    s.estrategia(), s.mediaMs(), s.p50Ms(), s.p95Ms(), s.p99Ms(), s.atosPorSeg());
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    //  Infraestrutura de medição
    // ════════════════════════════════════════════════════════════════════════

    @FunctionalInterface
    private interface Op { void run() throws Exception; }

    /** Roda {@code warmup} iterações descartadas e mede {@code iters} com nanoTime. */
    private static long[] measure(Op op, int warmup, int iters) {
        try {
            for (int i = 0; i < warmup; i++) op.run();
            long[] times = new long[iters];
            for (int i = 0; i < iters; i++) {
                long t0 = System.nanoTime();
                op.run();
                times[i] = System.nanoTime() - t0;
            }
            return times;
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private static P1Stat stats(String fase, String algo, String op, long[] nanos) {
        long[] s = nanos.clone();
        Arrays.sort(s);
        return new P1Stat(algo, op, mean(nanos) / 1000.0,
                pct(s, 0.50) / 1000.0, pct(s, 0.95) / 1000.0, pct(s, 0.99) / 1000.0);
    }

    private static double mean(long[] nanos) {
        long sum = 0;
        for (long n : nanos) sum += n;
        return (double) sum / nanos.length;
    }

    /** Percentil em nanossegundos (índice ceil). */
    private static double pct(long[] sorted, double p) {
        int idx = (int) Math.ceil(p * sorted.length) - 1;
        idx = Math.max(0, Math.min(idx, sorted.length - 1));
        return sorted[idx];
    }
}
