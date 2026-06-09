package br.ufsc.labrec.poc.ac.spi;

import java.security.PrivateKey;
import java.security.PublicKey;

/**
 * Abstração para custódia da chave privada da AC.
 *
 * <p>O propósito desta interface é desacoplar a lógica de emissão de OTCs
 * do mecanismo concreto de armazenamento e uso da chave da AC. Para a PoC,
 * a implementação {@link InMemoryKeyProvider} mantém a chave em memória.
 * Em produção (ou em testes de desempenho com hardware real), uma
 * implementação distinta (por exemplo, {@code KryptusKeyProvider}) delega
 * a operação de assinatura ao HSM via biblioteca proprietária ou PKCS#11.</p>
 *
 * <p>Observação: a chave privada NUNCA deve sair do provider em
 * implementações baseadas em HSM. Por isso esta interface não expõe
 * diretamente a chave privada — apenas a pública e o mecanismo de assinatura.
 * A implementação em memória expõe a chave por ser destinada exclusivamente
 * a desenvolvimento e teste.</p>
 */
public interface KeyProvider {

    /**
     * Retorna a chave pública da AC, usada para verificar OTCs emitidos
     * (e para construir o certificado raiz da PoC).
     */
    PublicKey getPublicKey();

    /**
     * Retorna a chave privada da AC. Em implementações baseadas em HSM, este
     * método deve lançar {@link UnsupportedOperationException} — a chave
     * privada nunca deve sair do hardware. Nesses casos, o emissor de OTCs
     * deve ser parametrizado com um {@code ContentSigner} específico que
     * delegue a operação de assinatura ao HSM.
     */
    PrivateKey getPrivateKey();

    /**
     * Retorna o nome do algoritmo de assinatura usado por esta AC
     * (por exemplo, {@code "Ed25519"}).
     */
    String getSignatureAlgorithm();
}
