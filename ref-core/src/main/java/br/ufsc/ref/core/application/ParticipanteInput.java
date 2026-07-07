package br.ufsc.ref.core.application;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Participante de um ato registral informado na submissão.
 *
 * <p>O papel deve ser um dos previstos para o tipo de ato (ver
 * {@link ModeloParticipantes}). Estes dados entram no JSON canônico que é
 * hasheado e embutido no OTC, e também populam a tabela
 * {@code participantes_atos}.</p>
 */
public record ParticipanteInput(
        String papel,
        String nome,
        String cpf,
        LocalDate dataNascimento
) {
    public ParticipanteInput {
        Objects.requireNonNull(papel, "papel");
        Objects.requireNonNull(nome, "nome");
        Objects.requireNonNull(cpf, "cpf");
        Objects.requireNonNull(dataNascimento, "dataNascimento");
    }
}
