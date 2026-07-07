package br.ufsc.ref.core.application;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Modelo de participantes exigido por tipo de ato registral.
 *
 * <p>Para cada tipo de ato, define os papéis <em>obrigatórios</em> e o conjunto
 * de papéis <em>admitidos</em> (obrigatórios + opcionais). É usado para validar
 * {@link DadosDoAto} antes da emissão do OTC, garantindo que o hash canônico
 * cubra os participantes que aquele tipo de ato exige.</p>
 *
 * <p>Os papéis coincidem com o {@code CHECK ck_participantes_papel} da migração
 * V002.</p>
 */
final class ModeloParticipantes {

    private static final Set<String> PAPEIS_VALIDOS = Set.of(
            "REGISTRADO", "MAE", "PAI", "CONJUGE_1", "CONJUGE_2", "FALECIDO", "TESTEMUNHA");

    /** Papéis que precisam estar presentes para cada tipo de ato. */
    private static final Map<String, Set<String>> OBRIGATORIOS = Map.of(
            "NASCIMENTO",              Set.of("REGISTRADO", "MAE"),
            "CASAMENTO",               Set.of("CONJUGE_1", "CONJUGE_2"),
            "OBITO",                   Set.of("FALECIDO"),
            "RECONHECIMENTO_FILIACAO", Set.of("REGISTRADO", "PAI"),
            "ADOCAO",                  Set.of("REGISTRADO", "PAI"));

    /** Papéis aceitos em cada tipo (obrigatórios + opcionais). */
    private static final Map<String, Set<String>> ADMITIDOS = Map.of(
            "NASCIMENTO",              Set.of("REGISTRADO", "MAE", "PAI", "TESTEMUNHA"),
            "CASAMENTO",               Set.of("CONJUGE_1", "CONJUGE_2", "TESTEMUNHA"),
            "OBITO",                   Set.of("FALECIDO", "TESTEMUNHA"),
            "RECONHECIMENTO_FILIACAO", Set.of("REGISTRADO", "PAI", "MAE", "TESTEMUNHA"),
            "ADOCAO",                  Set.of("REGISTRADO", "PAI", "MAE", "TESTEMUNHA"));

    private ModeloParticipantes() {}

    /**
     * Valida a lista de participantes contra o modelo do tipo de ato.
     *
     * @throws IllegalArgumentException se o tipo for desconhecido, faltar um
     *         papel obrigatório, ou houver papel não admitido naquele tipo.
     */
    static void validar(String tipoAto, List<ParticipanteInput> participantes) {
        Set<String> obrigatorios = OBRIGATORIOS.get(tipoAto);
        if (obrigatorios == null) {
            throw new IllegalArgumentException(
                    "Tipo de ato sem modelo de participantes definido: " + tipoAto);
        }
        if (participantes == null || participantes.isEmpty()) {
            throw new IllegalArgumentException(
                    "Ato " + tipoAto + " exige participantes nos papéis " + obrigatorios);
        }

        Set<String> admitidos = ADMITIDOS.get(tipoAto);
        Set<String> presentes = new HashSet<>();
        for (ParticipanteInput p : participantes) {
            if (!PAPEIS_VALIDOS.contains(p.papel())) {
                throw new IllegalArgumentException("Papel inválido: " + p.papel());
            }
            if (!admitidos.contains(p.papel())) {
                throw new IllegalArgumentException(
                        "Papel " + p.papel() + " não é admitido em ato " + tipoAto
                        + " (admitidos: " + admitidos + ")");
            }
            presentes.add(p.papel());
        }

        if (!presentes.containsAll(obrigatorios)) {
            Set<String> faltantes = new HashSet<>(obrigatorios);
            faltantes.removeAll(presentes);
            throw new IllegalArgumentException(
                    "Ato " + tipoAto + " exige papéis ausentes: " + faltantes);
        }
    }
}
