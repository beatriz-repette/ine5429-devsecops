import java.security.*;
import java.security.spec.ECGenParameterSpec;
import java.io.*;
import java.nio.file.*;

public class TestSoftHSM {
    public static void main(String[] args) throws Exception {
        String libraryPath = args[0];
        char[] pin = (args.length > 1 ? args[1] : "1234").toCharArray();

        // Java 9+ configure() espera caminho de arquivo de configuração
        File configFile = File.createTempFile("softhsm2-", ".cfg");
        configFile.deleteOnExit();
        // slotListIndex = 0 seleciona o primeiro slot da lista (token inicializado),
        // independente do slot ID que o SoftHSM2 reatribui após o init-token.
        Files.writeString(configFile.toPath(),
            "name = SoftHSM2\n" +
            "library = " + libraryPath + "\n" +
            "slotListIndex = 0\n"
        );

        Provider p = Security.getProvider("SunPKCS11");
        if (p == null) {
            throw new RuntimeException("Provedor SunPKCS11 não encontrado no JDK.");
        }
        p = p.configure(configFile.getAbsolutePath());
        Security.addProvider(p);

        // Login com o PIN do usuário: a geração de chave cria objeto no token
        // e exige sessão autenticada (senão CKR_USER_NOT_LOGGED_IN).
        KeyStore ks = KeyStore.getInstance("PKCS11", p);
        ks.load(null, pin);

        KeyPairGenerator kpg = KeyPairGenerator.getInstance("EC", "SunPKCS11-SoftHSM2");
        kpg.initialize(new ECGenParameterSpec("secp256r1"));
        KeyPair kp = kpg.generateKeyPair();
        System.out.println("OK — chave gerada no SoftHSM2: " +
            kp.getPublic().getAlgorithm());
    }
}
