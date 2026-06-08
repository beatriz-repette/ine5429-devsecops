package br.ufsc.ref.core;

import br.ufsc.ref.core.domain.model.NinBloco;
import br.ufsc.ref.core.domain.model.Serventia;
import br.ufsc.ref.core.domain.repository.NinBlocoRepository;
import br.ufsc.ref.core.domain.repository.ServentiaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Testcontainers
@Transactional
class NinBlocoRepositoryIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired NinBlocoRepository ninBlocoRepository;
    @Autowired ServentiaRepository serventiaRepository;

    private Serventia serventia;

    @BeforeEach
    void setUp() {
        serventia = new Serventia();
        serventia.setCns("555555");
        serventia.setNome("Cartório NIN");
        serventia.setMunicipio("Joinville");
        serventia.setUf("SC");
        serventiaRepository.save(serventia);
    }

    @Test
    void deveSalvarERecuperarBlocoNin() {
        NinBloco bloco = new NinBloco();
        bloco.setServentia(serventia);
        bloco.setTipoAto("NASCIMENTO");
        bloco.setNumeroInicio(1L);
        bloco.setNumeroFim(1000L);
        ninBlocoRepository.save(bloco);

        assertThat(ninBlocoRepository.findById(bloco.getId())).isPresent();
        assertThat(bloco.getAlocadoEm()).isNotNull();
    }

    @Test
    void deveBuscarBlocosPorServentiaETipoAto() {
        NinBloco bloco1 = bloco("NASCIMENTO", 1L,    1000L);
        NinBloco bloco2 = bloco("NASCIMENTO", 1001L, 2000L);
        NinBloco bloco3 = bloco("CASAMENTO",  1L,    500L);
        ninBlocoRepository.saveAll(List.of(bloco1, bloco2, bloco3));

        List<NinBloco> nascimentos = ninBlocoRepository
            .findByServentiaIdAndTipoAto(serventia.getId(), "NASCIMENTO");

        assertThat(nascimentos).hasSize(2);
        assertThat(nascimentos).allMatch(b -> b.getTipoAto().equals("NASCIMENTO"));
    }

    private NinBloco bloco(String tipoAto, long inicio, long fim) {
        NinBloco b = new NinBloco();
        b.setServentia(serventia);
        b.setTipoAto(tipoAto);
        b.setNumeroInicio(inicio);
        b.setNumeroFim(fim);
        return b;
    }
}
