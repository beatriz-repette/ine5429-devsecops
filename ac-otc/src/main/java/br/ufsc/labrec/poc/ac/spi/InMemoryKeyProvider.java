package br.ufsc.labrec.poc.ac.spi;

import java.security.KeyPair;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.util.Objects;

/**
 * Implementação de {@link KeyProvider} que mantém o par de chaves em memória.
 *
 * <p>DESTINADA EXCLUSIVAMENTE A DESENVOLVIMENTO E TESTE.</p>
 *
 * <p>Em produção, esta implementação deve ser substituída por uma que
 * delegue a custódia a um HSM (por exemplo, Kryptus via biblioteca
 * proprietária ou PKCS#11).</p>
 */
public class InMemoryKeyProvider implements KeyProvider {

    private final KeyPair keyPair;
    private final String signatureAlgorithm;

    public InMemoryKeyProvider(KeyPair keyPair, String signatureAlgorithm) {
        this.keyPair = Objects.requireNonNull(keyPair, "keyPair");
        this.signatureAlgorithm = Objects.requireNonNull(signatureAlgorithm, "signatureAlgorithm");
    }

    @Override
    public PublicKey getPublicKey() {
        return keyPair.getPublic();
    }

    @Override
    public PrivateKey getPrivateKey() {
        return keyPair.getPrivate();
    }

    @Override
    public String getSignatureAlgorithm() {
        return signatureAlgorithm;
    }
}
