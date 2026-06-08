package br.ufsc.ref.core.infrastructure.util;

import java.security.SecureRandom;
import java.util.UUID;

public final class UuidV7 {

    private static final SecureRandom RANDOM = new SecureRandom();

    private UuidV7() {}

    public static UUID generate() {
        long ts = System.currentTimeMillis();
        // bits 63-16: timestamp (48 bits), 15-12: version 7, 11-0: random
        long msb = (ts << 16) | 0x7000L | (RANDOM.nextLong() & 0x0FFFL);
        // bits 63-62: variant 10, 61-0: random
        long lsb = (RANDOM.nextLong() & 0x3FFFFFFFFFFFFFFFL) | 0x8000000000000000L;
        return new UUID(msb, lsb);
    }
}
