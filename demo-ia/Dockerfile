# Serviço IA: classificador de risco de averbações (FastAPI) + geração de
# gráficos do benchmark. Stack Python isolada do mundo Java.
FROM python:3.12-slim AS ia

WORKDIR /app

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
