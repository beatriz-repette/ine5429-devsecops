package br.ufsc.ref.core.domain.model;

import br.ufsc.ref.core.infrastructure.util.UuidV7;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "nin_blocos")
public class NinBloco {

    @Id
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "serventia_id", nullable = false, updatable = false)
    private Serventia serventia;

    @Column(name = "tipo_ato", nullable = false, length = 50)
    private String tipoAto;

    @Column(name = "numero_inicio", nullable = false)
    private Long numeroInicio;

    @Column(name = "numero_fim", nullable = false)
    private Long numeroFim;

    @Column(name = "alocado_em", nullable = false, updatable = false)
    private OffsetDateTime alocadoEm;

    @PrePersist
    private void prePersist() {
        if (id == null) id = UuidV7.generate();
        if (alocadoEm == null) alocadoEm = OffsetDateTime.now();
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public Serventia getServentia() { return serventia; }
    public void setServentia(Serventia serventia) { this.serventia = serventia; }

    public String getTipoAto() { return tipoAto; }
    public void setTipoAto(String tipoAto) { this.tipoAto = tipoAto; }

    public Long getNumeroInicio() { return numeroInicio; }
    public void setNumeroInicio(Long numeroInicio) { this.numeroInicio = numeroInicio; }

    public Long getNumeroFim() { return numeroFim; }
    public void setNumeroFim(Long numeroFim) { this.numeroFim = numeroFim; }

    public OffsetDateTime getAlocadoEm() { return alocadoEm; }
    public void setAlocadoEm(OffsetDateTime alocadoEm) { this.alocadoEm = alocadoEm; }
}
