package br.ufsc.ref.core;

import br.ufsc.labrec.poc.ac.asn1.OneTimeCertificateHash;
import br.ufsc.labrec.poc.ac.asn1.OTCObjectIdentifiers;
import br.ufsc.labrec.poc.ac.ca.CAKeyMaterial;
import br.ufsc.ref.core.application.AtoComOtc;
import br.ufsc.ref.core.application.AtoSubmissionService;
import br.ufsc.ref.core.application.DadosDoAto;
import br.ufsc.ref.core.application.ParticipanteInput;
import br.ufsc.ref.core.domain.model.AtoRegistral;
import br.ufsc.ref.core.domain.model.ParticipanteAto;
import br.ufsc.ref.core.domain.model.Serventia;
import br.ufsc.ref.core.domain.model.TrilhaAuditoria;
import br.ufsc.ref.core.domain.repository.AtoRegistralRepository;
import br.ufsc.ref.core.domain.repository.ParticipanteAtoRepository;
import br.ufsc.ref.core.domain.repository.ServentiaRepository;
import br.ufsc.ref.core.domain.repository.TrilhaAuditoriaRepository;
import org.bouncycastle.asn1.ASN1OctetString;
import org.bouncycastle.asn1.ASN1Primitive;
import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.security.MessageDigest;
import java.security.Security;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Testcontainers
class AtoSubmissionServiceIT {

    static {
        if (Security.getProvider(BouncyCastleProvider.PROVIDER_NAME) == null) {
            Security.addProvider(new BouncyCastleProvider());
        }
    }

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired AtoSubmissionService submissionService;
    @Autowired AtoRegistralRepository atoRepository;
    @Autowired ServentiaRepository serventiaRepository;
    @Autowired TrilhaAuditoriaRepository trilhaAuditoriaRepository;
    @Autowired ParticipanteAtoRepository participanteAtoRepository;
    @Autowired CAKeyMaterial caKeyMaterial;

    private UUID serventiaId;

    @BeforeEach
    void setUp() {
        Serventia serventia = new Serventia();
        serventia.setCns("777777");
        serventia.setNome("Cartório OTC Teste");
        serventia.setMunicipio("Florianópolis");
        serventia.setUf("SC");
        serventiaRepository.save(serventia);
        serventiaId = serventia.getId();
    }

    @Test
    void submissaoCompletaDevePassarTodosCriterios() throws Exception {
        DadosDoAto dados = new DadosDoAto(
                serventiaId,
                "NASCIMENTO",
                "A",
                "01",
                "001",
                LocalDate.of(2024, 6, 9),
                "12345678901",
                List.of(
                        new ParticipanteInput("REGISTRADO", "Ana Registrada", "11111111111",
                                LocalDate.of(2024, 6, 9)),
                        new ParticipanteInput("MAE", "Maria Mãe", "22222222222",
                                LocalDate.of(1990, 1, 1))
                )
        );

        AtoComOtc resultado = submissionService.submeter(dados);

        // (a) o ato foi armazenado em atos_registrais
        AtoRegistral ato = resultado.ato();
        assertThat(ato.getId()).isNotNull();
        assertThat(atoRepository.findById(ato.getId())).isPresent();
        assertThat(ato.getTipoAto()).isEqualTo("NASCIMENTO");
        assertThat(ato.getOperadorCpf()).isEqualTo("12345678901");

        // (b) o certificado X.509 emitido está armazenado em formato DER
        assertThat(ato.getOtcCertificado()).isNotNull().isNotEmpty();
        // verificar que é DER válido: primeiro byte 0x30 (SEQUENCE tag ASN.1)
        assertThat(ato.getOtcCertificado()[0]).isEqualTo((byte) 0x30);

        // (c) o hash do documento embutido no certificado bate com o hash calculado
        byte[] certDer = resultado.certificado().getEncoded();
        byte[] extRaw = resultado.certificado().getExtensionValue(
                OTCObjectIdentifiers.ID_CE_ONE_TIME_CERTIFICATE_HASH.getId());
        assertThat(extRaw).as("extensão OneTimeCertificateHash deve estar presente").isNotNull();

        ASN1OctetString outerOctet = (ASN1OctetString) ASN1Primitive.fromByteArray(extRaw);
        OneTimeCertificateHash otcExt = OneTimeCertificateHash.getInstance(
                ASN1Primitive.fromByteArray(outerOctet.getOctets()));
        byte[] hashNoCert = otcExt.getDocumentHash();

        String otcDocHash = ato.getOtcDocHash();
        assertThat(otcDocHash).isNotNull().hasSize(64);
        byte[] hashCalculado = HexFormat.of().parseHex(otcDocHash);
        assertThat(Arrays.equals(hashNoCert, hashCalculado))
                .as("hash no certificado deve bater com o hash armazenado")
                .isTrue();

        // (d) a trilha_auditoria recebeu o evento via trigger
        List<TrilhaAuditoria> trilha = trilhaAuditoriaRepository
                .findByServentiaIdOrderByTimestampUtcAsc(serventiaId);
        assertThat(trilha).hasSize(1);
        assertThat(trilha.get(0).getRegistroId()).isEqualTo(ato.getId());
        assertThat(trilha.get(0).getOperadorCpf()).isEqualTo("12345678901");

        // (e) a assinatura do certificado é válida quando verificada contra a chave pública da AC
        resultado.certificado().verify(
                caKeyMaterial.getCertificate().getPublicKey(),
                BouncyCastleProvider.PROVIDER_NAME
        );
        // se verify() não lançar exceção, a assinatura é válida

        // verificar também fingerprint armazenado
        byte[] fingerprintEsperado = MessageDigest.getInstance("SHA-256").digest(certDer);
        assertThat(ato.getOtcFingerprint())
                .isEqualTo(HexFormat.of().formatHex(fingerprintEsperado));

        // (f) os participantes informados foram gravados em participantes_atos
        List<ParticipanteAto> participantes =
                participanteAtoRepository.findByAtoId(ato.getId());
        assertThat(participantes)
                .extracting(ParticipanteAto::getPapel)
                .containsExactlyInAnyOrder("REGISTRADO", "MAE");

        // (g) o blob canônico foi persistido e reproduz o hash embutido no OTC —
        //     prova de que o certificado vincula o conteúdo do ato, não só a posição
        byte[] blob = ato.getOtcDocCanonical();
        assertThat(blob).as("blob canônico persistido").isNotNull().isNotEmpty();
        byte[] hashDoBlob = MessageDigest.getInstance("SHA-256").digest(blob);
        assertThat(HexFormat.of().formatHex(hashDoBlob))
                .as("SHA-256 do blob persistido deve reproduzir o docHash do OTC")
                .isEqualTo(ato.getOtcDocHash());
        // e o CPF de um participante deve aparecer no blob (conteúdo, não só metadados)
        assertThat(new String(blob, java.nio.charset.StandardCharsets.UTF_8))
                .contains("22222222222");
    }
}
