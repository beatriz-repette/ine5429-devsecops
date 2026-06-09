package br.ufsc.labrec.poc.ac.issuer;

import java.security.PublicKey;
import java.util.Objects;

/**
 * Pedido de emissão de um Certificado de Uso Único (OTC).
 *
 * <p>Carrega os três elementos que definem unicamente um OTC, conforme
 * o modelo de Mayr et al. (2024):</p>
 * <ul>
 *   <li>a chave pública do solicitante (a ser certificada);</li>
 *   <li>o digest criptográfico do documento ao qual o OTC se vincula;</li>
 *   <li>o nome distinto (DN) que identificará o sujeito do certificado.</li>
 * </ul>
 *
 * <p>O algoritmo de hash usado para o {@code documentHash} é informado
 * separadamente em {@link #hashAlgorithmOid()}, conforme estrutura
 * {@code OneTimeCertificateHash} da Seção III-A do artigo.</p>
 */
public record OTCIssueRequest(
        PublicKey subjectPublicKey,
        String subjectDN,
        byte[] documentHash,
        String hashAlgorithmOid
) {

    public OTCIssueRequest {
        Objects.requireNonNull(subjectPublicKey, "subjectPublicKey");
        Objects.requireNonNull(subjectDN, "subjectDN");
        Objects.requireNonNull(documentHash, "documentHash");
        Objects.requireNonNull(hashAlgorithmOid, "hashAlgorithmOid");
        if (documentHash.length == 0) {
            throw new IllegalArgumentException("documentHash não pode ser vazio");
        }
        // Cópia defensiva para preservar imutabilidade do record
        documentHash = documentHash.clone();
    }

    @Override
    public byte[] documentHash() {
        // Cópia defensiva na leitura também
        return documentHash.clone();
    }
}
