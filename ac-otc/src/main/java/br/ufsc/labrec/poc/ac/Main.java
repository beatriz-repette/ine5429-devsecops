package br.ufsc.labrec.poc.ac;

import br.ufsc.labrec.poc.ac.asn1.OTCObjectIdentifiers;
import br.ufsc.labrec.poc.ac.asn1.OneTimeCertificateHash;
import br.ufsc.labrec.poc.ac.ca.CAKeyMaterial;
import br.ufsc.labrec.poc.ac.ca.CASetup;
import br.ufsc.labrec.poc.ac.issuer.BCOTCIssuer;
import br.ufsc.labrec.poc.ac.issuer.OTCIssueRequest;
import br.ufsc.labrec.poc.ac.issuer.OTCIssueResponse;
import br.ufsc.labrec.poc.ac.issuer.OTCIssuer;
import org.bouncycastle.asn1.ASN1OctetString;
import org.bouncycastle.asn1.nist.NISTObjectIdentifiers;
import org.bouncycastle.jce.provider.BouncyCastleProvider;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.MessageDigest;
import java.security.Security;
import java.security.cert.X509Certificate;
import java.util.HexFormat;

/**
 * Demonstração interativa da emissão de um OTC.
 *
 * <p>Executa o fluxo completo conforme Mayr et al. (2024), Figura 2:</p>
 * <ol>
 *   <li>bootstrap da AC raiz (Ed25519);</li>
 *   <li>geração de par de chaves do solicitante;</li>
 *   <li>cálculo do hash SHA-256 de um documento de exemplo;</li>
 *   <li>pedido de OTC à AC;</li>
 *   <li>inspeção do certificado emitido, com verificação do vínculo
 *       documento--certificado e da assinatura da AC.</li>
 * </ol>
 */
public class Main {

    public static void main(String[] args) throws Exception {
        if (Security.getProvider(BouncyCastleProvider.PROVIDER_NAME) == null) {
            Security.addProvider(new BouncyCastleProvider());
        }

        System.out.println("=== PoC OTC - REF/RCPN ===");
        System.out.println("Demonstração de emissão de Certificado de Uso Único\n");

        // 1. Bootstrap da AC
        System.out.println("[1] Gerando AC raiz (Ed25519)...");
        long t0 = System.nanoTime();
        CAKeyMaterial ca = CASetup.generateEd25519CA(
                "CN=ON-RCPN Root CA,O=ON-RCPN,C=BR", 5);
        long t1 = System.nanoTime();
        System.out.printf("    AC pronta em %.2f ms%n", (t1 - t0) / 1_000_000.0);
        System.out.println("    Sujeito: " + ca.getCertificate().getSubjectX500Principal());
        System.out.println("    Algoritmo: " + ca.getKeyProvider().getSignatureAlgorithm());
        System.out.println();

        // 2. Solicitante: par de chaves da serventia
        System.out.println("[2] Gerando par de chaves da serventia (Ed25519)...");
        t0 = System.nanoTime();
        KeyPair userKeyPair = KeyPairGenerator.getInstance("Ed25519", "BC").generateKeyPair();
        t1 = System.nanoTime();
        System.out.printf("    Par gerado em %.2f ms%n%n", (t1 - t0) / 1_000_000.0);

        // 3. Documento e hash
        String docStr = "Ato de nascimento - João da Silva - 15/03/2026 - Serventia 001";
        System.out.println("[3] Documento de exemplo:");
        System.out.println("    \"" + docStr + "\"");
        byte[] docBytes = docStr.getBytes();
        byte[] docHash = MessageDigest.getInstance("SHA-256").digest(docBytes);
        System.out.println("    SHA-256 = " + HexFormat.of().formatHex(docHash));
        System.out.println();

        // 4. Pedido de OTC
        System.out.println("[4] Emitindo OTC...");
        OTCIssuer issuer = new BCOTCIssuer(ca);
        OTCIssueRequest request = new OTCIssueRequest(
                userKeyPair.getPublic(),
                "CN=Beatriz Repette,OU=Serventia 001,O=ON-RCPN,C=BR",
                docHash,
                NISTObjectIdentifiers.id_sha256.getId()
        );
        t0 = System.nanoTime();
        OTCIssueResponse response = issuer.issue(request);
        t1 = System.nanoTime();
        X509Certificate otc = response.certificate();
        System.out.printf("    OTC emitido em %.2f ms%n", (t1 - t0) / 1_000_000.0);
        System.out.println("    Serial: " + otc.getSerialNumber());
        System.out.println("    Sujeito: " + otc.getSubjectX500Principal());
        System.out.println("    Emissor: " + otc.getIssuerX500Principal());
        System.out.println("    notBefore: " + otc.getNotBefore());
        System.out.println("    notAfter: " + otc.getNotAfter());
        System.out.println();

        // 5. Verificações
        System.out.println("[5] Verificando OTC...");

        // 5a. Assinatura da AC
        otc.verify(ca.getCertificate().getPublicKey(), BouncyCastleProvider.PROVIDER_NAME);
        System.out.println("    [OK] Assinatura da AC válida");

        // 5b. Extensão crítica presente
        String otcOid = OTCObjectIdentifiers.ID_CE_ONE_TIME_CERTIFICATE_HASH.getId();
        if (otc.getCriticalExtensionOIDs().contains(otcOid)) {
            System.out.println("    [OK] Extensão OneTimeCertificateHash presente e CRÍTICA");
        } else {
            System.out.println("    [FALHA] Extensão OneTimeCertificateHash ausente ou não-crítica");
            System.exit(1);
        }

        // 5c. Vínculo documento-certificado
        byte[] extValue = otc.getExtensionValue(otcOid);
        byte[] inner = ASN1OctetString.getInstance(extValue).getOctets();
        OneTimeCertificateHash embedded = OneTimeCertificateHash.getInstance(inner);
        if (java.util.Arrays.equals(docHash, embedded.getDocumentHash())) {
            System.out.println("    [OK] Hash embutido = hash do documento");
        } else {
            System.out.println("    [FALHA] Hash embutido NÃO bate com hash do documento");
            System.exit(1);
        }

        // 5d. Demonstração de tampering: documento alterado
        System.out.println();
        System.out.println("[6] Simulando documento adulterado...");
        String tamperedStr = docStr.replace("15/03/2026", "15/03/2027");
        byte[] tamperedHash = MessageDigest.getInstance("SHA-256").digest(tamperedStr.getBytes());
        System.out.println("    Adulteração: data alterada para 15/03/2027");
        System.out.println("    SHA-256 adulterado = " + HexFormat.of().formatHex(tamperedHash));
        if (java.util.Arrays.equals(tamperedHash, embedded.getDocumentHash())) {
            System.out.println("    [INESPERADO] Hash adulterado coincide com embutido?!");
        } else {
            System.out.println("    [OK] Hash adulterado é DIFERENTE do embutido -> verificação falharia");
        }

        System.out.println();
        System.out.println("=== Demonstração concluída ===");
    }
}
