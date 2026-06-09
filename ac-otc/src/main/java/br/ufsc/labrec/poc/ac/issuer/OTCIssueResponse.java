package br.ufsc.labrec.poc.ac.issuer;

import java.security.cert.X509Certificate;
import java.util.Objects;

/**
 * Resposta da emissão de um OTC: o certificado X.509 emitido pela AC,
 * já contendo a extensão crítica {@code OneTimeCertificateHash}.
 */
public record OTCIssueResponse(X509Certificate certificate) {

    public OTCIssueResponse {
        Objects.requireNonNull(certificate, "certificate");
    }
}
