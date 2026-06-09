package br.ufsc.ref.core.application;

import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

/**
 * Dados de entrada para submissão de um ato registral.
 *
 * [REVISAR-BEATRIZ] Participantes omitidos nesta versão — ver INTEGRACAO_NOTAS.md.
 */
public record DadosDoAto(
        UUID serventiaId,
        String tipoAto,
        String livro,
        String folha,
        String termo,
        LocalDate dataAto,
        String operadorCpf
) {
    public DadosDoAto {
        Objects.requireNonNull(serventiaId, "serventiaId");
        Objects.requireNonNull(tipoAto, "tipoAto");
        Objects.requireNonNull(livro, "livro");
        Objects.requireNonNull(folha, "folha");
        Objects.requireNonNull(termo, "termo");
        Objects.requireNonNull(dataAto, "dataAto");
        Objects.requireNonNull(operadorCpf, "operadorCpf");
    }
}
