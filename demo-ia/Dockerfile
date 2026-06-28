# Serviço IA: classificador de risco de averbações (FastAPI) + geração de
# gráficos do benchmark. Stack Python isolada do mundo Java.
FROM python:3.12-slim

WORKDIR /app

# Dependências do classificador e da API. Camada cacheada separadamente.
COPY requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt

# Código e modelo (snapshot congelado para a demo)
COPY feature_engineering.py .
COPY api.py .
COPY modelos/ modelos/

EXPOSE 8000

# Sobe a API por padrão; o serviço de gráficos sobrescreve o command no compose.
CMD ["uvicorn", "api:app", "--host", "0.0.0.0", "--port", "8000"]
