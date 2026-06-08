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
@Table(name = "trilha_auditoria")
public class TrilhaAuditoria {

    @Id
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @Column(name = "operacao", nullable = false, length = 100)
    private String operacao;

    @Column(name = "operador_cpf", nullable = false, length = 11)
    private String operadorCpf;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "serventia_id", nullable = false, updatable = false)
    private Serventia serventia;

    @Column(name = "timestamp_utc", nullable = false, updatable = false)
    private OffsetDateTime timestampUtc;

    @Column(name = "hash_anterior", nullable = false, length = 64)
    private String hashAnterior;

    @Column(name = "hash_atual", nullable = false, length = 64)
    private String hashAtual;

    @Column(name = "tabela_ref", nullable = false, length = 50)
    private String tabelaRef;

    @Column(name = "registro_id", nullable = false, updatable = false)
    private UUID registroId;

    @PrePersist
    private void prePersist() {
        if (id == null) id = UuidV7.generate();
        if (timestampUtc == null) timestampUtc = OffsetDateTime.now();
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public String getOperacao() { return operacao; }
    public void setOperacao(String operacao) { this.operacao = operacao; }

    public String getOperadorCpf() { return operadorCpf; }
    public void setOperadorCpf(String operadorCpf) { this.operadorCpf = operadorCpf; }

    public Serventia getServentia() { return serventia; }
    public void setServentia(Serventia serventia) { this.serventia = serventia; }

    public OffsetDateTime getTimestampUtc() { return timestampUtc; }
    public void setTimestampUtc(OffsetDateTime timestampUtc) { this.timestampUtc = timestampUtc; }

    public String getHashAnterior() { return hashAnterior; }
    public void setHashAnterior(String hashAnterior) { this.hashAnterior = hashAnterior; }

    public String getHashAtual() { return hashAtual; }
    public void setHashAtual(String hashAtual) { this.hashAtual = hashAtual; }

    public String getTabelaRef() { return tabelaRef; }
    public void setTabelaRef(String tabelaRef) { this.tabelaRef = tabelaRef; }

    public UUID getRegistroId() { return registroId; }
    public void setRegistroId(UUID registroId) { this.registroId = registroId; }
}
