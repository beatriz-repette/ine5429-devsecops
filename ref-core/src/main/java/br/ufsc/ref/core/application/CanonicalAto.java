package br.ufsc.ref.core.application;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.TreeMap;

/**
 * Serialização canônica determinística de um ato registral e seus participantes.
 *
 * <p>É a pré-imagem exata sobre a qual o SHA-256 embutido no OTC é calculado. A
 * mesma rotina é usada pelo serviço de submissão, pela demo e pelo benchmark,
 * de modo que o hash seja reproduzível por qualquer verificador.</p>
 *
 * <p>Determinismo: as chaves do objeto ficam em ordem alfabética (TreeMap) e os
 * participantes são ordenados por (papel, nome, cpf), independentemente da ordem
 * em que foram informados.</p>
 */
public final class CanonicalAto {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private CanonicalAto() {}

    private static TreeMap<String, Object> build(DadosDoAto dados) {
        var canonical = new TreeMap<String, Object>();
        canonical.put("dataAto", dados.dataAto().toString());
        canonical.put("folha", dados.folha());
        canonical.put("livro", dados.livro());
        canonical.put("operadorCpf", dados.operadorCpf());
        canonical.put("serventiaId", dados.serventiaId().toString().toLowerCase());
        canonical.put("termo", dados.termo());
        canonical.put("tipoAto", dados.tipoAto());

        List<TreeMap<String, String>> participantes = new ArrayList<>();
        for (ParticipanteInput p : dados.participantes()) {
            var m = new TreeMap<String, String>();
            m.put("cpf", p.cpf());
            m.put("nome", p.nome());
            m.put("papel", p.papel());
            participantes.add(m);
        }
        participantes.sort(Comparator
                .comparing((TreeMap<String, String> m) -> m.get("papel"))
                .thenComparing(m -> m.get("nome"))
                .thenComparing(m -> m.get("cpf")));
        canonical.put("participantes", participantes);

        return canonical;
    }

    /** Bytes UTF-8 do JSON canônico — a pré-imagem do SHA-256 embutido no OTC. */
    public static byte[] toBytes(DadosDoAto dados) {
        try {
            return MAPPER.writeValueAsBytes(build(dados));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Falha ao serializar o ato canônico", e);
        }
    }

    /** Mesma estrutura, formatada para exibição (não usar como entrada do hash). */
    public static String toPrettyString(DadosDoAto dados) {
        try {
            return MAPPER.writerWithDefaultPrettyPrinter().writeValueAsString(build(dados));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Falha ao serializar o ato canônico", e);
        }
    }
}
