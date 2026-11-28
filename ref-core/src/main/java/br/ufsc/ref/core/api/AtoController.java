package br.ufsc.ref.core.api;

import br.ufsc.labrec.poc.ac.asn1.OTCObjectIdentifiers;
import br.ufsc.labrec.poc.ac.asn1.OneTimeCertificateHash;
import br.ufsc.labrec.poc.ac.ca.CAKeyMaterial;
import br.ufsc.ref.core.application.AtoComOtc;
import br.ufsc.ref.core.application.AtoSubmissionService;
import br.ufsc.ref.core.domain.model.AtoRegistral;
import br.ufsc.ref.core.domain.repository.AtoRegistralRepository;
import br.ufsc.ref.core.domain.repository.ServentiaRepository;
import br.ufsc.ref.core.domain.repository.TrilhaAuditoriaRepository;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.validation.Valid;
import org.bouncycastle.asn1.ASN1OctetString;
import org.bouncycastle.asn1.ASN1Primitive;
import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.io.ByteArrayInputStream;
import java.security.MessageDigest;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.util.HexFormat;
import java.util.UUID;

@RestController
@RequestMapping("/atos")
public class AtoController {

    public record Verificacao(UUID atoId, boolean hashCanonicoConfere, boolean hashNoCertificadoConfere,
                              boolean assinaturaDaAcValida, boolean registradoNaTrilha) {
    }

    private final AtoSubmissionService submissionService;
    private final AtoRegistralRepository atoRepository;
    private final ServentiaRepository serventiaRepository;
    private final TrilhaAuditoriaRepository trilhaRepository;
    private final CAKeyMaterial caKeyMaterial;

    public AtoController(AtoSubmissionService submissionService,
                         AtoRegistralRepository atoRepository,
                         ServentiaRepository serventiaRepository,
                         TrilhaAuditoriaRepository trilhaRepository,
                         CAKeyMaterial caKeyMaterial) {
        this.submissionService = submissionService;
        this.atoRepository = atoRepository;
        this.serventiaRepository = serventiaRepository;
        this.trilhaRepository = trilhaRepository;
        this.caKeyMaterial = caKeyMaterial;
    }

    @PostMapping
    public ResponseEntity<AtoResponse> submeter(@Valid @RequestBody AtoRequest request) {
        if (!serventiaRepository.existsById(request.serventiaId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Serventia não encontrada");
        }
        AtoComOtc resultado = submissionService.submeter(request.toDadosDoAto());
        AtoRegistral ato = resultado.ato();
        return ResponseEntity
                .created(ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").build(ato.getId()))
                .body(AtoResponse.of(ato, trilhaRepository.findByRegistroId(ato.getId()).orElse(null)));
    }

    @GetMapping("/{id}")
    public AtoResponse consultar(@Parameter(example = "0193a0c0-0000-7000-8000-00000000b001") @PathVariable("id") UUID id) {
        AtoRegistral ato = buscar(id);
        return AtoResponse.of(ato, trilhaRepository.findByRegistroId(id).orElse(null));
    }

    @GetMapping("/{id}/verificacao")
    public Verificacao verificar(@Parameter(example = "0193a0c0-0000-7000-8000-00000000b001") @PathVariable("id") UUID id) throws Exception {
        AtoRegistral ato = buscar(id);
        X509Certificate cert = (X509Certificate) CertificateFactory.getInstance("X.509")
                .generateCertificate(new ByteArrayInputStream(ato.getOtcCertificado()));

        String hashCanonico = ato.getOtcDocCanonical() == null ? null
                : HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(ato.getOtcDocCanonical()));

        byte[] extRaw = cert.getExtensionValue(OTCObjectIdentifiers.ID_CE_ONE_TIME_CERTIFICATE_HASH.getId());
        String hashNoCertificado = extRaw == null ? null : HexFormat.of().formatHex(
                OneTimeCertificateHash.getInstance(ASN1Primitive.fromByteArray(
                        ((ASN1OctetString) ASN1Primitive.fromByteArray(extRaw)).getOctets())).getDocumentHash());

        boolean assinaturaValida;
        try {
            cert.verify(caKeyMaterial.getCertificate().getPublicKey(), BouncyCastleProvider.PROVIDER_NAME);
            assinaturaValida = true;
        } catch (Exception e) {
            assinaturaValida = false;
        }

        return new Verificacao(id,
                ato.getOtcDocHash() != null && ato.getOtcDocHash().equals(hashCanonico),
                ato.getOtcDocHash() != null && ato.getOtcDocHash().equals(hashNoCertificado),
                assinaturaValida,
                trilhaRepository.findByRegistroId(id).isPresent());
    }

    private AtoRegistral buscar(UUID id) {
        return atoRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ato não encontrado"));
    }
}
