package br.ufsc.ref.core;

import br.ufsc.ref.core.domain.model.AtoRegistral;
import br.ufsc.ref.core.domain.model.Serventia;
import br.ufsc.ref.core.domain.model.TrilhaAuditoria;
import br.ufsc.ref.core.domain.repository.AtoRegistralRepository;
import br.ufsc.ref.core.domain.repository.ServentiaRepository;
import br.ufsc.ref.core.domain.repository.TrilhaAuditoriaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Testcontainers
@Transactional
class HashChainIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired AtoRegistralRepository atoRegistralRepository;
    @Autowired ServentiaRepository serventiaRepository;
    @Autowired TrilhaAuditoriaRepository trilhaAuditoriaRepository;

    private Serventia serventia;

    @BeforeEach
    void setUp() {
        serventia = new Serventia();
        serventia.setCns("444444");
        serventia.setNome("Cartório Hash Chain");
        serventia.setMunicipio("Blumenau");
        serventia.setUf("SC");
        serventiaRepository.save(serventia);
    }

    @Test
    void hashDeveCorresponderAoCalculoJava() {
        atoRegistralRepository.saveAndFlush(ato("NASCIMENTO", "12345678901"));

        List<TrilhaAuditoria> trilha = trilhaAuditoriaRepository
            .findByServentiaIdOrderByTimestampUtcAsc(serventia.getId());

        assertThat(trilha).hasSize(1);

        TrilhaAuditoria entrada = trilha.get(0);

        assertThat(entrada.getHashAnterior()).isEqualTo("0".repeat(64));
        assertThat(entrada.getRegistroId()).isEqualTo(
            atoRegistralRepository.findByServentiaId(serventia.getId()).get(0).getId()
        );

        String hashEsperado = computarHash(
            entrada.getHashAnterior(),
            entrada.getOperacao(),
            entrada.getOperadorCpf(),
            entrada.getServentia().getId(),
            entrada.getTimestampUtc()
        );

        assertThat(entrada.getHashAtual()).isEqualTo(hashEsperado);
    }

    @Test
    void segundoAtoDeveEncadearHashDoAnterior() {
        atoRegistralRepository.saveAndFlush(ato("NASCIMENTO", "12345678901"));
        atoRegistralRepository.saveAndFlush(ato("OBITO",      "98765432100"));

        List<TrilhaAuditoria> trilha = trilhaAuditoriaRepository
            .findByServentiaIdOrderByTimestampUtcAsc(serventia.getId());

        assertThat(trilha).hasSize(2);

        TrilhaAuditoria entrada1 = trilha.get(0);
        TrilhaAuditoria entrada2 = trilha.get(1);

        // encadeamento: hash_anterior do 2º == hash_atual do 1º
        assertThat(entrada2.getHashAnterior()).isEqualTo(entrada1.getHashAtual());

        // ambos os hashes batem com o cálculo Java
        assertThat(entrada1.getHashAtual()).isEqualTo(computarHash(
            entrada1.getHashAnterior(), entrada1.getOperacao(),
            entrada1.getOperadorCpf(), entrada1.getServentia().getId(),
            entrada1.getTimestampUtc()
        ));
        assertThat(entrada2.getHashAtual()).isEqualTo(computarHash(
            entrada2.getHashAnterior(), entrada2.getOperacao(),
            entrada2.getOperadorCpf(), entrada2.getServentia().getId(),
            entrada2.getTimestampUtc()
        ));
    }

    @Test
    void cadeiasSaoIndependentesPorServentia() {
        Serventia outra = new Serventia();
        outra.setCns("888888");
        outra.setNome("Outra Serventia");
        outra.setMunicipio("São José");
        outra.setUf("SC");
        serventiaRepository.save(outra);

        atoRegistralRepository.saveAndFlush(ato("NASCIMENTO", "12345678901", serventia));
        atoRegistralRepository.saveAndFlush(ato("CASAMENTO",  "11122233344", outra));

        List<TrilhaAuditoria> trilha1 = trilhaAuditoriaRepository
            .findByServentiaIdOrderByTimestampUtcAsc(serventia.getId());
        List<TrilhaAuditoria> trilha2 = trilhaAuditoriaRepository
            .findByServentiaIdOrderByTimestampUtcAsc(outra.getId());

        // cada serventia começa do genesis independentemente
        assertThat(trilha1).hasSize(1);
        assertThat(trilha2).hasSize(1);
        assertThat(trilha1.get(0).getHashAnterior()).isEqualTo("0".repeat(64));
        assertThat(trilha2.get(0).getHashAnterior()).isEqualTo("0".repeat(64));

        // cadeias distintas produzem hashes distintos
        assertThat(trilha1.get(0).getHashAtual()).isNotEqualTo(trilha2.get(0).getHashAtual());
    }

    // --- helpers ---

    private AtoRegistral ato(String tipoAto, String operadorCpf) {
        return ato(tipoAto, operadorCpf, serventia);
    }

    private AtoRegistral ato(String tipoAto, String operadorCpf, Serventia s) {
        AtoRegistral ato = new AtoRegistral();
        ato.setServentia(s);
        ato.setTipoAto(tipoAto);
        ato.setLivro("A");
        ato.setFolha("01");
        ato.setTermo("001");
        ato.setDataAto(LocalDate.of(2024, 1, 15));
        ato.setOperadorCpf(operadorCpf);
        return ato;
    }

    private static final DateTimeFormatter TS_FMT =
        DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'");

    private String computarHash(String hashAnterior, String operacao, String operadorCpf,
                                 UUID serventiaId, OffsetDateTime timestampUtc) {
        String ts = timestampUtc.withOffsetSameInstant(ZoneOffset.UTC).format(TS_FMT);

        String entrada = hashAnterior
            + "|" + operacao
            + "|" + operadorCpf
            + "|" + serventiaId.toString().toLowerCase()
            + "|" + ts;

        try {
            byte[] hash = MessageDigest.getInstance("SHA-256")
                .digest(entrada.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException(e);
        }
    }
}
