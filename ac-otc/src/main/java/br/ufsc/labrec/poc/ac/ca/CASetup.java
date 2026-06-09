package br.ufsc.labrec.poc.ac.ca;

import br.ufsc.labrec.poc.ac.spi.InMemoryKeyProvider;
import org.bouncycastle.asn1.x500.X500Name;
import org.bouncycastle.asn1.x509.BasicConstraints;
import org.bouncycastle.asn1.x509.Extension;
import org.bouncycastle.asn1.x509.KeyUsage;
import org.bouncycastle.cert.X509v3CertificateBuilder;
import org.bouncycastle.cert.jcajce.JcaX509CertificateConverter;
import org.bouncycastle.cert.jcajce.JcaX509v3CertificateBuilder;
import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.bouncycastle.operator.ContentSigner;
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder;

import java.math.BigInteger;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.SecureRandom;
import java.security.Security;
import java.security.cert.X509Certificate;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;

/**
 * Bootstrap da Autoridade Certificadora raiz da PoC.
 *
 * <p>Gera um par de chaves Ed25519 e produz um certificado X.509 v3
 * autoassinado representando a AC. O certificado é marcado como CA
 * (BasicConstraints com cA=true) e tem KeyUsage apropriado.</p>
 *
 * <p>Para a PoC, a AC é única e centralizada. A arquitetura prevê
 * regionalização/hierarquia em estágios futuros, mas isso é trabalho de
 * documentos posteriores.</p>
 */
public final class CASetup {

    static {
        if (Security.getProvider(BouncyCastleProvider.PROVIDER_NAME) == null) {
            Security.addProvider(new BouncyCastleProvider());
        }
    }

    private CASetup() {
        // utilitário
    }

    /**
     * Gera uma AC raiz com chave Ed25519 e certificado autoassinado válido
     * por {@code validityYears} anos.
     *
     * @param subjectDN    nome distinto do sujeito/emissor da AC (e.g.
     *                     {@code "CN=ON-RCPN Root CA,O=ON-RCPN,C=BR"})
     * @param validityYears anos de validade do certificado raiz
     * @return material criptográfico da AC, pronto para emitir OTCs
     */
    public static CAKeyMaterial generateEd25519CA(String subjectDN, int validityYears) throws Exception {
        KeyPairGenerator gen = KeyPairGenerator.getInstance("Ed25519", BouncyCastleProvider.PROVIDER_NAME);
        KeyPair caKeyPair = gen.generateKeyPair();

        X500Name issuer = new X500Name(subjectDN);
        BigInteger serial = new BigInteger(64, new SecureRandom()).abs().add(BigInteger.ONE);
        Instant notBefore = Instant.now().minus(1, ChronoUnit.MINUTES);
        Instant notAfter = notBefore.plus(validityYears * 365L, ChronoUnit.DAYS);

        X509v3CertificateBuilder builder = new JcaX509v3CertificateBuilder(
                issuer,
                serial,
                Date.from(notBefore),
                Date.from(notAfter),
                issuer,  // self-signed: subject == issuer
                caKeyPair.getPublic()
        );

        builder.addExtension(Extension.basicConstraints, true, new BasicConstraints(0));
        builder.addExtension(Extension.keyUsage, true,
                new KeyUsage(KeyUsage.keyCertSign | KeyUsage.cRLSign));

        ContentSigner signer = new JcaContentSignerBuilder("Ed25519")
                .setProvider(BouncyCastleProvider.PROVIDER_NAME)
                .build(caKeyPair.getPrivate());

        X509Certificate cert = new JcaX509CertificateConverter()
                .setProvider(BouncyCastleProvider.PROVIDER_NAME)
                .getCertificate(builder.build(signer));

        return new CAKeyMaterial(
                new InMemoryKeyProvider(caKeyPair, "Ed25519"),
                cert
        );
    }
}
