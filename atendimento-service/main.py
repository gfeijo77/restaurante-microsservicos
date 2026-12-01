from datetime import datetime, timezone
from contextlib import closing

from fastapi import FastAPI, HTTPException
from fastapi.middleware.cors import CORSMiddleware
from pydantic import BaseModel, Field

from database import conectar, criar_banco

app = FastAPI(title="Servico de Atendimento")
app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_methods=["*"],
    allow_headers=["*"]
)
criar_banco()


class Atendimento(BaseModel):
    cliente: str = Field(min_length=1)
    mesa: int = Field(gt=0)


@app.get("/")
def inicio():
    return {"servico": "Atendimento", "status": "online"}


@app.post("/atendimentos", status_code=201)
def registrar(atendimento: Atendimento):
    with closing(conectar()) as conexao:
        cursor = conexao.execute(
            """
            INSERT INTO atendimentos (cliente, mesa, abertura)
            VALUES (?, ?, ?)
            """,
            (
                atendimento.cliente,
                atendimento.mesa,
                datetime.now(timezone.utc).isoformat()
            )
        )
        conexao.commit()

        return {
            "id": cursor.lastrowid,
            "mensagem": "Atendimento registrado"
        }


@app.get("/atendimentos")
def listar(status: str | None = None):
    with closing(conectar()) as conexao:
        if status:
            registros = conexao.execute(
                "SELECT * FROM atendimentos WHERE status = ?",
                (status,)
            ).fetchall()
        else:
            registros = conexao.execute(
                "SELECT * FROM atendimentos"
            ).fetchall()

        return [dict(registro) for registro in registros]


@app.patch("/atendimentos/{id}")
def atualizar(id: int, atendimento: Atendimento):
    with closing(conectar()) as conexao:
        cursor = conexao.execute(
            """
            UPDATE atendimentos
            SET cliente = ?, mesa = ?
            WHERE id = ? AND status = 'ativo'
            """,
            (atendimento.cliente, atendimento.mesa, id)
        )

        if cursor.rowcount == 0:
            raise HTTPException(404, "Atendimento ativo nao encontrado")

        conexao.commit()

        return {"mensagem": "Atendimento atualizado"}


@app.patch("/atendimentos/{id}/encerrar")
def encerrar(id: int):
    with closing(conectar()) as conexao:
        cursor = conexao.execute(
            """
            UPDATE atendimentos
            SET status = 'encerrado', encerramento = ?
            WHERE id = ? AND status = 'ativo'
            """,
            (datetime.now(timezone.utc).isoformat(), id)
        )

        if cursor.rowcount == 0:
            raise HTTPException(404, "Atendimento ativo nao encontrado")

        conexao.commit()

        return {"mensagem": "Atendimento encerrado"}