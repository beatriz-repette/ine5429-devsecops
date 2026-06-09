package br.ufsc.ref.core.application;

import br.ufsc.ref.core.domain.model.AtoRegistral;
import java.security.cert.X509Certificate;
import java.util.Objects;

public record AtoComOtc(AtoRegistral ato, X509Certificate certificado) {
    public AtoComOtc {
        Objects.requireNonNull(ato, "ato");
        Objects.requireNonNull(certificado, "certificado");
    }
}
