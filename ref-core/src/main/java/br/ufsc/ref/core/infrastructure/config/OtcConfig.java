package br.ufsc.ref.core.infrastructure.config;

import br.ufsc.labrec.poc.ac.ca.CAKeyMaterial;
import br.ufsc.labrec.poc.ac.ca.CASetup;
import br.ufsc.labrec.poc.ac.issuer.BCOTCIssuer;
import br.ufsc.labrec.poc.ac.issuer.OTCIssuer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configura a AC e o emissor de OTCs como beans Spring.
 *
 * [REVISAR-BEATRIZ] Implementação in-memory (dev/teste). Para produção, substituir por
 * CAKeyMaterial que delega a assinatura a um HSM (ex: Kryptus via PKCS#11).
 */
@Configuration
public class OtcConfig {

    @Bean
    public CAKeyMaterial caKeyMaterial() throws Exception {
        return CASetup.generateEd25519CA("CN=ON-RCPN Root CA,O=ON-RCPN,C=BR", 10);
    }

    @Bean
    public OTCIssuer otcIssuer(CAKeyMaterial caKeyMaterial) {
        return new BCOTCIssuer(caKeyMaterial);
    }
}
