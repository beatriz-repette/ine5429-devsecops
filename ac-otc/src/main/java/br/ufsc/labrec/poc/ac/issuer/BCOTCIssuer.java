package br.ufsc.labrec.poc.ac.issuer;

import br.ufsc.labrec.poc.ac.asn1.OTCObjectIdentifiers;
import br.ufsc.labrec.poc.ac.asn1.OneTimeCertificateHash;
import br.ufsc.labrec.poc.ac.ca.CAKeyMaterial;
import org.bouncycastle.asn1.ASN1ObjectIdentifier;
import org.bouncycastle.asn1.x500.X500Name;
import org.bouncycastle.asn1.x509.AlgorithmIdentifier;
import org.bouncycastle.asn1.x509.Extension;
import org.bouncycastle.asn1.x509.KeyUsage;
import org.bouncycastle.asn1.x509.SubjectPublicKeyInfo;
import org.bouncycastle.cert.X509v3CertificateBuilder;
import org.bouncycastle.cert.jcajce.JcaX509CertificateConverter;
import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.bouncycastle.operator.ContentSigner;
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigInteger;
import java.security.SecureRandom;
import java.security.Security;
import java.security.cert.X509Certificate;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.Objects;

/**
 * Implementação de {@link OTCIssuer} baseada em Bouncy Castle.
 *
 * <p>Para cada pedido, esta implementação:</p>
 * <ol>
 *   <li>monta um certificado X.509 v3 com o sujeito e a chave pública do
 *       solicitante;</li>
 *   <li>define {@code notBefore = agora - 1 minuto} (tolerância a clock skew)
 *       e {@code notAfter = 9999-12-31T23:59:59Z} (RFC 5280 §4.1.2.5
 *       permite GeneralizedTime para datas futuras);</li>
 *   <li>adiciona a extensão CRÍTICA
 *       {@link OneTimeCertificateHash} vinculando o certificado ao hash
 *       do documento;</li>
 *   <li>adiciona {@code KeyUsage = digitalSignature, nonRepudiation};</li>
 *   <li>assina o certificado com a chave privada da AC.</li>
 * </ol>
 *
 * <p>Esta implementação é thread-safe desde que o {@link CAKeyMaterial}
 * subjacente também o seja.</p>
 */
public class BCOTCIssuer implements OTCIssuer {

    private static final Logger LOG = LoggerFactory.getLogger(BCOTCIssuer.class);

    /** Final da validade dos OTCs: ano 9999, conforme convenção do artigo. */
    private static final Date FAR_FUTURE = Date.from(
            OffsetDateTime.of(9999, 12, 31, 23, 59, 59, 0, ZoneOffset.UTC).toInstant()
    );

    static {
        if (Security.getProvider(BouncyCastleProvider.PROVIDER_NAME) == null) {
            Security.addProvider(new BouncyCastleProvider());
        }
    }

    private final CAKeyMaterial ca;
    private final SecureRandom serialRandom = new SecureRandom();

    public BCOTCIssuer(CAKeyMaterial ca) {
        this.ca = Objects.requireNonNull(ca, "ca");
    }

    @Override
    public OTCIssueResponse issue(OTCIssueRequest request) throws OTCIssuanceException {
        Objects.requireNonNull(request, "request");

        try {
            X500Name issuer = X500Name.getInstance(
                    ca.getCertificate().getSubjectX500Principal().getEncoded()
            );
            X500Name subject = new X500Name(request.subjectDN());

            // Serial aleatório de 64 bits, positivo e não-zero
            BigInteger serial = new BigInteger(64, serialRandom).abs().add(BigInteger.ONE);

            // notBefore: agora menos 1 minuto para tolerar clock skew entre serventia e AC
            Date notBefore = Date.from(Instant.now().minus(1, ChronoUnit.MINUTES));

            SubjectPublicKeyInfo subjectPubKeyInfo = SubjectPublicKeyInfo.getInstance(
                    request.subjectPublicKey().getEncoded()
            );

            X509v3CertificateBuilder builder = new X509v3CertificateBuilder(
                    issuer,
                    serial,
                    notBefore,
                    FAR_FUTURE,
                    subject,
                    subjectPubKeyInfo
            );

            // KeyUsage: assinatura digital e não-repúdio
            builder.addExtension(Extension.keyUsage, true,
                    new KeyUsage(KeyUsage.digitalSignature | KeyUsage.nonRepudiation));

            // Extensão crítica OneTimeCertificateHash
            AlgorithmIdentifier hashAlg = new AlgorithmIdentifier(
                    new ASN1ObjectIdentifier(request.hashAlgorithmOid())
            );
            OneTimeCertificateHash otcExt = new OneTimeCertificateHash(hashAlg, request.documentHash());
            builder.addExtension(
                    OTCObjectIdentifiers.ID_CE_ONE_TIME_CERTIFICATE_HASH,
                    true,  // CRITICAL, conforme Mayr et al. (2024) Seção III-A
                    otcExt
            );

            // Assina com a chave da AC
            ContentSigner signer = new JcaContentSignerBuilder(ca.getKeyProvider().getSignatureAlgorithm())
                    .setProvider(BouncyCastleProvider.PROVIDER_NAME)
                    .build(ca.getKeyProvider().getPrivateKey());

            X509Certificate cert = new JcaX509CertificateConverter()
                    .setProvider(BouncyCastleProvider.PROVIDER_NAME)
                    .getCertificate(builder.build(signer));

            LOG.debug("OTC emitido: serial={} subject={} docHashLen={}",
                    serial, request.subjectDN(), request.documentHash().length);

            return new OTCIssueResponse(cert);

        } catch (Exception e) {
            throw new OTCIssuanceException("Falha ao emitir OTC: " + e.getMessage(), e);
        }
    }
}
