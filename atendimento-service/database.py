import sqlite3
from pathlib import Path

DATABASE = Path(__file__).parent / "atendimento.db"


def conectar():
    conexao = sqlite3.connect(DATABASE)
    conexao.row_factory = sqlite3.Row
    return conexao


def criar_banco():
    conexao = conectar()

    conexao.execute("""
        CREATE TABLE IF NOT EXISTS atendimentos (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            cliente TEXT NOT NULL,
            mesa INTEGER NOT NULL,
            status TEXT NOT NULL DEFAULT 'ativo',
            abertura TEXT NOT NULL,
            encerramento TEXT
        )
    """)

    conexao.commit()
    conexao.close()