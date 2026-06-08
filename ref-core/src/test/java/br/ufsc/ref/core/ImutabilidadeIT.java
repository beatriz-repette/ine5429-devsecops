package br.ufsc.ref.core;

import br.ufsc.ref.core.infrastructure.util.UuidV7;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Testcontainers
@Transactional
class ImutabilidadeIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    JdbcTemplate jdbcTemplate;

    private UUID serventiaId;

    @BeforeEach
    void setUp() {
        serventiaId = UuidV7.generate();
        jdbcTemplate.update(
            "INSERT INTO serventias (id, cns, nome, municipio, uf, criado_em) VALUES (?, ?, ?, ?, ?, NOW())",
            serventiaId, "999999", "Cartório Imutabilidade", "Joinville", "SC"
        );
    }

    @Test
    void deveBloquearUpdateEmServentias() {
        assertThatThrownBy(() ->
            jdbcTemplate.update("UPDATE serventias SET nome = ? WHERE id = ?", "Modificado", serventiaId)
        ).isInstanceOf(DataAccessException.class);
    }

    @Test
    void deveBloquearDeleteEmServentias() {
        assertThatThrownBy(() ->
            jdbcTemplate.update("DELETE FROM serventias WHERE id = ?", serventiaId)
        ).isInstanceOf(DataAccessException.class);
    }

    @Test
    void deveBloquearUpdateEmPessoas() {
        UUID pessoaId = UuidV7.generate();
        jdbcTemplate.update(
            "INSERT INTO pessoas (id, nome, cpf, data_nascimento, criado_em) VALUES (?, ?, ?, ?, NOW())",
            pessoaId, "Maria Silva", "11122233344", LocalDate.of(1985, 5, 20)
        );

        assertThatThrownBy(() ->
            jdbcTemplate.update("UPDATE pessoas SET nome = ? WHERE id = ?", "Modificado", pessoaId)
        ).isInstanceOf(DataAccessException.class);
    }

    @Test
    void deveBloquearUpdateEmAtosRegistrais() {
        UUID atoId = UuidV7.generate();
        jdbcTemplate.update(
            "INSERT INTO atos_registrais (id, serventia_id, tipo_ato, livro, folha, termo, data_ato, operador_cpf, criado_em) " +
            "VALUES (?, ?, ?, ?, ?, ?, ?, ?, NOW())",
            atoId, serventiaId, "NASCIMENTO", "A", "01", "001", LocalDate.of(2024, 1, 15), "12345678901"
        );

        assertThatThrownBy(() ->
            jdbcTemplate.update("UPDATE atos_registrais SET tipo_ato = ? WHERE id = ?", "OBITO", atoId)
        ).isInstanceOf(DataAccessException.class);
    }

    @Test
    void deveBloquearUpdateEmNinBlocos() {
        UUID blocoId = UuidV7.generate();
        jdbcTemplate.update(
            "INSERT INTO nin_blocos (id, serventia_id, tipo_ato, numero_inicio, numero_fim, alocado_em) " +
            "VALUES (?, ?, ?, ?, ?, NOW())",
            blocoId, serventiaId, "NASCIMENTO", 1L, 1000L
        );

        assertThatThrownBy(() ->
            jdbcTemplate.update("UPDATE nin_blocos SET numero_fim = ? WHERE id = ?", 2000L, blocoId)
        ).isInstanceOf(DataAccessException.class);
    }

    @Test
    void deveBloquearUpdateEmTrilhaAuditoria() {
        UUID trilhaId = UuidV7.generate();
        UUID registroId = UuidV7.generate();
        String hashZero = "0".repeat(64);
        String hashUm   = "a".repeat(64);

        jdbcTemplate.update(
            "INSERT INTO trilha_auditoria (id, operacao, operador_cpf, serventia_id, timestamp_utc, hash_anterior, hash_atual, tabela_ref, registro_id) " +
            "VALUES (?, ?, ?, ?, NOW(), ?, ?, ?, ?)",
            trilhaId, "NASCIMENTO_INSERT", "12345678901", serventiaId, hashZero, hashUm, "atos_registrais", registroId
        );

        assertThatThrownBy(() ->
            jdbcTemplate.update("UPDATE trilha_auditoria SET operacao = ? WHERE id = ?", "MODIFICADO", trilhaId)
        ).isInstanceOf(DataAccessException.class);
    }
}
