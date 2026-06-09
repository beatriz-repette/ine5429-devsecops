package br.ufsc.labrec.poc.ac.asn1;

import org.bouncycastle.asn1.ASN1Sequence;
import org.bouncycastle.asn1.nist.NISTObjectIdentifiers;
import org.bouncycastle.asn1.x509.AlgorithmIdentifier;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class OneTimeCertificateHashTest {

    @Test
    void roundtripEncodeDecode() {
        AlgorithmIdentifier sha256 = new AlgorithmIdentifier(NISTObjectIdentifiers.id_sha256);
        byte[] hash = new byte[32];
        for (int i = 0; i < hash.length; i++) hash[i] = (byte) i;

        OneTimeCertificateHash original = new OneTimeCertificateHash(sha256, hash);
        byte[] encoded = original.toDEREncoded();

        OneTimeCertificateHash decoded = OneTimeCertificateHash.getInstance(
                ASN1Sequence.getInstance(encoded)
        );

        assertEquals(sha256, decoded.getHashAlgorithm());
        assertArrayEquals(hash, decoded.getDocumentHash());
        assertEquals(original, decoded);
    }

    @Test
    void rejectsEmptyHash() {
        AlgorithmIdentifier sha256 = new AlgorithmIdentifier(NISTObjectIdentifiers.id_sha256);
        assertThrows(IllegalArgumentException.class,
                () -> new OneTimeCertificateHash(sha256, new byte[0]));
    }

    @Test
    void defensiveCopyOnConstruction() {
        AlgorithmIdentifier sha256 = new AlgorithmIdentifier(NISTObjectIdentifiers.id_sha256);
        byte[] hash = new byte[]{1, 2, 3, 4};
        OneTimeCertificateHash otc = new OneTimeCertificateHash(sha256, hash);

        // Alterar o array original NÃO deve afetar a instância
        hash[0] = 99;
        assertEquals(1, otc.getDocumentHash()[0]);
    }

    @Test
    void defensiveCopyOnRead() {
        AlgorithmIdentifier sha256 = new AlgorithmIdentifier(NISTObjectIdentifiers.id_sha256);
        OneTimeCertificateHash otc = new OneTimeCertificateHash(sha256, new byte[]{1, 2, 3});

        byte[] read1 = otc.getDocumentHash();
        read1[0] = 99;

        byte[] read2 = otc.getDocumentHash();
        assertEquals(1, read2[0]);
    }
}
