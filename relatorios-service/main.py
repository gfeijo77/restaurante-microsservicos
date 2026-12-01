import os
import sqlite3
import httpx
from contextlib import closing
from fastapi import FastAPI, HTTPException
from fastapi.middleware.cors import CORSMiddleware

app = FastAPI(title="Servico de Relatorios")
app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_methods=["*"],
    allow_headers=["*"]
)
ATENDIMENTO_URL = os.getenv(
    "ATENDIMENTO_URL", "http://127.0.0.1:8001"
)

DB = os.path.join(
    os.path.dirname(__file__), "relatorios.db"
)

with closing(sqlite3.connect(DB)) as conexao:
    conexao.execute("""
        CREATE TABLE IF NOT EXISTS relatorios (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            total INTEGER NOT NULL,
            ativos INTEGER NOT NULL,
            encerrados INTEGER NOT NULL,
            data TEXT DEFAULT CURRENT_TIMESTAMP
        )
    """)
    conexao.commit()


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

    total = len(atendimentos)
    ativos = sum(a["status"] == "ativo" for a in atendimentos)
    encerrados = sum(a["status"] == "encerrado" for a in atendimentos)

    with closing(sqlite3.connect(DB)) as conexao:
        conexao.execute(
            "INSERT INTO relatorios (total, ativos, encerrados) VALUES (?, ?, ?)",
            (total, ativos, encerrados)
        )
        conexao.commit()

    return {
        "total": total,
        "ativos": ativos,
        "encerrados": encerrados
    }


@app.get("/relatorios/historico")
def historico():
    with closing(sqlite3.connect(DB)) as conexao:
        conexao.row_factory = sqlite3.Row
        registros = conexao.execute(
            "SELECT * FROM relatorios ORDER BY id DESC"
        ).fetchall()

        return [dict(registro) for registro in registros]