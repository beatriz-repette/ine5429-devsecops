package br.ufsc.labrec.poc.ac.asn1;

import org.bouncycastle.asn1.ASN1EncodableVector;
import org.bouncycastle.asn1.ASN1Encoding;
import org.bouncycastle.asn1.ASN1Object;
import org.bouncycastle.asn1.ASN1OctetString;
import org.bouncycastle.asn1.ASN1Primitive;
import org.bouncycastle.asn1.ASN1Sequence;
import org.bouncycastle.asn1.DEROctetString;
import org.bouncycastle.asn1.DERSequence;
import org.bouncycastle.asn1.x509.AlgorithmIdentifier;

import java.util.Arrays;
import java.util.Objects;

/**
 * Estrutura ASN.1 da extensão {@code OneTimeCertificateHash}, conforme
 * Seção III-A do artigo de Mayr et al. (2024):
 *
 * <pre>
 * OneTimeCertificateHash ::= SEQUENCE {
 *     hashAlgorithm AlgorithmIdentifier,
 *     documentHash  OCTET STRING
 * }
 * </pre>
 *
 * <p>Esta extensão é marcada como CRÍTICA quando incluída em um certificado
 * X.509, de modo a forçar a rejeição por verificadores não-compatíveis
 * (RFC 5280 §4.2). Verificadores compatíveis devem comparar o
 * {@link #getDocumentHash()} com o digest do documento de fato apresentado
 * para verificação, recusando a assinatura em caso de divergência.</p>
 */
public class OneTimeCertificateHash extends ASN1Object {

    private final AlgorithmIdentifier hashAlgorithm;
    private final byte[] documentHash;

    /**
     * Constrói uma nova instância da extensão.
     *
     * @param hashAlgorithm algoritmo de hash usado para calcular {@code documentHash}
     * @param documentHash  digest do documento a ser vinculado a este certificado
     */
    public OneTimeCertificateHash(AlgorithmIdentifier hashAlgorithm, byte[] documentHash) {
        this.hashAlgorithm = Objects.requireNonNull(hashAlgorithm, "hashAlgorithm");
        Objects.requireNonNull(documentHash, "documentHash");
        if (documentHash.length == 0) {
            throw new IllegalArgumentException("documentHash não pode ser vazio");
        }
        this.documentHash = documentHash.clone();
    }

    /**
     * Reconstrói a estrutura a partir de uma sequência ASN.1.
     *
     * @param seq sequência ASN.1 com exatamente dois elementos
     */
    public static OneTimeCertificateHash getInstance(ASN1Sequence seq) {
        if (seq.size() != 2) {
            throw new IllegalArgumentException(
                    "OneTimeCertificateHash deve ter exatamente 2 elementos, recebeu " + seq.size());
        }
        AlgorithmIdentifier alg = AlgorithmIdentifier.getInstance(seq.getObjectAt(0));
        byte[] hash = ASN1OctetString.getInstance(seq.getObjectAt(1)).getOctets();
        return new OneTimeCertificateHash(alg, hash);
    }

    /**
     * Reconstrói a estrutura a partir de qualquer objeto ASN.1 compatível
     * (sequência codificada como bytes, primitive, etc.).
     */
    public static OneTimeCertificateHash getInstance(Object obj) {
        if (obj instanceof OneTimeCertificateHash) {
            return (OneTimeCertificateHash) obj;
        }
        if (obj != null) {
            return getInstance(ASN1Sequence.getInstance(obj));
        }
        return null;
    }

    public AlgorithmIdentifier getHashAlgorithm() {
        return hashAlgorithm;
    }

    /**
     * Retorna uma cópia defensiva do digest. O hash é tratado como imutável
     * do ponto de vista do usuário desta classe.
     */
    public byte[] getDocumentHash() {
        return documentHash.clone();
    }

    @Override
    public ASN1Primitive toASN1Primitive() {
        ASN1EncodableVector v = new ASN1EncodableVector();
        v.add(hashAlgorithm);
        v.add(new DEROctetString(documentHash));
        return new DERSequence(v);
    }

    /**
     * Codifica esta estrutura em DER. Útil para inserir como
     * {@code extnValue} em uma extensão X.509.
     */
    public byte[] toDEREncoded() {
        try {
            return toASN1Primitive().getEncoded(ASN1Encoding.DER);
        } catch (java.io.IOException e) {
            throw new IllegalStateException("Falha ao codificar OneTimeCertificateHash em DER", e);
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof OneTimeCertificateHash that)) return false;
        return hashAlgorithm.equals(that.hashAlgorithm)
                && Arrays.equals(documentHash, that.documentHash);
    }

    @Override
    public int hashCode() {
        return 31 * hashAlgorithm.hashCode() + Arrays.hashCode(documentHash);
    }
}
