package br.ufsc.labrec.poc.ac.issuer;

import br.ufsc.labrec.poc.ac.asn1.OTCObjectIdentifiers;
import br.ufsc.labrec.poc.ac.asn1.OneTimeCertificateHash;
import br.ufsc.labrec.poc.ac.ca.CAKeyMaterial;
import br.ufsc.labrec.poc.ac.ca.CASetup;
import org.bouncycastle.asn1.ASN1OctetString;
import org.bouncycastle.asn1.nist.NISTObjectIdentifiers;
import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import javax.security.auth.x500.X500Principal;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.MessageDigest;
import java.security.Security;
import java.security.cert.X509Certificate;
import java.util.Date;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class BCOTCIssuerEndToEndTest {

    @BeforeAll
    static void setupProvider() {
        if (Security.getProvider(BouncyCastleProvider.PROVIDER_NAME) == null) {
            Security.addProvider(new BouncyCastleProvider());
        }
    }

    @Test
    void issuesAndVerifiesOTCBoundToDocument() throws Exception {
        // 1. Setup: AC raiz + serventia com par de chaves
        CAKeyMaterial ca = CASetup.generateEd25519CA("CN=ON-RCPN Root CA,O=ON-RCPN,C=BR", 5);
        OTCIssuer issuer = new BCOTCIssuer(ca);

        KeyPair userKeyPair = KeyPairGenerator.getInstance("Ed25519", "BC").generateKeyPair();

        // 2. Documento a ser assinado
        byte[] document = "Ato registral fictício para teste".getBytes();
        byte[] docHash = MessageDigest.getInstance("SHA-256").digest(document);

        // 3. Emissão do OTC
        OTCIssueRequest req = new OTCIssueRequest(
                userKeyPair.getPublic(),
                "CN=Beatriz Repette,OU=Serventia 001,O=ON-RCPN,C=BR",
                docHash,
                NISTObjectIdentifiers.id_sha256.getId()
        );
        OTCIssueResponse resp = issuer.issue(req);
        X509Certificate otc = resp.certificate();

        // 4. Verificação básica do certificado
        assertNotNull(otc);
        assertEquals(userKeyPair.getPublic(), otc.getPublicKey());
        // X500Principal.getName() retorna RFC 2253 (ordem inversa da string de entrada)
        String subjectName = otc.getSubjectX500Principal().getName();
        assertTrue(subjectName.contains("CN=Beatriz Repette"), "subject deve conter CN=Beatriz Repette");
        assertTrue(subjectName.contains("OU=Serventia 001"), "subject deve conter OU=Serventia 001");
        assertTrue(subjectName.contains("O=ON-RCPN"), "subject deve conter O=ON-RCPN");
        assertTrue(subjectName.contains("C=BR"), "subject deve conter C=BR");

        // 5. Verificação da cadeia: a assinatura do OTC bate com a chave da AC
        otc.verify(ca.getCertificate().getPublicKey(), BouncyCastleProvider.PROVIDER_NAME);

        // 6. notAfter é arbitrariamente longe (ano 9999)
        Date notAfter = otc.getNotAfter();
        assertTrue(notAfter.getYear() + 1900 >= 9999,
                "notAfter deveria estar em 9999, está em " + (notAfter.getYear() + 1900));

        // 7. Extensão OneTimeCertificateHash está presente e é CRÍTICA
        Set<String> criticalOids = otc.getCriticalExtensionOIDs();
        String otcOid = OTCObjectIdentifiers.ID_CE_ONE_TIME_CERTIFICATE_HASH.getId();
        assertTrue(criticalOids.contains(otcOid),
                "Extensão OneTimeCertificateHash deveria ser CRÍTICA");

        // 8. O hash embutido na extensão bate com o hash do documento
        byte[] extValue = otc.getExtensionValue(otcOid);
        assertNotNull(extValue, "Extensão OneTimeCertificateHash não encontrada");

        // extValue vem encapsulado em um OCTET STRING externo
        byte[] inner = ASN1OctetString.getInstance(extValue).getOctets();
        OneTimeCertificateHash decoded = OneTimeCertificateHash.getInstance(inner);

        assertArrayEquals(docHash, decoded.getDocumentHash(),
                "Hash embutido no OTC deve coincidir com hash do documento");
        assertEquals(NISTObjectIdentifiers.id_sha256,
                decoded.getHashAlgorithm().getAlgorithm());
    }

    @Test
    void detectsDocumentTampering() throws Exception {
        // Demonstra a propriedade central do OTC: alteração do documento
        // resulta em hash diferente do embutido no certificado.
        CAKeyMaterial ca = CASetup.generateEd25519CA("CN=ON-RCPN Root CA,O=ON-RCPN,C=BR", 5);
        OTCIssuer issuer = new BCOTCIssuer(ca);
        KeyPair userKeyPair = KeyPairGenerator.getInstance("Ed25519", "BC").generateKeyPair();

        byte[] originalDoc = "Nascimento de João Silva, 15/03/2026".getBytes();
        byte[] tamperedDoc = "Nascimento de João Silva, 15/03/2027".getBytes();

        byte[] originalHash = MessageDigest.getInstance("SHA-256").digest(originalDoc);
        byte[] tamperedHash = MessageDigest.getInstance("SHA-256").digest(tamperedDoc);

        OTCIssueRequest req = new OTCIssueRequest(
                userKeyPair.getPublic(),
                "CN=Serventia Teste,O=ON-RCPN,C=BR",
                originalHash,
                NISTObjectIdentifiers.id_sha256.getId()
        );
        X509Certificate otc = issuer.issue(req).certificate();

        // Extrai o hash embutido
        String otcOid = OTCObjectIdentifiers.ID_CE_ONE_TIME_CERTIFICATE_HASH.getId();
        byte[] extValue = otc.getExtensionValue(otcOid);
        byte[] inner = ASN1OctetString.getInstance(extValue).getOctets();
        byte[] embeddedHash = OneTimeCertificateHash.getInstance(inner).getDocumentHash();

        // O hash embutido bate com o documento original, NÃO com o adulterado
        assertArrayEquals(originalHash, embeddedHash);
        assertFalse(java.util.Arrays.equals(tamperedHash, embeddedHash),
                "Hash do documento adulterado NÃO deveria bater com o embutido");
    }

    @Test
    void eachIssuanceProducesUniqueSerial() throws Exception {
        // OTCs distintos devem ter seriais distintos, mesmo emitidos pela
        // mesma AC para o mesmo sujeito. Importante para auditoria.
        CAKeyMaterial ca = CASetup.generateEd25519CA("CN=Test CA,O=Test,C=BR", 5);
        OTCIssuer issuer = new BCOTCIssuer(ca);
        KeyPair userKeyPair = KeyPairGenerator.getInstance("Ed25519", "BC").generateKeyPair();

        byte[] hash1 = MessageDigest.getInstance("SHA-256").digest("doc1".getBytes());
        byte[] hash2 = MessageDigest.getInstance("SHA-256").digest("doc2".getBytes());

        OTCIssueRequest r1 = new OTCIssueRequest(userKeyPair.getPublic(),
                "CN=User,O=Test,C=BR", hash1, NISTObjectIdentifiers.id_sha256.getId());
        OTCIssueRequest r2 = new OTCIssueRequest(userKeyPair.getPublic(),
                "CN=User,O=Test,C=BR", hash2, NISTObjectIdentifiers.id_sha256.getId());

        X509Certificate c1 = issuer.issue(r1).certificate();
        X509Certificate c2 = issuer.issue(r2).certificate();

        assertNotEquals(c1.getSerialNumber(), c2.getSerialNumber(),
                "Seriais de OTCs distintos devem ser únicos");
    }
}
