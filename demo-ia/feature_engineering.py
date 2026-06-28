"""Extração de features de distância de edição para pares (antes → depois)."""
import re
import difflib
import pandas as pd

# Padrões que capturam pares "de X para Y" e variantes
_PATTERNS = [
    r'passa(?:ndo)? de\s+"?([^"]+?)"?\s+para\s+"?([^",.]+?)"?(?=[,.\s]|$)',
    r'\bde\s+"?([^"]+?)"?\s+para\s+"?([^",.]+?)"?(?=[,.\s]|$)',
    r'\bde\s+"?([^"]+?)"?\s+a\s+"?([^",.]+?)"?(?=[,.\s]|$)',
    r'"?([^"]+?)"?\s*→\s*"?([^",.]+?)"?(?=[,.\s]|$)',
    r'"?([^"]+?)"\s+para\s+"?([^",.]+?)"?(?=[,.\s]|$)',
]

def _extrair_par(texto: str):
    for pat in _PATTERNS:
        m = re.search(pat, texto, re.IGNORECASE)
        if m:
            a, b = m.group(1).strip(), m.group(2).strip()
            if a and b and a.lower() != b.lower():
                return a, b
    return None, None


def extrair_features_distancia(textos: list[str]) -> pd.DataFrame:
    registros = []
    for texto in textos:
        a, b = _extrair_par(texto)
        if a is None:
            registros.append({
                "edit_ratio":    float("nan"),
                "len_diff":      float("nan"),
                "char_overlap":  float("nan"),
                "par_encontrado": 0,
            })
            continue

        edit_ratio = difflib.SequenceMatcher(None, a.lower(), b.lower()).ratio()

        max_len = max(len(a), len(b))
        len_diff = abs(len(b) - len(a)) / max_len if max_len > 0 else 0.0

        set_a, set_b = set(a.lower()), set(b.lower())
        union = set_a | set_b
        char_overlap = len(set_a & set_b) / len(union) if union else 0.0

        registros.append({
            "edit_ratio":    edit_ratio,
            "len_diff":      len_diff,
            "char_overlap":  char_overlap,
            "par_encontrado": 1,
        })

    return pd.DataFrame(registros)


if __name__ == "__main__":
    casos = [
        ("Altera de Anna para Ana",              "edit_ratio alto  (~0.86)"),
        ("Corrige nome de Rogério para Everton",  "edit_ratio baixo (~0.15)"),
        ("Em cumprimento ao Mandado nº 1234",     "par_encontrado=0"),
    ]
    textos  = [c[0] for c in casos]
    df      = extrair_features_distancia(textos)
    df["descricao"] = [c[0] for c in casos]
    df["esperado"]  = [c[1] for c in casos]
    print(df[["descricao", "esperado", "edit_ratio", "len_diff",
              "char_overlap", "par_encontrado"]].to_string(index=False))
