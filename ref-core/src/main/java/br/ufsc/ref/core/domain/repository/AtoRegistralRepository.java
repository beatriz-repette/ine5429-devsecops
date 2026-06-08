package br.ufsc.ref.core.domain.repository;

import br.ufsc.ref.core.domain.model.AtoRegistral;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface AtoRegistralRepository extends JpaRepository<AtoRegistral, UUID> {

    List<AtoRegistral> findByServentiaId(UUID serventiaId);
}
