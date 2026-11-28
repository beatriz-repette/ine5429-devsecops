package br.ufsc.ref.core.api;

import br.ufsc.ref.core.application.DadosDoAto;
import br.ufsc.ref.core.application.ParticipanteInput;
import io.swagger.v3.oas.annotations.media.Schema;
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
        @Schema(example = "0193a0c0-0000-7000-8000-00000000a001") @NotNull UUID serventiaId,
        @Schema(example = "OBITO") @NotBlank @Size(max = 50) String tipoAto,
        @Schema(example = "C") @NotBlank @Size(max = 20) String livro,
        @Schema(example = "01") @NotBlank @Size(max = 10) String folha,
        @Schema(example = "001") @NotBlank @Size(max = 10) String termo,
        @NotNull @PastOrPresent LocalDate dataAto,
        @Schema(example = "12345678901") @NotNull @Pattern(regexp = "[0-9]{11}") String operadorCpf,
        @NotEmpty @Size(max = 20) List<@Valid @NotNull Participante> participantes
) {

    public record Participante(
            @Schema(example = "FALECIDO") @NotBlank @Size(max = 50) String papel,
            @Schema(example = "Pessoa Ficticia") @NotBlank @Size(max = 120) String nome,
            @Schema(example = "33333333333") @NotNull @Pattern(regexp = "[0-9]{11}") String cpf,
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
