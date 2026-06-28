# Atalhos da PoC OTC-REF. Tudo roda em containers (só Docker é pré-requisito).
#
#   make build       → constrói as imagens
#   make demo        → demo integrada (IA → ato → OTC → trilha)
#   make demo TEXTO="..."  → demo com uma averbação própria
#   make benchmark   → roda P1/P2/P3 + P3-DB e gera os gráficos
#   make graficos    → regenera os gráficos do JSON existente
#   make up          → sobe Postgres + IA (infra para a demo)
#   make down        → derruba tudo e remove volumes
#   make logs        → segue os logs dos serviços

COMPOSE := docker compose

# Texto opcional para a demo: make demo TEXTO="Altera de Carlos para Beatriz."
TEXTO ?=

.PHONY: build demo benchmark graficos up down logs clean

build:
	$(COMPOSE) build

# Sobe a infra (idempotente) e roda a demo integrada.
demo:
	$(COMPOSE) up -d postgres ia
	$(COMPOSE) run --rm $(if $(TEXTO),-e DEMO_TEXTO="$(TEXTO)",) app demo

# Benchmark completo (P1/P2/P3 + P3-DB) seguido da geração dos gráficos.
benchmark:
	$(COMPOSE) up -d postgres
	$(COMPOSE) run --rm app all
	$(COMPOSE) run --rm --no-deps graficos

graficos:
	$(COMPOSE) run --rm --no-deps graficos

up:
	$(COMPOSE) up -d postgres ia

down:
	$(COMPOSE) down -v

logs:
	$(COMPOSE) logs -f
