package br.ufsc.ref.core;

import br.ufsc.ref.core.domain.model.Serventia;
import br.ufsc.ref.core.domain.repository.ServentiaRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Testcontainers
class ServentiaRepositoryIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    ServentiaRepository serventiaRepository;

    @Test
    void deveSalvarERecuperarPorCns() {
        Serventia s = new Serventia();
        s.setCns("123456");
        s.setNome("Cartório de Registro Civil de Florianópolis");
        s.setMunicipio("Florianópolis");
        s.setUf("SC");

        Serventia salva = serventiaRepository.save(s);

        assertThat(salva.getId()).isNotNull();
        assertThat(salva.getCriadoEm()).isNotNull();

        Optional<Serventia> encontrada = serventiaRepository.findByCns("123456");
        assertThat(encontrada).isPresent();
        assertThat(encontrada.get().getNome())
                .isEqualTo("Cartório de Registro Civil de Florianópolis");
    }

    @Test
    void idDeveSerUuidV7OrdenadoPorTimestamp() {
        Serventia s1 = new Serventia();
        s1.setCns("000001");
        s1.setNome("Serventia Um");
        s1.setMunicipio("São José");
        s1.setUf("SC");

        Serventia s2 = new Serventia();
        s2.setCns("000002");
        s2.setNome("Serventia Dois");
        s2.setMunicipio("Palhoça");
        s2.setUf("SC");

        serventiaRepository.save(s1);
        serventiaRepository.save(s2);

        // UUID v7 gerados sequencialmente devem ser ordenáveis lexicograficamente
        assertThat(s1.getId().toString()).isLessThan(s2.getId().toString());
    }
}
