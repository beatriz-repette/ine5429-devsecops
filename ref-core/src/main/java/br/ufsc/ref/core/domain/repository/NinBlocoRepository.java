package br.ufsc.ref.core.domain.repository;

import br.ufsc.ref.core.domain.model.NinBloco;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface NinBlocoRepository extends JpaRepository<NinBloco, UUID> {

    List<NinBloco> findByServentiaIdAndTipoAto(UUID serventiaId, String tipoAto);
}
