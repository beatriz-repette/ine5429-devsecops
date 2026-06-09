package br.ufsc.ref.core.application;

import br.ufsc.labrec.poc.ac.asn1.OneTimeCertificateHash;
import br.ufsc.labrec.poc.ac.asn1.OTCObjectIdentifiers;
import br.ufsc.labrec.poc.ac.ca.CAKeyMaterial;
import br.ufsc.labrec.poc.ac.issuer.OTCIssuanceException;
import br.ufsc.labrec.poc.ac.issuer.OTCIssueRequest;
import br.ufsc.labrec.poc.ac.issuer.OTCIssuer;
import br.ufsc.ref.core.domain.model.AtoRegistral;
import br.ufsc.ref.core.domain.model.Serventia;
import br.ufsc.ref.core.domain.repository.AtoRegistralRepository;
import br.ufsc.ref.core.domain.repository.ServentiaRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.bouncycastle.asn1.ASN1OctetString;
import org.bouncycastle.asn1.ASN1Primitive;
import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.MessageDigest;
import java.security.Security;
import java.security.cert.X509Certificate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.TreeMap;

@Service
public class AtoSubmissionService {

    static {
        if (Security.getProvider(BouncyCastleProvider.PROVIDER_NAME) == null) {
            Security.addProvider(new BouncyCastleProvider());
        }
    }

    private static final String SHA256_OID = "2.16.840.1.101.3.4.2.1";

    private final OTCIssuer otcIssuer;
    private final CAKeyMaterial caKeyMaterial;
    private final AtoRegistralRepository atoRepository;
    private final ServentiaRepository serventiaRepository;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public AtoSubmissionService(OTCIssuer otcIssuer,
                                CAKeyMaterial caKeyMaterial,
                                AtoRegistralRepository atoRepository,
                                ServentiaRepository serventiaRepository) {
        this.otcIssuer = otcIssuer;
        this.caKeyMaterial = caKeyMaterial;
        this.atoRepository = atoRepository;
        this.serventiaRepository = serventiaRepository;
    }

    @Transactional
    public AtoComOtc submeter(DadosDoAto dados) {
        try {
            // Passo 1: serialização canônica (TreeMap garante ordem alfabética das chaves)
            // [REVISAR-BEATRIZ] Formato das chaves e inclusão de participantes — ver INTEGRACAO_NOTAS.md
            var canonical = new TreeMap<String, Object>();
            canonical.put("dataAto", dados.dataAto().toString());
            canonical.put("folha", dados.folha());
            canonical.put("livro", dados.livro());
            canonical.put("operadorCpf", dados.operadorCpf());
            canonical.put("serventiaId", dados.serventiaId().toString().toLowerCase());
            canonical.put("termo", dados.termo());
            canonical.put("tipoAto", dados.tipoAto());

            byte[] canonicalJson = objectMapper.writeValueAsBytes(canonical);

            // Passo 2: SHA-256 da serialização
            byte[] docHash = MessageDigest.getInstance("SHA-256").digest(canonicalJson);
            String docHashHex = HexFormat.of().formatHex(docHash);

            // Passo 3: par de chaves Ed25519 efêmero para o titular do ato
            KeyPairGenerator gen = KeyPairGenerator.getInstance(
                    "Ed25519", BouncyCastleProvider.PROVIDER_NAME);
            KeyPair ephemeralPair = gen.generateKeyPair();

            // Passo 4: emitir OTC
            // [REVISAR-BEATRIZ] Subject DN: CN=<operadorCpf>,O=REF-RCPN,C=BR — ver INTEGRACAO_NOTAS.md
            String subjectDn = "CN=" + dados.operadorCpf() + ",O=REF-RCPN,C=BR";
            var request = new OTCIssueRequest(
                    ephemeralPair.getPublic(),
                    subjectDn,
                    docHash,
                    SHA256_OID
            );
            X509Certificate cert = otcIssuer.issue(request).certificate();

            // Passo 5 processado acima; passo 6: extrair metadados do certificado
            byte[] certDer = cert.getEncoded();
            byte[] fingerprintBytes = MessageDigest.getInstance("SHA-256").digest(certDer);
            String fingerprint = HexFormat.of().formatHex(fingerprintBytes);
            String serial = cert.getSerialNumber().toString(16);
            String certSubjectDn = cert.getSubjectX500Principal().getName();

            // Extrair hash do documento da extensão OneTimeCertificateHash
            byte[] extRaw = cert.getExtensionValue(
                    OTCObjectIdentifiers.ID_CE_ONE_TIME_CERTIFICATE_HASH.getId());
            ASN1OctetString outerOctet = (ASN1OctetString) ASN1Primitive.fromByteArray(extRaw);
            OneTimeCertificateHash otcExt = OneTimeCertificateHash.getInstance(
                    ASN1Primitive.fromByteArray(outerOctet.getOctets()));
            byte[] certDocHash = otcExt.getDocumentHash();

            // Passo 7: verificar que o hash no certificado bate com o calculado
            if (!Arrays.equals(docHash, certDocHash)) {
                throw new IllegalStateException(
                        "Hash do documento no certificado diverge do hash calculado pela aplicação");
            }

            // Passo 8: verificar assinatura do certificado contra a chave pública da AC
            cert.verify(caKeyMaterial.getCertificate().getPublicKey(),
                    BouncyCastleProvider.PROVIDER_NAME);

            // Passo 9: persistir em atos_registrais
            Serventia serventia = serventiaRepository.getReferenceById(dados.serventiaId());

            AtoRegistral ato = new AtoRegistral();
            ato.setServentia(serventia);
            ato.setTipoAto(dados.tipoAto());
            ato.setLivro(dados.livro());
            ato.setFolha(dados.folha());
            ato.setTermo(dados.termo());
            ato.setDataAto(dados.dataAto());
            ato.setOperadorCpf(dados.operadorCpf());
            ato.setOtcCertificado(certDer);
            ato.setOtcSerial(serial);
            ato.setOtcFingerprint(fingerprint);
            ato.setOtcDocHash(docHashHex);
            ato.setOtcSubjectDn(certSubjectDn);
            ato.setOtcEmitidoEm(OffsetDateTime.now(ZoneOffset.UTC));

            AtoRegistral persistido = atoRepository.saveAndFlush(ato);

            // Passo 10: trigger de hash chain propaga para trilha_auditoria automaticamente

            // Passo 11: chave privada efêmera descartada (ephemeralPair sai de escopo)
            return new AtoComOtc(persistido, cert);

        } catch (OTCIssuanceException e) {
            throw new IllegalStateException("Falha ao emitir OTC: " + e.getMessage(), e);
        } catch (Exception e) {
            if (e instanceof IllegalStateException) throw (IllegalStateException) e;
            throw new IllegalStateException("Erro na submissão do ato: " + e.getMessage(), e);
        }
    }
}
