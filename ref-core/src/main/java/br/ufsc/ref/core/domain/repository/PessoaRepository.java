package br.ufsc.ref.core.domain.repository;

import br.ufsc.ref.core.domain.model.Pessoa;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.UUID;

public interface PessoaRepository extends JpaRepository<Pessoa, UUID> {
    Optional<Pessoa> findByCpf(String cpf);
}
