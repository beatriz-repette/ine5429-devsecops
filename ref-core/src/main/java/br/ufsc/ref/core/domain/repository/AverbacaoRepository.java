package br.ufsc.ref.core.domain.repository;

import br.ufsc.ref.core.domain.model.Averbacao;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface AverbacaoRepository extends JpaRepository<Averbacao, UUID> {

    List<Averbacao> findByAtoId(UUID atoId);
}
