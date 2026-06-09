package br.ufsc.labrec.poc.ac.asn1;

import org.bouncycastle.asn1.ASN1ObjectIdentifier;

/**
 * Object Identifiers (OIDs) provisórios para o modelo OTC.
 *
 * <p>O artigo de referência (Mayr et al., 2024) afirma que o OID definitivo
 * da extensão {@code OneTimeCertificateHash} "yet to be defined in future
 * standards". Para a prova de conceito, adotamos um OID sob o arc privado da
 * IANA Private Enterprise Number (PEN) {@code 1.3.6.1.4.1.99999}, claramente
 * identificável como placeholder.</p>
 *
 * <p>Quando o OID definitivo for padronizado (em RFC ou em norma do CNJ
 * por ocasião do deploy do REF), basta substituir o valor aqui.</p>
 */
public final class OTCObjectIdentifiers {

    /** Arc raiz privado (placeholder) para a PoC do REF/RCPN. */
    public static final ASN1ObjectIdentifier ARC_REF =
            new ASN1ObjectIdentifier("1.3.6.1.4.1.99999.1");

    /**
     * Extensão {@code OneTimeCertificateHash}, conforme Seção III-A do
     * artigo de referência. Identifica o vínculo único entre o certificado
     * e o documento ao qual ele se aplica.
     */
    public static final ASN1ObjectIdentifier ID_CE_ONE_TIME_CERTIFICATE_HASH =
            ARC_REF.branch("1");

    private OTCObjectIdentifiers() {
        // sem instanciação
    }
}
