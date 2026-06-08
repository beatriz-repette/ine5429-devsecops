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
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "averbacoes")
public class Averbacao {

    @Id
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ato_id", nullable = false, updatable = false)
    private AtoRegistral ato;

    @Column(name = "tipo_averbacao", nullable = false, length = 100)
    private String tipoAverbacao;

    @Column(name = "descricao", nullable = false, columnDefinition = "TEXT")
    private String descricao;

    @Column(name = "operador_cpf", nullable = false, length = 11)
    private String operadorCpf;

    @Column(name = "data_averbacao", nullable = false)
    private LocalDate dataAverbacao;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private OffsetDateTime criadoEm;

    @PrePersist
    private void prePersist() {
        if (id == null) id = UuidV7.generate();
        if (criadoEm == null) criadoEm = OffsetDateTime.now();
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public AtoRegistral getAto() { return ato; }
    public void setAto(AtoRegistral ato) { this.ato = ato; }

    public String getTipoAverbacao() { return tipoAverbacao; }
    public void setTipoAverbacao(String tipoAverbacao) { this.tipoAverbacao = tipoAverbacao; }

    public String getDescricao() { return descricao; }
    public void setDescricao(String descricao) { this.descricao = descricao; }

    public String getOperadorCpf() { return operadorCpf; }
    public void setOperadorCpf(String operadorCpf) { this.operadorCpf = operadorCpf; }

    public LocalDate getDataAverbacao() { return dataAverbacao; }
    public void setDataAverbacao(LocalDate dataAverbacao) { this.dataAverbacao = dataAverbacao; }

    public OffsetDateTime getCriadoEm() { return criadoEm; }
    public void setCriadoEm(OffsetDateTime criadoEm) { this.criadoEm = criadoEm; }
}
