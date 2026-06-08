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
@Table(name = "atos_registrais")
public class AtoRegistral {

    @Id
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "serventia_id", nullable = false, updatable = false)
    private Serventia serventia;

    @Column(name = "tipo_ato", nullable = false, length = 50)
    private String tipoAto;

    @Column(name = "livro", nullable = false, length = 20)
    private String livro;

    @Column(name = "folha", nullable = false, length = 10)
    private String folha;

    @Column(name = "termo", nullable = false, length = 10)
    private String termo;

    @Column(name = "data_ato", nullable = false)
    private LocalDate dataAto;

    @Column(name = "operador_cpf", nullable = false, length = 11)
    private String operadorCpf;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private OffsetDateTime criadoEm;

    @PrePersist
    private void prePersist() {
        if (id == null) id = UuidV7.generate();
        if (criadoEm == null) criadoEm = OffsetDateTime.now();
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public Serventia getServentia() { return serventia; }
    public void setServentia(Serventia serventia) { this.serventia = serventia; }

    public String getTipoAto() { return tipoAto; }
    public void setTipoAto(String tipoAto) { this.tipoAto = tipoAto; }

    public String getLivro() { return livro; }
    public void setLivro(String livro) { this.livro = livro; }

    public String getFolha() { return folha; }
    public void setFolha(String folha) { this.folha = folha; }

    public String getTermo() { return termo; }
    public void setTermo(String termo) { this.termo = termo; }

    public LocalDate getDataAto() { return dataAto; }
    public void setDataAto(LocalDate dataAto) { this.dataAto = dataAto; }

    public String getOperadorCpf() { return operadorCpf; }
    public void setOperadorCpf(String operadorCpf) { this.operadorCpf = operadorCpf; }

    public OffsetDateTime getCriadoEm() { return criadoEm; }
    public void setCriadoEm(OffsetDateTime criadoEm) { this.criadoEm = criadoEm; }
}
