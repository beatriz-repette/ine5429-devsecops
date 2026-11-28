package br.ufsc.ref.core.api;

import br.ufsc.ref.core.domain.model.Serventia;
import br.ufsc.ref.core.domain.repository.ServentiaRepository;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.util.UUID;

@RestController
@RequestMapping("/serventias")
public class ServentiaController {

    public record ServentiaRequest(
            @Schema(example = "654321") @NotNull @Pattern(regexp = "[0-9]{6}") String cns,
            @Schema(example = "Cartorio Ficticio") @NotBlank @Size(max = 200) String nome,
            @Schema(example = "Florianopolis") @NotBlank @Size(max = 100) String municipio,
            @Schema(example = "SC") @NotNull @Pattern(regexp = "[A-Z]{2}") String uf) {
    }

    public record ServentiaResponse(UUID id, String cns, String nome, String municipio, String uf) {
        static ServentiaResponse of(Serventia s) {
            return new ServentiaResponse(s.getId(), s.getCns(), s.getNome(), s.getMunicipio(), s.getUf());
        }
    }

    private final ServentiaRepository serventiaRepository;

    public ServentiaController(ServentiaRepository serventiaRepository) {
        this.serventiaRepository = serventiaRepository;
    }

    @PostMapping
    public ResponseEntity<ServentiaResponse> criar(@Valid @RequestBody ServentiaRequest request) {
        if (serventiaRepository.findByCns(request.cns()).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "CNS já cadastrado");
        }
        Serventia s = new Serventia();
        s.setCns(request.cns());
        s.setNome(request.nome());
        s.setMunicipio(request.municipio());
        s.setUf(request.uf());
        Serventia salva = serventiaRepository.save(s);
        return ResponseEntity
                .created(ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").build(salva.getId()))
                .body(ServentiaResponse.of(salva));
    }

    @GetMapping("/{id}")
    public ServentiaResponse consultar(@Parameter(example = "0193a0c0-0000-7000-8000-00000000a001") @PathVariable("id") UUID id) {
        return serventiaRepository.findById(id).map(ServentiaResponse::of)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Serventia não encontrada"));
    }
}
