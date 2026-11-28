package br.ufsc.ref.core.api;

import br.ufsc.ref.core.domain.model.AtoRegistral;
import br.ufsc.ref.core.domain.model.TrilhaAuditoria;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Base64;
import java.util.UUID;

public record AtoResponse(
        UUID id,
        UUID serventiaId,
        String tipoAto,
        String livro,
        String folha,
        String termo,
        LocalDate dataAto,
        String operadorCpf,
        OffsetDateTime criadoEm,
        Otc otc,
        Trilha trilha
) {

    public record Otc(String serial, String fingerprint, String docHash, String subjectDn,
                      OffsetDateTime emitidoEm, String certificadoPem) {
    }

    public record Trilha(String hashAnterior, String hashAtual, OffsetDateTime timestampUtc) {
    }

    static AtoResponse of(AtoRegistral ato, TrilhaAuditoria trilha) {
        String pem = ato.getOtcCertificado() == null ? null
                : "-----BEGIN CERTIFICATE-----\n"
                + Base64.getMimeEncoder(64, "\n".getBytes()).encodeToString(ato.getOtcCertificado())
                + "\n-----END CERTIFICATE-----\n";
        return new AtoResponse(
                ato.getId(),
                ato.getServentia().getId(),
                ato.getTipoAto(),
                ato.getLivro(),
                ato.getFolha(),
                ato.getTermo(),
                ato.getDataAto(),
                ato.getOperadorCpf(),
                ato.getCriadoEm(),
                new Otc(ato.getOtcSerial(), ato.getOtcFingerprint(), ato.getOtcDocHash(),
                        ato.getOtcSubjectDn(), ato.getOtcEmitidoEm(), pem),
                trilha == null ? null
                        : new Trilha(trilha.getHashAnterior(), trilha.getHashAtual(), trilha.getTimestampUtc()));
    }
}
