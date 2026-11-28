package br.ufsc.ref.core.api;

import br.ufsc.ref.core.application.DadosDoAto;
import br.ufsc.ref.core.application.ParticipanteInput;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record AtoRequest(
        @NotNull UUID serventiaId,
        @NotBlank @Size(max = 50) String tipoAto,
        @NotBlank @Size(max = 20) String livro,
        @NotBlank @Size(max = 10) String folha,
        @NotBlank @Size(max = 10) String termo,
        @NotNull @PastOrPresent LocalDate dataAto,
        @NotNull @Pattern(regexp = "[0-9]{11}") String operadorCpf,
        @NotEmpty @Size(max = 20) List<@Valid @NotNull Participante> participantes
) {

    public record Participante(
            @NotBlank @Size(max = 50) String papel,
            @NotBlank @Size(max = 120) String nome,
            @NotNull @Pattern(regexp = "[0-9]{11}") String cpf,
            @NotNull @PastOrPresent LocalDate dataNascimento
    ) {
    }

    DadosDoAto toDadosDoAto() {
        return new DadosDoAto(serventiaId, tipoAto, livro, folha, termo, dataAto, operadorCpf,
                participantes.stream()
                        .map(p -> new ParticipanteInput(p.papel(), p.nome(), p.cpf(), p.dataNascimento()))
                        .toList());
    }
}
