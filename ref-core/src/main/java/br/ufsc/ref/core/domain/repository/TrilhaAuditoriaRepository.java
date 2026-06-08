package br.ufsc.ref.core.domain.repository;

import br.ufsc.ref.core.domain.model.TrilhaAuditoria;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface TrilhaAuditoriaRepository extends JpaRepository<TrilhaAuditoria, UUID> {

    List<TrilhaAuditoria> findByServentiaIdOrderByTimestampUtcAsc(UUID serventiaId);
}
