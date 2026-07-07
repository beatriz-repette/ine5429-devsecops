package br.ufsc.ref.core.application;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Dados de entrada para submissão de um ato registral.
 *
 * <p>Inclui os participantes do ato (registrado, pais, cônjuges, testemunhas,
 * conforme o tipo). Os participantes entram no JSON canônico que é hasheado e
 * embutido no OTC, de modo que o certificado vincule o <em>conteúdo</em> do ato,
 * não apenas sua posição no registro.</p>
 */
public record DadosDoAto(
        UUID serventiaId,
        String tipoAto,
        String livro,
        String folha,
        String termo,
        LocalDate dataAto,
        String operadorCpf,
        List<ParticipanteInput> participantes
) {
    public DadosDoAto {
        Objects.requireNonNull(serventiaId, "serventiaId");
        Objects.requireNonNull(tipoAto, "tipoAto");
        Objects.requireNonNull(livro, "livro");
        Objects.requireNonNull(folha, "folha");
        Objects.requireNonNull(termo, "termo");
        Objects.requireNonNull(dataAto, "dataAto");
        Objects.requireNonNull(operadorCpf, "operadorCpf");
        Objects.requireNonNull(participantes, "participantes");
        participantes = List.copyOf(participantes);
    }
}
