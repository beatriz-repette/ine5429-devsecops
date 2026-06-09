package br.ufsc.labrec.poc.ac.issuer;

/**
 * Emissor de Certificados de Uso Único (OTC).
 *
 * <p>Cada chamada a {@link #issue(OTCIssueRequest)} gera um certificado X.509
 * novo, com extensão crítica {@code OneTimeCertificateHash} vinculando o
 * certificado ao hash do documento fornecido. O certificado tem {@code notAfter}
 * arbitrariamente longo (ano 9999), pois o modelo OTC dispensa revogação no
 * nível do usuário e os atributos são garantidamente frescos no momento da
 * emissão (Mayr et al., 2024, Proposição 1).</p>
 */
public interface OTCIssuer {

    /**
     * Emite um novo OTC para o pedido fornecido.
     *
     * @throws OTCIssuanceException se a emissão falhar por motivo
     *         relacionado a criptografia, codificação ASN.1 ou validação
     *         de entrada
     */
    OTCIssueResponse issue(OTCIssueRequest request) throws OTCIssuanceException;
}
