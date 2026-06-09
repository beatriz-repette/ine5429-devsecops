package br.ufsc.labrec.poc.ac.ca;

import br.ufsc.labrec.poc.ac.spi.KeyProvider;

import java.security.cert.X509Certificate;
import java.util.Objects;

/**
 * Agrega o material criptográfico da Autoridade Certificadora:
 * o {@link KeyProvider} que custodia sua chave privada e o
 * certificado X.509 raiz autoassinado que identifica a AC.
 */
public class CAKeyMaterial {

    private final KeyProvider keyProvider;
    private final X509Certificate certificate;

    public CAKeyMaterial(KeyProvider keyProvider, X509Certificate certificate) {
        this.keyProvider = Objects.requireNonNull(keyProvider, "keyProvider");
        this.certificate = Objects.requireNonNull(certificate, "certificate");
    }

    public KeyProvider getKeyProvider() {
        return keyProvider;
    }

    public X509Certificate getCertificate() {
        return certificate;
    }
}
