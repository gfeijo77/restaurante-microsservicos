import os
import httpx
from fastapi import FastAPI, HTTPException

app = FastAPI(title="Servico de Relatorios")

ATENDIMENTO_URL = os.getenv(
    "ATENDIMENTO_URL", "http://127.0.0.1:8001"
)


@app.get("/")
def inicio():
    return {"servico": "Relatorios", "status": "online"}


@app.get("/relatorios/atendimentos")
def relatorio_atendimentos():
    try:
        resposta = httpx.get(
            f"{ATENDIMENTO_URL}/atendimentos",
            timeout=10
        )
        resposta.raise_for_status()
    except httpx.HTTPError:
        raise HTTPException(
            503, "Servico de atendimento indisponivel"
        )

    atendimentos = resposta.json()

    ativos = sum(
        a["status"] == "ativo" for a in atendimentos
    )

    encerrados = sum(
        a["status"] == "encerrado" for a in atendimentos
    )

    return {
        "total": len(atendimentos),
        "ativos": ativos,
        "encerrados": encerrados
    }