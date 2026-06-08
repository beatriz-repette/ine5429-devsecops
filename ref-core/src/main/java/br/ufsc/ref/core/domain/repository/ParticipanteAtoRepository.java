package br.ufsc.ref.core.domain.repository;

import br.ufsc.ref.core.domain.model.ParticipanteAto;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface ParticipanteAtoRepository extends JpaRepository<ParticipanteAto, UUID> {

    List<ParticipanteAto> findByAtoId(UUID atoId);

    List<ParticipanteAto> findByPessoaId(UUID pessoaId);
}
