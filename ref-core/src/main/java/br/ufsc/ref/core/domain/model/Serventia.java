package br.ufsc.ref.core.domain.model;

import br.ufsc.ref.core.infrastructure.util.UuidV7;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "serventias")
public class Serventia {

    @Id
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @Column(name = "cns", nullable = false, unique = true, length = 6)
    private String cns;

    @Column(name = "nome", nullable = false, length = 200)
    private String nome;

    @Column(name = "municipio", nullable = false, length = 100)
    private String municipio;

    @Column(name = "uf", nullable = false, length = 2)
    private String uf;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private OffsetDateTime criadoEm;

    @PrePersist
    private void prePersist() {
        if (id == null) id = UuidV7.generate();
        if (criadoEm == null) criadoEm = OffsetDateTime.now();
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public String getCns() { return cns; }
    public void setCns(String cns) { this.cns = cns; }

    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }

    public String getMunicipio() { return municipio; }
    public void setMunicipio(String municipio) { this.municipio = municipio; }

    public String getUf() { return uf; }
    public void setUf(String uf) { this.uf = uf; }

    public OffsetDateTime getCriadoEm() { return criadoEm; }
    public void setCriadoEm(OffsetDateTime criadoEm) { this.criadoEm = criadoEm; }
}
