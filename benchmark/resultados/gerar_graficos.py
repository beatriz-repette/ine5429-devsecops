#!/usr/bin/env python3
"""Gera gráficos a partir de benchmark_results.json (P1, P2, P3)."""
import json
from pathlib import Path

import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt
import numpy as np
import seaborn as sns

BASE = Path(__file__).parent
sns.set_theme(style="whitegrid")

with open(BASE / "benchmark_results.json", encoding="utf-8") as f:
    data = json.load(f)


# ── P1 — barplot agrupado, escala log ────────────────────────────────────────
def grafico_p1():
    p1 = data["p1"]
    algos = []
    for r in p1:
        if r["algoritmo"] not in algos:
            algos.append(r["algoritmo"])
    ops = ["KEYGEN", "SIGN", "VERIFY"]

    valores = {op: [] for op in ops}
    for algo in algos:
        for op in ops:
            match = next((r for r in p1 if r["algoritmo"] == algo and r["op"] == op), None)
            valores[op].append(match["mediaUs"] if match else 0)

    x = np.arange(len(algos))
    largura = 0.25
    fig, ax = plt.subplots(figsize=(10, 6))
    cores = sns.color_palette("deep", len(ops))
    for i, op in enumerate(ops):
        ax.bar(x + (i - 1) * largura, valores[op], largura, label=op, color=cores[i])

    ax.set_yscale("log")
    ax.set_xlabel("Algoritmo")
    ax.set_ylabel("Tempo médio (µs) — escala logarítmica")
    ax.set_title("P1 — Operações Criptográficas em Memória Pura")
    ax.set_xticks(x)
    ax.set_xticklabels(algos)
    ax.legend(title="Operação")
    plt.tight_layout()
    fig.savefig(BASE / "p1_operacoes_memoria.png", dpi=150)
    plt.close(fig)
    print("Salvo: p1_operacoes_memoria.png")


# ── P2 — memória vs HSM ──────────────────────────────────────────────────────
def grafico_p2():
    p2 = [r for r in data["p2"] if r.get("hsmUs") is not None]
    if not p2:
        print("P2 vazio (SoftHSM2 indisponível) — pulando gráfico.")
        return

    rotulos = [f"{r['algoritmo']}\n{r['op']}" for r in p2]
    mem = [r["memUs"] if r["memUs"] is not None else 0 for r in p2]
    hsm = [r["hsmUs"] for r in p2]

    x = np.arange(len(rotulos))
    largura = 0.38
    fig, ax = plt.subplots(figsize=(10, 6))
    ax.bar(x - largura / 2, mem, largura, label="Memória (BC)", color=sns.color_palette("deep")[0])
    ax.bar(x + largura / 2, hsm, largura, label="SoftHSM2 (PKCS#11)", color=sns.color_palette("deep")[3])

    ax.set_yscale("log")
    ax.set_xlabel("Algoritmo / Operação")
    ax.set_ylabel("Tempo médio (µs) — escala logarítmica")
    ax.set_title("P2 — Overhead do HSM Simulado (Memória vs SoftHSM2)")
    ax.set_xticks(x)
    ax.set_xticklabels(rotulos)
    ax.legend()

    for i, r in enumerate(p2):
        ax.annotate(r["overhead"], (x[i] + largura / 2, hsm[i]),
                    ha="center", va="bottom", fontsize=8, fontweight="bold")

    plt.tight_layout()
    fig.savefig(BASE / "p2_overhead_hsm.png", dpi=150)
    plt.close(fig)
    print("Salvo: p2_overhead_hsm.png")


# ── P3 — OTC-D vs OTC-B ──────────────────────────────────────────────────────
def grafico_p3():
    p3 = data["p3"]
    estrategias = [r["estrategia"] for r in p3]
    latencia = [r["mediaMs"] for r in p3]
    throughput = [r["atosPorSeg"] for r in p3]

    fig, (ax1, ax2) = plt.subplots(1, 2, figsize=(12, 5))
    cores = sns.color_palette("deep", len(estrategias))

    ax1.bar(estrategias, latencia, color=cores)
    ax1.set_ylabel("Latência média (ms)")
    ax1.set_title("P3 — Latência Média por Estratégia")
    for i, v in enumerate(latencia):
        ax1.annotate(f"{v:.1f} ms", (i, v), ha="center", va="bottom", fontsize=9)

    ax2.bar(estrategias, throughput, color=cores)
    ax2.set_ylabel("Vazão (atos/segundo)")
    ax2.set_title("P3 — Vazão por Estratégia")
    for i, v in enumerate(throughput):
        ax2.annotate(f"{v:.0f}", (i, v), ha="center", va="bottom", fontsize=9)

    fig.suptitle("P3 — Fluxo de Emissão de OTC: OTC-D vs OTC-B", fontsize=13)
    plt.tight_layout()
    fig.savefig(BASE / "p3_end_to_end.png", dpi=150)
    plt.close(fig)
    print("Salvo: p3_end_to_end.png")


# ── P3-DB — cripto-only vs end-to-end com Postgres ───────────────────────────
def grafico_p3_db():
    if "p3_db" not in data or not data["p3_db"]:
        print("p3_db ausente — pulando gráfico de comparação com banco.")
        return

    # Baseline cripto-only OTC-D (do P3 puro) vs end-to-end com persistência
    otc_d_cripto = next((r for r in data.get("p3", []) if r["estrategia"] == "OTC-D"), None)
    otc_d_db = data["p3_db"][0]

    rotulos, latencia, throughput = [], [], []
    if otc_d_cripto:
        rotulos.append("OTC-D\n(cripto-only)")
        latencia.append(otc_d_cripto["mediaMs"])
        throughput.append(otc_d_cripto["atosPorSeg"])
    rotulos.append("OTC-D\n(end-to-end + DB)")
    latencia.append(otc_d_db["mediaMs"])
    throughput.append(otc_d_db["atosPorSeg"])

    fig, (ax1, ax2) = plt.subplots(1, 2, figsize=(12, 5))
    cores = sns.color_palette("deep", len(rotulos))

    ax1.bar(rotulos, latencia, color=cores)
    ax1.set_ylabel("Latência média (ms)")
    ax1.set_title("P3 — Latência: Cripto-only vs End-to-End com Postgres")
    for i, v in enumerate(latencia):
        ax1.annotate(f"{v:.2f} ms", (i, v), ha="center", va="bottom", fontsize=9)

    ax2.bar(rotulos, throughput, color=cores)
    ax2.set_ylabel("Vazão (atos/segundo)")
    ax2.set_title("P3 — Vazão: Cripto-only vs End-to-End com Postgres")
    for i, v in enumerate(throughput):
        ax2.annotate(f"{v:.0f}", (i, v), ha="center", va="bottom", fontsize=9)

    fig.suptitle("P3-DB — Impacto da Persistência Real no Fluxo de Submissão", fontsize=13)
    plt.tight_layout()
    fig.savefig(BASE / "p3_db_end_to_end.png", dpi=150)
    plt.close(fig)
    print("Salvo: p3_db_end_to_end.png")


if __name__ == "__main__":
    grafico_p1()
    grafico_p2()
    grafico_p3()
    grafico_p3_db()
    print("Gráficos gerados em:", BASE)
