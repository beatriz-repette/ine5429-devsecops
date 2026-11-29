# Serviço IA: classificador de risco de averbações (FastAPI) + geração de
# gráficos do benchmark. Stack Python isolada do mundo Java.
FROM python:3.12-slim@sha256:5b5fe805d367f8f5a359ded6ab2652b7f9a206453ee6ee789c0045ba6ec15016 AS ia

WORKDIR /app

# Correções do Debian já publicadas, mas ainda não incorporadas à imagem base fixada por digest.
RUN apt-get update \
    && apt-get install -y --no-install-recommends --only-upgrade \
       libzstd1=1.5.7+dfsg-1+deb13u1 passwd=1:4.17.4-2+deb13u1 login.defs=1:4.17.4-2+deb13u1 \
    && rm -rf /var/lib/apt/lists/*

# Dependências do classificador e da API. Camada cacheada separadamente.
COPY requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt

# Código e modelo (snapshot congelado para a demo)
COPY feature_engineering.py .
COPY api.py .
COPY modelos/ modelos/

RUN useradd --system --uid 10001 --no-create-home ia
USER 10001

EXPOSE 8000

CMD ["uvicorn", "api:app", "--host", "0.0.0.0", "--port", "8000"]

# Estágio só para o job de gráficos: matplotlib/seaborn não entram na imagem da API.
FROM ia AS graficos
USER root
COPY requirements-graficos.txt .
RUN pip install --no-cache-dir -r requirements-graficos.txt
USER 10001
