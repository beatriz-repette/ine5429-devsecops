package br.ufsc.ref.core.domain.repository;

import br.ufsc.ref.core.domain.model.Serventia;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.UUID;

public interface ServentiaRepository extends JpaRepository<Serventia, UUID> {
    Optional<Serventia> findByCns(String cns);
}
