package br.ufsc.labrec.poc.ac.issuer;

/**
 * Exceção lançada quando a emissão de um OTC falha.
 */
public class OTCIssuanceException extends Exception {
    public OTCIssuanceException(String message) {
        super(message);
    }

    public OTCIssuanceException(String message, Throwable cause) {
        super(message, cause);
    }
}
