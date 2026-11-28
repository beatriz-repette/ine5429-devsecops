"""
Serviço HTTP que embrulha o classificador de risco de averbações (modelo v3).

Expõe POST /classificar — recebe o texto de uma averbação e devolve a classe
de risco predita com as probabilidades de cada classe e os termos mais
relevantes. É o "aval da IA" no fluxo de submissão de atos da PoC.
"""
import hashlib
from pathlib import Path

import numpy as np
import scipy.sparse as sp
import joblib
from fastapi import FastAPI
from pydantic import BaseModel, Field

from feature_engineering import extrair_features_distancia

BASE = Path(__file__).parent
MODEL_PATH = BASE / "modelos" / "classificador_v3.joblib"
MODEL_SHA256 = "e414e1eedc40d0e31c139f42064100c6e28f668e370b6c4e869a09d075b42456"

# Classes consideradas de baixo risco para liberação automática.
CLASSES_BAIXO_RISCO = {"trivial", "procedural", "substantiva_legitima"}

if hashlib.sha256(MODEL_PATH.read_bytes()).hexdigest() != MODEL_SHA256:
    raise RuntimeError(f"Integridade do modelo violada: SHA-256 de {MODEL_PATH.name} difere do esperado")
_model = joblib.load(MODEL_PATH)
_tfidf = _model["tfidf"]
_imputer = _model["imputer"]
_clf = _model["clf"]
_classes = list(_clf.classes_)

app = FastAPI(
    title="Classificador de Risco de Averbações",
    description="Aval da IA para o fluxo de submissão de atos (PoC OTC-REF).",
    version="1.0.0",
)


@app.middleware("http")
async def cabecalhos_de_seguranca(request, call_next):
    resposta = await call_next(request)
    resposta.headers["X-Content-Type-Options"] = "nosniff"
    resposta.headers["Cross-Origin-Resource-Policy"] = "same-origin"
    return resposta


class Averbacao(BaseModel):
    texto: str = Field(min_length=1, max_length=5000)


def _vetorizar(texto: str):
    x_dist = _imputer.transform(extrair_features_distancia([texto]))
    return sp.hstack([_tfidf.transform([texto]), sp.csr_matrix(x_dist)])


def _top_termos(texto: str, n: int = 5) -> list[str]:
    vec = _tfidf.transform([texto])
    nomes = np.array(_tfidf.get_feature_names_out())
    linha = np.asarray(vec.todense()).flatten()
    nz = np.where(linha > 0)[0]
    if len(nz) == 0:
        return []
    top = nz[np.argsort(linha[nz])[-n:][::-1]]
    return nomes[top].tolist()


@app.get("/health")
def health():
    return {"status": "ok", "modelo": MODEL_PATH.name, "classes": _classes}


@app.post("/classificar")
def classificar(av: Averbacao):
    proba = _clf.predict_proba(_vetorizar(av.texto))[0]
    idx = int(np.argmax(proba))
    classe = _classes[idx]
    probabilidades = {c: round(float(p), 4) for c, p in zip(_classes, proba)}
    return {
        "texto": av.texto,
        "classe": classe,
        "confianca": round(float(proba[idx]), 4),
        "baixo_risco": classe in CLASSES_BAIXO_RISCO,
        "probabilidades": probabilidades,
        "top_termos": _top_termos(av.texto),
    }
