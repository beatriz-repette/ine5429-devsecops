package br.ufsc.ref.core;

import br.ufsc.ref.core.domain.model.AtoRegistral;
import br.ufsc.ref.core.domain.model.Averbacao;
import br.ufsc.ref.core.domain.model.ParticipanteAto;
import br.ufsc.ref.core.domain.model.Pessoa;
import br.ufsc.ref.core.domain.model.Serventia;
import br.ufsc.ref.core.domain.repository.AtoRegistralRepository;
import br.ufsc.ref.core.domain.repository.AverbacaoRepository;
import br.ufsc.ref.core.domain.repository.ParticipanteAtoRepository;
import br.ufsc.ref.core.domain.repository.PessoaRepository;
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

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Testcontainers
@Transactional
class AtoRegistralRepositoryIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired AtoRegistralRepository atoRegistralRepository;
    @Autowired ParticipanteAtoRepository participanteAtoRepository;
    @Autowired AverbacaoRepository averbacaoRepository;
    @Autowired ServentiaRepository serventiaRepository;
    @Autowired PessoaRepository pessoaRepository;

    private Serventia serventia;
    private Pessoa pessoa;

    @BeforeEach
    void setUp() {
        serventia = new Serventia();
        serventia.setCns("111111");
        serventia.setNome("Cartório Registro Civil");
        serventia.setMunicipio("Florianópolis");
        serventia.setUf("SC");
        serventiaRepository.save(serventia);

        pessoa = new Pessoa();
        pessoa.setNome("João da Silva");
        pessoa.setCpf("12345678901");
        pessoa.setDataNascimento(LocalDate.of(1990, 1, 1));
        pessoaRepository.save(pessoa);
    }

    @Test
    void deveSalvarERecuperarAtoRegistral() {
        AtoRegistral salvo = atoRegistralRepository.save(ato("NASCIMENTO"));

        assertThat(salvo.getId()).isNotNull();
        assertThat(salvo.getCriadoEm()).isNotNull();
        assertThat(atoRegistralRepository.findById(salvo.getId())).isPresent();
    }

    @Test
    void deveBuscarAtosPorServentia() {
        atoRegistralRepository.save(ato("CASAMENTO"));

        List<AtoRegistral> resultado = atoRegistralRepository.findByServentiaId(serventia.getId());

        assertThat(resultado).hasSize(1);
        assertThat(resultado.get(0).getTipoAto()).isEqualTo("CASAMENTO");
    }

    @Test
    void deveSalvarParticipanteEBuscarPorAto() {
        AtoRegistral ato = atoRegistralRepository.save(ato("NASCIMENTO"));

        ParticipanteAto participante = new ParticipanteAto();
        participante.setAto(ato);
        participante.setPessoa(pessoa);
        participante.setPapel("REGISTRADO");
        participanteAtoRepository.save(participante);

        List<ParticipanteAto> resultado = participanteAtoRepository.findByAtoId(ato.getId());

        assertThat(resultado).hasSize(1);
        assertThat(resultado.get(0).getPapel()).isEqualTo("REGISTRADO");
    }

    @Test
    void deveBuscarParticipacoesPorPessoa() {
        AtoRegistral ato = atoRegistralRepository.save(ato("CASAMENTO"));

        ParticipanteAto participante = new ParticipanteAto();
        participante.setAto(ato);
        participante.setPessoa(pessoa);
        participante.setPapel("CONJUGE_1");
        participanteAtoRepository.save(participante);

        List<ParticipanteAto> resultado = participanteAtoRepository.findByPessoaId(pessoa.getId());

        assertThat(resultado).hasSize(1);
        assertThat(resultado.get(0).getPapel()).isEqualTo("CONJUGE_1");
    }

    @Test
    void deveSalvarAverbacaoEBuscarPorAto() {
        AtoRegistral ato = atoRegistralRepository.save(ato("NASCIMENTO"));

        Averbacao averbacao = new Averbacao();
        averbacao.setAto(ato);
        averbacao.setTipoAverbacao("RETIFICACAO");
        averbacao.setDescricao("Correção do nome do pai");
        averbacao.setOperadorCpf("98765432100");
        averbacao.setDataAverbacao(LocalDate.now());
        averbacaoRepository.save(averbacao);

        List<Averbacao> resultado = averbacaoRepository.findByAtoId(ato.getId());

        assertThat(resultado).hasSize(1);
        assertThat(resultado.get(0).getTipoAverbacao()).isEqualTo("RETIFICACAO");
    }

    private AtoRegistral ato(String tipoAto) {
        AtoRegistral ato = new AtoRegistral();
        ato.setServentia(serventia);
        ato.setTipoAto(tipoAto);
        ato.setLivro("A");
        ato.setFolha("01");
        ato.setTermo("001");
        ato.setDataAto(LocalDate.of(2024, 1, 15));
        ato.setOperadorCpf("12345678901");
        return ato;
    }
}
